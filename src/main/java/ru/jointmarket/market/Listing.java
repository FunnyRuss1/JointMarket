package ru.jointmarket.market;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class Listing {
    private final UUID id;
    private final UUID sellerId;
    private final long unitPrice;
    private final long createdAt;
    private final ItemStack item;

    public Listing(UUID id, UUID sellerId, long unitPrice, long createdAt, ItemStack item) {
        this.id = id;
        this.sellerId = sellerId;
        this.unitPrice = unitPrice;
        this.createdAt = createdAt;
        this.item = item.clone();
    }

    public UUID getId() {
        return id;
    }

    public UUID getSellerId() {
        return sellerId;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public ItemStack getItem() {
        return item.clone();
    }

    public int getRemaining() {
        return item.getAmount();
    }

    public void take(int amount) {
        if (amount <= 0 || amount > item.getAmount()) {
            throw new IllegalArgumentException("Некорректное количество");
        }
        item.setAmount(item.getAmount() - amount);
    }

    public void restore(int amount) {
        item.setAmount(item.getAmount() + amount);
    }
}

