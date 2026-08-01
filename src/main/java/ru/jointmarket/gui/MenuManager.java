package ru.jointmarket.gui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.jointmarket.JointMarketPlugin;
import ru.jointmarket.market.Listing;
import ru.jointmarket.market.MarketService;
import ru.jointmarket.market.OperationResult;
import ru.jointmarket.util.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MenuManager {
    private static final int[] CONTENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int PREVIOUS_SLOT = 45;
    private static final int CENTER_SLOT = 49;
    private static final int NEXT_SLOT = 53;
    private static final int BUY_DECREASE_SLOT = 20;
    private static final int BUY_ITEM_SLOT = 22;
    private static final int BUY_INCREASE_SLOT = 24;
    private static final int BUY_BACK_SLOT = 45;
    private static final long CLICK_COOLDOWN_MS = 100L;

    private final JointMarketPlugin plugin;
    private final MarketService service;
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public MenuManager(JointMarketPlugin plugin, MarketService service) {
        this.plugin = plugin;
        this.service = service;
    }

    public void openMain(Player player, int requestedPage) {
        service.payoutPending(player.getUniqueId());
        List<MarketGroup> groups = buildGroups(player.getUniqueId());
        int pageCount = Math.max(1, (groups.size() + CONTENT_SLOTS.length - 1)
                / CONTENT_SLOTS.length);
        int page = clamp(requestedPage, 0, pageCount - 1);

        MainMenuHolder holder = new MainMenuHolder(page);
        Inventory inventory = Bukkit.createInventory(
                holder, 54, plugin.getSettings().getMarketTitle());
        holder.setInventory(inventory);

        int start = page * CONTENT_SLOTS.length;
        for (int i = 0; i < CONTENT_SLOTS.length && start + i < groups.size(); i++) {
            MarketGroup group = groups.get(start + i);
            int slot = CONTENT_SLOTS[i];
            holder.getTargets().put(slot, group.getPrototype());
            inventory.setItem(slot, groupIcon(group));
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, resourceArrow(
                    10002, "&eЛистать назад"));
        }
        inventory.setItem(CENTER_SLOT, button(
                Material.NETHER_STAR,
                "&6Мои товары"
        ));
        if (page + 1 < pageCount) {
            inventory.setItem(NEXT_SLOT, resourceArrow(
                    10003, "&eЛистать вперёд"));
        }
        player.openInventory(inventory);
    }

    public void openMy(Player player, int requestedPage) {
        List<Listing> owned = new ArrayList<>();
        for (Listing listing : service.getListings()) {
            if (listing.getSellerId().equals(player.getUniqueId())) {
                owned.add(listing);
            }
        }

        int pageCount = Math.max(1, (owned.size() + CONTENT_SLOTS.length - 1)
                / CONTENT_SLOTS.length);
        int page = clamp(requestedPage, 0, pageCount - 1);
        MyMenuHolder holder = new MyMenuHolder(page);
        Inventory inventory = Bukkit.createInventory(
                holder, 54, plugin.getSettings().getMyTitle());
        holder.setInventory(inventory);

        int start = page * CONTENT_SLOTS.length;
        for (int i = 0; i < CONTENT_SLOTS.length && start + i < owned.size(); i++) {
            Listing listing = owned.get(start + i);
            int slot = CONTENT_SLOTS[i];
            holder.getListingIds().put(slot, listing.getId());
            inventory.setItem(slot, ownListingIcon(listing));
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, resourceArrow(
                    10002, "&eЛистать назад"));
        }
        inventory.setItem(CENTER_SLOT, button(
                Material.CHEST,
                "&6Вернуться на рынок"
        ));
        if (page + 1 < pageCount) {
            inventory.setItem(NEXT_SLOT, resourceArrow(
                    10003, "&eЛистать вперёд"));
        }
        player.openInventory(inventory);
    }

    public void openBuy(Player player, UUID listingId, int requestedAmount, int returnPage) {
        Listing listing = service.getListing(listingId);
        if (listing == null || listing.getSellerId().equals(player.getUniqueId())) {
            player.sendMessage(Text.prefix("Лот уже недоступен"));
            openMain(player, returnPage);
            return;
        }

        int amount = clamp(requestedAmount, 1, listing.getRemaining());
        BuyMenuHolder holder = new BuyMenuHolder(listingId, amount, returnPage);
        Inventory inventory = Bukkit.createInventory(
                holder, 54, plugin.getSettings().getBuyTitle());
        holder.setInventory(inventory);

        inventory.setItem(BUY_DECREASE_SLOT, resourceArrow(
                10002,
                "&cУменьшить количество"
        ));
        inventory.setItem(BUY_ITEM_SLOT, buyIcon(listing, amount));
        inventory.setItem(BUY_INCREASE_SLOT, resourceArrow(
                10003,
                "&aУвеличить количество"
        ));
        inventory.setItem(BUY_BACK_SLOT, resourceArrow(
                10002, "&6Назад"));
        player.openInventory(inventory);
    }

    public void handleClick(Player player, MenuHolder holder, int rawSlot, ClickType click) {
        long now = System.currentTimeMillis();
        Long previous = lastClick.put(player.getUniqueId(), now);
        if (previous != null && now - previous < CLICK_COOLDOWN_MS) {
            return;
        }

        if (holder instanceof MainMenuHolder) {
            handleMain(player, (MainMenuHolder) holder, rawSlot);
        } else if (holder instanceof MyMenuHolder) {
            handleMy(player, (MyMenuHolder) holder, rawSlot);
        } else if (holder instanceof BuyMenuHolder) {
            handleBuy(player, (BuyMenuHolder) holder, rawSlot, click);
        }
    }

    private void handleMain(Player player, MainMenuHolder holder, int slot) {
        if (slot == PREVIOUS_SLOT && holder.getPage() > 0) {
            openMain(player, holder.getPage() - 1);
            return;
        }
        if (slot == NEXT_SLOT) {
            openMain(player, holder.getPage() + 1);
            return;
        }
        if (slot == CENTER_SLOT) {
            openMy(player, 0);
            return;
        }

        ItemStack target = holder.getTargets().get(slot);
        if (target == null) {
            return;
        }
        Listing cheapest = service.findCheapest(target, player.getUniqueId());
        if (cheapest == null) {
            player.sendMessage(Text.prefix("Подходящие лоты уже закончились"));
            openMain(player, holder.getPage());
            return;
        }
        openBuy(player, cheapest.getId(), 1, holder.getPage());
    }

    private void handleMy(Player player, MyMenuHolder holder, int slot) {
        if (slot == PREVIOUS_SLOT && holder.getPage() > 0) {
            openMy(player, holder.getPage() - 1);
            return;
        }
        if (slot == NEXT_SLOT) {
            openMy(player, holder.getPage() + 1);
            return;
        }
        if (slot == CENTER_SLOT) {
            openMain(player, 0);
            return;
        }

        UUID listingId = holder.getListingIds().get(slot);
        if (listingId == null) {
            return;
        }
        OperationResult result = service.cancel(player, listingId);
        player.sendMessage(Text.prefix(result.getMessage()));
        openMy(player, holder.getPage());
    }

    private void handleBuy(Player player, BuyMenuHolder holder, int slot, ClickType click) {
        if (slot == BUY_BACK_SLOT) {
            openMain(player, holder.getReturnPage());
            return;
        }
        if (slot == BUY_DECREASE_SLOT) {
            int step = click.isShiftClick() ? 16 : 1;
            openBuy(player, holder.getListingId(), holder.getAmount() - step,
                    holder.getReturnPage());
            return;
        }
        if (slot == BUY_INCREASE_SLOT) {
            int step = click.isShiftClick() ? 16 : 1;
            openBuy(player, holder.getListingId(), holder.getAmount() + step,
                    holder.getReturnPage());
            return;
        }
        if (slot != BUY_ITEM_SLOT) {
            return;
        }

        OperationResult result = service.purchase(
                player, holder.getListingId(), holder.getAmount());
        player.sendMessage(Text.prefix(result.getMessage()));
        if (result.isSuccessful()) {
            openMain(player, holder.getReturnPage());
        } else {
            Listing listing = service.getListing(holder.getListingId());
            if (listing == null) {
                openMain(player, holder.getReturnPage());
            } else {
                openBuy(player, listing.getId(), holder.getAmount(), holder.getReturnPage());
            }
        }
    }

    private List<MarketGroup> buildGroups(UUID viewer) {
        List<MarketGroup> groups = new ArrayList<>();
        for (Listing listing : service.getListings()) {
            if (listing.getSellerId().equals(viewer)) {
                continue;
            }
            MarketGroup found = null;
            for (MarketGroup group : groups) {
                if (group.matches(listing.getItem())) {
                    found = group;
                    break;
                }
            }
            if (found == null) {
                groups.add(new MarketGroup(
                        listing.getItem(), listing.getRemaining(), listing.getUnitPrice()));
            } else {
                found.add(listing.getRemaining(), listing.getUnitPrice());
            }
        }
        groups.sort(Comparator.comparing(group -> group.getPrototype().getType().name()));
        return groups;
    }

    private ItemStack groupIcon(MarketGroup group) {
        ItemStack icon = group.getPrototype();
        icon.setAmount(1);
        List<String> lore = existingLore(icon);
        lore.add("");
        lore.add(Text.color("&7Доступный объём: &6" + Text.money(group.getTotalAmount())));
        lore.add(Text.color("&7Лучшая цена: &6" + Text.money(group.getMinPrice())));
        lore.add(Text.color("&7Средняя ставка: &6" + Text.money(group.getAveragePrice())));
        setLore(icon, lore);
        return icon;
    }

    private ItemStack ownListingIcon(Listing listing) {
        ItemStack icon = listing.getItem();
        List<String> lore = existingLore(icon);
        lore.add("");
        lore.add(Text.color("&7Остаток лота: &6" + listing.getRemaining()));
        lore.add(Text.color("&7Стоимость единицы: &6" + Text.money(listing.getUnitPrice())));
        lore.add(Text.color("&7Стоимость всего лота: &6"
                + Text.money(listing.getUnitPrice() * listing.getRemaining())));
        setLore(icon, lore);
        return icon;
    }

    private ItemStack buyIcon(Listing listing, int amount) {
        ItemStack icon = listing.getItem();
        icon.setAmount(Math.min(amount, icon.getMaxStackSize()));
        List<String> lore = existingLore(icon);
        lore.add("");
        lore.add(Text.color("&7Единиц в заказе: &6" + amount));
        lore.add(Text.color("&7Стоимость единицы: &6" + Text.money(listing.getUnitPrice())));
        lore.add(Text.color("&7Стоимость заказа: &6" + Text.money(listing.getUnitPrice() * amount)));
        setLore(icon, lore);
        return icon;
    }

    private ItemStack button(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(name));
            List<String> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(Text.color(line));
            }
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack resourceArrow(int customModelData, String name) {
        ItemStack item = button(Material.STRUCTURE_VOID, name);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(customModelData);
            item.setItemMeta(meta);
        }
        return item;
    }

    private List<String> existingLore(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore() || meta.getLore() == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(meta.getLore());
    }

    private void setLore(ItemStack item, List<String> lore) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
