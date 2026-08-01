package ru.jointmarket.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.jointmarket.JointMarketPlugin;
import ru.jointmarket.gui.MenuManager;
import ru.jointmarket.market.MarketService;
import ru.jointmarket.market.OperationResult;
import ru.jointmarket.util.Text;

public final class MarketCommand implements CommandExecutor {
    private final JointMarketPlugin plugin;
    private final MarketService service;
    private final MenuManager menus;

    public MarketCommand(
            JointMarketPlugin plugin,
            MarketService service,
            MenuManager menus
    ) {
        this.plugin = plugin;
        this.service = service;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("jointmarket.admin")) {
                sender.sendMessage(Text.prefix("Недостаточно прав"));
                return true;
            }
            plugin.reloadJointMarket();
            sender.sendMessage(Text.prefix("Конфигурация перезагружена"));
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(Text.prefix("Эту команду может выполнить только игрок"));
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission("jointmarket.use")) {
            player.sendMessage(Text.prefix("Недостаточно прав"));
            return true;
        }

        if (args.length == 0) {
            menus.openMain(player, 0);
            return true;
        }

        if (args[0].equalsIgnoreCase("my")) {
            menus.openMy(player, 0);
            return true;
        }

        if (args[0].equalsIgnoreCase("sell")) {
            if (!player.hasPermission("jointmarket.sell")) {
                player.sendMessage(Text.prefix("Недостаточно прав для продажи"));
                return true;
            }
            if (args.length != 2) {
                return true;
            }
            Long price = parsePositiveLong(args[1]);
            if (price == null) {
                player.sendMessage(Text.prefix("Цена должна быть целым положительным числом"));
                return true;
            }
            OperationResult result = service.sell(player, price);
            player.sendMessage(Text.prefix(result.getMessage()));
            return true;
        }

        return true;
    }

    private Long parsePositiveLong(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        for (int i = 0; i < raw.length(); i++) {
            if (!Character.isDigit(raw.charAt(i))) {
                return null;
            }
        }
        try {
            long value = Long.parseLong(raw);
            return value > 0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

}
