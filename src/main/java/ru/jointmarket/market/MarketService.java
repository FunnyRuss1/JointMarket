package ru.jointmarket.market;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.jointmarket.JointMarketPlugin;
import ru.jointmarket.config.Settings;
import ru.jointmarket.util.InventoryUtil;
import ru.jointmarket.util.Text;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class MarketService {
    private static final long MAX_EXACT_VAULT_INTEGER = 9_000_000_000_000_000L;

    private final JointMarketPlugin plugin;
    private final MarketRepository repository;
    private final Economy economy;
    private Settings settings;

    public MarketService(
            JointMarketPlugin plugin,
            MarketRepository repository,
            Economy economy,
            Settings settings
    ) {
        this.plugin = plugin;
        this.repository = repository;
        this.economy = economy;
        this.settings = settings;
    }

    public void setSettings(Settings settings) {
        requireMainThread();
        this.settings = settings;
    }

    public List<Listing> getListings() {
        requireMainThread();
        List<Listing> result = new ArrayList<>(repository.all());
        result.sort(Comparator.comparingLong(Listing::getCreatedAt));
        return result;
    }

    public Listing getListing(UUID id) {
        requireMainThread();
        return repository.get(id);
    }

    public Listing findCheapest(ItemStack prototype, UUID buyer) {
        requireMainThread();
        Listing selected = null;
        for (Listing listing : repository.all()) {
            if (listing.getSellerId().equals(buyer)
                    || !listing.getItem().isSimilar(prototype)) {
                continue;
            }
            if (selected == null
                    || listing.getUnitPrice() < selected.getUnitPrice()
                    || (listing.getUnitPrice() == selected.getUnitPrice()
                    && listing.getCreatedAt() < selected.getCreatedAt())) {
                selected = listing;
            }
        }
        return selected;
    }

    public OperationResult sell(Player seller, long unitPrice) {
        requireMainThread();
        if (unitPrice < settings.getMinPrice() || unitPrice > settings.getMaxPrice()) {
            return OperationResult.failure("Цена должна быть от &6"
                    + Text.money(settings.getMinPrice()) + " &fдо &6"
                    + Text.money(settings.getMaxPrice()) + "&f");
        }

        int ownedListings = 0;
        for (Listing listing : repository.all()) {
            if (listing.getSellerId().equals(seller.getUniqueId())) {
                ownedListings++;
            }
        }
        if (ownedListings >= settings.getMaxListings()) {
            return OperationResult.failure("Достигнут лимит активных лотов: &6"
                    + settings.getMaxListings() + "&f");
        }

        ItemStack inHand = seller.getInventory().getItemInMainHand();
        String rejection = ItemPolicy.rejectionReason(inHand, settings);
        if (rejection != null) {
            return OperationResult.failure(rejection);
        }

        ItemStack offered = inHand.clone();
        Listing listing = new Listing(
                UUID.randomUUID(),
                seller.getUniqueId(),
                unitPrice,
                System.currentTimeMillis(),
                offered
        );

        seller.getInventory().setItemInMainHand(null);
        repository.put(listing);
        try {
            repository.save();
        } catch (IOException exception) {
            repository.remove(listing.getId());
            seller.getInventory().setItemInMainHand(offered);
            logStorageFailure("выставление лота", exception);
            return OperationResult.failure("Не удалось сохранить лот Предмет возвращён");
        }

        long total;
        try {
            total = Math.multiplyExact(unitPrice, offered.getAmount());
        } catch (ArithmeticException exception) {
            total = Long.MAX_VALUE;
        }
        return OperationResult.success("Вы выставили &6" + offered.getAmount()
                + " шт &fпо &6" + Text.money(unitPrice)
                + " &fза штуку Всего: &6" + Text.money(total) + "&f");
    }

    public OperationResult cancel(Player seller, UUID listingId) {
        requireMainThread();
        Listing listing = repository.get(listingId);
        if (listing == null || !listing.getSellerId().equals(seller.getUniqueId())) {
            return OperationResult.failure("Этот лот уже недоступен");
        }

        ItemStack item = listing.getItem();
        int amount = listing.getRemaining();
        if (!InventoryUtil.canFit(seller.getInventory(), item, amount)) {
            return OperationResult.failure("Освободите место в инвентаре перед снятием лота");
        }

        repository.remove(listingId);
        try {
            repository.save();
        } catch (IOException exception) {
            repository.put(listing);
            logStorageFailure("снятие лота", exception);
            return OperationResult.failure("Не удалось сохранить изменения Лот не снят");
        }

        InventoryUtil.giveOrDrop(seller, item, amount);
        return OperationResult.success("Лот снят Предметы возвращены");
    }

    public OperationResult purchase(Player buyer, UUID listingId, int amount) {
        requireMainThread();
        Listing listing = repository.get(listingId);
        if (listing == null) {
            return OperationResult.failure("Лот уже куплен или снят");
        }
        if (listing.getSellerId().equals(buyer.getUniqueId())) {
            return OperationResult.failure("Нельзя купить собственный лот");
        }
        if (amount <= 0 || amount > listing.getRemaining()) {
            return OperationResult.failure("На лоте уже нет выбранного количества");
        }

        ItemStack sample = listing.getItem();
        if (!InventoryUtil.canFit(buyer.getInventory(), sample, amount)) {
            return OperationResult.failure("Недостаточно места в инвентаре");
        }

        final long total;
        try {
            total = Math.multiplyExact(listing.getUnitPrice(), amount);
            long updatedPending = Math.addExact(repository.getPending(listing.getSellerId()), total);
            if (total <= 0 || total > MAX_EXACT_VAULT_INTEGER
                    || updatedPending > MAX_EXACT_VAULT_INTEGER) {
                throw new ArithmeticException("сумма вне диапазона");
            }
        } catch (ArithmeticException exception) {
            return OperationResult.failure("Сумма сделки слишком велика");
        }

        if (!economy.has(buyer, (double) total)) {
            return OperationResult.failure("Недостаточно денег Нужно &6"
                    + Text.money(total) + "&f");
        }
        EconomyResponse withdrawal = economy.withdrawPlayer(buyer, (double) total);
        if (!withdrawal.transactionSuccess()) {
            return OperationResult.failure("Экономика отклонила списание: "
                    + safeEconomyError(withdrawal));
        }

        boolean removed = amount == listing.getRemaining();
        listing.take(amount);
        if (removed) {
            repository.remove(listingId);
        }
        long previousPending = repository.getPending(listing.getSellerId());
        repository.setPending(listing.getSellerId(), previousPending + total);

        try {
            repository.save();
        } catch (IOException exception) {
            if (removed) {
                repository.put(listing);
            }
            listing.restore(amount);
            repository.setPending(listing.getSellerId(), previousPending);
            EconomyResponse refund = economy.depositPlayer(buyer, (double) total);
            if (!refund.transactionSuccess()) {
                plugin.getLogger().severe("КРИТИЧНО: не удалось вернуть "
                        + total + " игроку " + buyer.getUniqueId());
            }
            logStorageFailure("покупка", exception);
            return OperationResult.failure("Не удалось сохранить сделку Деньги возвращены");
        }

        InventoryUtil.giveOrDrop(buyer, sample, amount);
        payoutPending(listing.getSellerId());
        return OperationResult.success("Покупка успешна: &6" + amount
                + " шт &fза &6" + Text.money(total) + "&f");
    }

    public void payoutPending(UUID sellerId) {
        requireMainThread();
        long amount = repository.getPending(sellerId);
        if (amount <= 0) {
            return;
        }

        repository.setPending(sellerId, 0L);
        try {
            repository.save();
        } catch (IOException exception) {
            repository.setPending(sellerId, amount);
            logStorageFailure("подготовка выплаты", exception);
            return;
        }

        OfflinePlayer seller = Bukkit.getOfflinePlayer(sellerId);
        EconomyResponse response = economy.depositPlayer(seller, (double) amount);
        if (!response.transactionSuccess()) {
            repository.setPending(sellerId, amount);
            try {
                repository.save();
            } catch (IOException exception) {
                logStorageFailure("возврат отложенной выплаты", exception);
            }
            plugin.getLogger().warning("Vault отклонил выплату игроку " + sellerId
                    + ": " + safeEconomyError(response));
            return;
        }

        Player online = Bukkit.getPlayer(sellerId);
        if (online != null) {
            online.sendMessage(Text.prefix("Продажа завершена Получено &6"
                    + Text.money(amount) + "&f"));
        }
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Операции рынка разрешены только в основном потоке");
        }
    }

    private void logStorageFailure(String operation, IOException exception) {
        plugin.getLogger().severe("Ошибка хранилища (" + operation + "): "
                + exception.getMessage());
    }

    private String safeEconomyError(EconomyResponse response) {
        return response.errorMessage == null || response.errorMessage.trim().isEmpty()
                ? "неизвестная ошибка" : response.errorMessage;
    }
}
