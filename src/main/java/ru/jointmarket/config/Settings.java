package ru.jointmarket.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import ru.jointmarket.util.Text;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

public final class Settings {
    private final String marketTitle;
    private final String myTitle;
    private final String buyTitle;
    private final long minPrice;
    private final long maxPrice;
    private final int maxListings;
    private final boolean allowArrows;
    private final boolean allowPotions;
    private final boolean allowEnchantments;
    private final boolean allowArmor;
    private final boolean allowWeapons;
    private final boolean allowEggs;
    private final Set<Material> blacklist;

    private Settings(
            String marketTitle,
            String myTitle,
            String buyTitle,
            long minPrice,
            long maxPrice,
            int maxListings,
            boolean allowArrows,
            boolean allowPotions,
            boolean allowEnchantments,
            boolean allowArmor,
            boolean allowWeapons,
            boolean allowEggs,
            Set<Material> blacklist
    ) {
        this.marketTitle = marketTitle;
        this.myTitle = myTitle;
        this.buyTitle = buyTitle;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.maxListings = maxListings;
        this.allowArrows = allowArrows;
        this.allowPotions = allowPotions;
        this.allowEnchantments = allowEnchantments;
        this.allowArmor = allowArmor;
        this.allowWeapons = allowWeapons;
        this.allowEggs = allowEggs;
        this.blacklist = Collections.unmodifiableSet(blacklist);
    }

    public static Settings from(FileConfiguration config, Logger logger) {
        long min = Math.max(1L, config.getLong("prices.min", 1L));
        long max = Math.max(min, config.getLong("prices.max", 1_000_000L));
        int limit = Math.max(1, config.getInt("limits.listings-per-player", 28));

        EnumSet<Material> blocked = EnumSet.noneOf(Material.class);
        List<String> names = config.getStringList("selling.blacklist");
        for (String name : names) {
            Material material = Material.matchMaterial(name);
            if (material == null) {
                logger.warning("Неизвестный материал в selling.blacklist: " + name);
            } else {
                blocked.add(material);
            }
        }

        return new Settings(
                Text.color(config.getString("menus.market-title", "&0JointMarket")),
                Text.color(config.getString("menus.my-title", "&0JointMarket")),
                Text.color(config.getString("menus.buy-title", "&0Покупка")),
                min,
                max,
                limit,
                config.getBoolean("selling.allow-arrows", false),
                config.getBoolean("selling.allow-potions-and-enchanted-books", false),
                config.getBoolean("selling.allow-enchanted-items", false),
                config.getBoolean("selling.allow-armor", false),
                config.getBoolean("selling.allow-weapons", false),
                config.getBoolean("selling.allow-spawn-eggs-and-spawners", false),
                blocked
        );
    }

    public String getMarketTitle() {
        return marketTitle;
    }

    public String getMyTitle() {
        return myTitle;
    }

    public String getBuyTitle() {
        return buyTitle;
    }

    public long getMinPrice() {
        return minPrice;
    }

    public long getMaxPrice() {
        return maxPrice;
    }

    public int getMaxListings() {
        return maxListings;
    }

    public boolean isAllowArrows() {
        return allowArrows;
    }

    public boolean isAllowPotions() {
        return allowPotions;
    }

    public boolean isAllowEnchantments() {
        return allowEnchantments;
    }

    public boolean isAllowArmor() {
        return allowArmor;
    }

    public boolean isAllowWeapons() {
        return allowWeapons;
    }

    public boolean isAllowEggs() {
        return allowEggs;
    }

    public Set<Material> getBlacklist() {
        return blacklist;
    }
}

