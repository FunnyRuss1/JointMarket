package ru.jointmarket;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import ru.jointmarket.command.MarketCommand;
import ru.jointmarket.config.Settings;
import ru.jointmarket.gui.MenuManager;
import ru.jointmarket.listener.MarketListener;
import ru.jointmarket.market.MarketRepository;
import ru.jointmarket.market.MarketService;

import java.io.IOException;

public final class JointMarketPlugin extends JavaPlugin {
    private Settings settings;
    private MarketRepository repository;
    private MarketService marketService;
    private MenuManager menuManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = Settings.from(getConfig(), getLogger());

        Economy economy = findEconomy();
        if (economy == null) {
            getLogger().severe("Не найден провайдер экономики Vault JointMarket отключён");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        repository = new MarketRepository(this);
        try {
            repository.load();
        } catch (IOException exception) {
            getLogger().severe("Не удалось загрузить listings.yml: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        marketService = new MarketService(this, repository, economy, settings);
        menuManager = new MenuManager(this, marketService);

        MarketCommand commandExecutor = new MarketCommand(this, marketService, menuManager);
        PluginCommand marketCommand = getCommand("market");
        if (marketCommand == null) {
            getLogger().severe("Команда market отсутствует в plugin.yml");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        marketCommand.setExecutor(commandExecutor);

        getServer().getPluginManager().registerEvents(
                new MarketListener(this, marketService, menuManager), this);
        getLogger().info("JointMarket включён Загружено лотов: " + repository.size());
    }

    @Override
    public void onDisable() {
        if (repository == null) {
            return;
        }
        try {
            repository.save();
        } catch (IOException exception) {
            getLogger().severe("Не удалось сохранить рынок при выключении: " + exception.getMessage());
        }
    }

    public void reloadJointMarket() {
        reloadConfig();
        settings = Settings.from(getConfig(), getLogger());
        if (marketService != null) {
            marketService.setSettings(settings);
        }
    }

    public Settings getSettings() {
        return settings;
    }

    private Economy findEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return null;
        }
        RegisteredServiceProvider<Economy> provider =
                getServer().getServicesManager().getRegistration(Economy.class);
        return provider == null ? null : provider.getProvider();
    }
}
