package ru.jointmarket.util;

import org.bukkit.ChatColor;

public final class Text {
    private Text() {
    }

    public static String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', value == null ? "" : value);
    }

    public static String money(long value) {
        return Long.toString(value);
    }

    public static String prefix(String message) {
        return color("&6JointMarket &8» &f" + message);
    }
}
