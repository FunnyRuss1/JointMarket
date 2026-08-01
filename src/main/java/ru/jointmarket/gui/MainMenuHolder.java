package ru.jointmarket.gui;

import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class MainMenuHolder extends MenuHolder {
    private final int page;
    private final Map<Integer, ItemStack> targets = new HashMap<>();

    public MainMenuHolder(int page) {
        this.page = page;
    }

    public int getPage() {
        return page;
    }

    public Map<Integer, ItemStack> getTargets() {
        return targets;
    }
}

