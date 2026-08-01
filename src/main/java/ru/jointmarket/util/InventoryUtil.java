package ru.jointmarket.util;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;

public final class InventoryUtil {
    private InventoryUtil() {
    }

    public static boolean canFit(PlayerInventory inventory, ItemStack sample, int amount) {
        int remaining = amount;
        int maxStack = sample.getMaxStackSize();

        for (ItemStack current : inventory.getStorageContents()) {
            if (current == null || current.getType().isAir()) {
                remaining -= maxStack;
            } else if (current.isSimilar(sample)) {
                remaining -= Math.max(0, maxStack - current.getAmount());
            }
            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    public static void giveOrDrop(Player player, ItemStack sample, int amount) {
        int remaining = amount;
        int maxStack = sample.getMaxStackSize();
        while (remaining > 0) {
            ItemStack part = sample.clone();
            part.setAmount(Math.min(maxStack, remaining));
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(part);
            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            remaining -= part.getAmount();
        }
    }
}

