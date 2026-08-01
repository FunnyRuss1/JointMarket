package ru.jointmarket.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public abstract class MenuHolder implements InventoryHolder {
    private Inventory inventory;

    public final void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }
}

