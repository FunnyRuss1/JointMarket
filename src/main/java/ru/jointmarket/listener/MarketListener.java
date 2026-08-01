package ru.jointmarket.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import ru.jointmarket.JointMarketPlugin;
import ru.jointmarket.gui.MenuHolder;
import ru.jointmarket.gui.MenuManager;
import ru.jointmarket.market.MarketService;

public final class MarketListener implements Listener {
    private final JointMarketPlugin plugin;
    private final MarketService service;
    private final MenuManager menus;

    public MarketListener(
            JointMarketPlugin plugin,
            MarketService service,
            MenuManager menus
    ) {
        this.plugin = plugin;
        this.service = service;
        this.menus = menus;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (event.getRawSlot() < 0 || event.getRawSlot() >= top.getSize()) {
            return;
        }
        menus.handleClick(
                (Player) event.getWhoClicked(),
                (MenuHolder) top.getHolder(),
                event.getRawSlot(),
                event.getClick()
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTask(
                plugin,
                () -> service.payoutPending(event.getPlayer().getUniqueId())
        );
    }
}
