package ru.jointmarket.gui;

import org.bukkit.inventory.ItemStack;

public final class MarketGroup {
    private final ItemStack prototype;
    private long totalAmount;
    private long totalValue;
    private long minPrice;

    public MarketGroup(ItemStack prototype, int amount, long unitPrice) {
        this.prototype = prototype.clone();
        this.prototype.setAmount(1);
        this.totalAmount = amount;
        this.totalValue = unitPrice * amount;
        this.minPrice = unitPrice;
    }

    public boolean matches(ItemStack item) {
        return prototype.isSimilar(item);
    }

    public void add(int amount, long unitPrice) {
        totalAmount += amount;
        totalValue += unitPrice * amount;
        minPrice = Math.min(minPrice, unitPrice);
    }

    public ItemStack getPrototype() {
        return prototype.clone();
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public long getAveragePrice() {
        return totalAmount == 0 ? 0 : totalValue / totalAmount;
    }

    public long getMinPrice() {
        return minPrice;
    }
}

