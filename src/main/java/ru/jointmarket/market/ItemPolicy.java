package ru.jointmarket.market;

import org.bukkit.Material;
import org.bukkit.block.Container;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import ru.jointmarket.config.Settings;

public final class ItemPolicy {
    private ItemPolicy() {
    }

    public static String rejectionReason(ItemStack item, Settings settings) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return "Возьмите продаваемый предмет в основную руку";
        }

        Material material = item.getType();
        if (settings.getBlacklist().contains(material)) {
            return "Этот предмет находится в чёрном списке";
        }

        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta
                && ((BlockStateMeta) meta).getBlockState() instanceof Container) {
            return "Контейнеры с вложенными предметами продавать нельзя";
        }

        String name = material.name();
        if (!settings.isAllowArrows() && (material == Material.ARROW
                || material == Material.SPECTRAL_ARROW || material == Material.TIPPED_ARROW)) {
            return "Продажа стрел отключена";
        }
        if (!settings.isAllowPotions() && (material == Material.POTION
                || material == Material.SPLASH_POTION
                || material == Material.LINGERING_POTION
                || material == Material.ENCHANTED_BOOK)) {
            return "Продажа зелий и зачарованных книг отключена";
        }
        if (!settings.isAllowEnchantments() && hasEnchantments(meta)) {
            return "Продажа зачарованных предметов отключена";
        }
        if (!settings.isAllowArmor() && (name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS")
                || material == Material.ELYTRA)) {
            return "Продажа брони отключена";
        }
        if (!settings.isAllowWeapons() && (name.endsWith("_SWORD")
                || name.endsWith("_AXE")
                || material == Material.BOW
                || material == Material.CROSSBOW
                || material == Material.TRIDENT)) {
            return "Продажа оружия отключена";
        }
        if (!settings.isAllowEggs() && (name.endsWith("_SPAWN_EGG")
                || material == Material.SPAWNER)) {
            return "Продажа яиц призыва и спавнеров отключена";
        }
        return null;
    }

    private static boolean hasEnchantments(ItemMeta meta) {
        if (meta == null) {
            return false;
        }
        if (meta.hasEnchants()) {
            return true;
        }
        return meta instanceof EnchantmentStorageMeta
                && ((EnchantmentStorageMeta) meta).hasStoredEnchants();
    }
}
