package ru.jointmarket.market;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import ru.jointmarket.JointMarketPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class MarketRepository {
    private final JointMarketPlugin plugin;
    private final File dataFile;
    private final Map<UUID, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, Long> pendingEarnings = new LinkedHashMap<>();

    public MarketRepository(JointMarketPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "listings.yml");
    }

    public void load() throws IOException {
        listings.clear();
        pendingEarnings.clear();
        Files.createDirectories(plugin.getDataFolder().toPath());
        if (!dataFile.isFile()) {
            save();
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection listingSection = yaml.getConfigurationSection("listings");
        if (listingSection != null) {
            for (String key : listingSection.getKeys(false)) {
                try {
                    ConfigurationSection section = listingSection.getConfigurationSection(key);
                    if (section == null) {
                        continue;
                    }
                    UUID id = UUID.fromString(key);
                    UUID seller = UUID.fromString(section.getString("seller", ""));
                    long price = section.getLong("unit-price");
                    long createdAt = section.getLong("created-at");
                    ItemStack item = section.getItemStack("item");
                    if (price <= 0 || item == null || item.getType().isAir() || item.getAmount() <= 0) {
                        throw new IllegalArgumentException("некорректные данные лота");
                    }
                    listings.put(id, new Listing(id, seller, price, createdAt, item));
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Пропущен повреждённый лот " + key + ": "
                            + exception.getMessage());
                }
            }
        }

        ConfigurationSection earningsSection = yaml.getConfigurationSection("pending-earnings");
        if (earningsSection != null) {
            for (String key : earningsSection.getKeys(false)) {
                try {
                    UUID owner = UUID.fromString(key);
                    long amount = earningsSection.getLong(key);
                    if (amount > 0) {
                        pendingEarnings.put(owner, amount);
                    }
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning("Пропущена повреждённая запись выплаты: " + key);
                }
            }
        }
    }

    public void save() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);
        for (Listing listing : listings.values()) {
            String path = "listings." + listing.getId();
            yaml.set(path + ".seller", listing.getSellerId().toString());
            yaml.set(path + ".unit-price", listing.getUnitPrice());
            yaml.set(path + ".created-at", listing.getCreatedAt());
            yaml.set(path + ".item", listing.getItem());
        }
        for (Map.Entry<UUID, Long> entry : pendingEarnings.entrySet()) {
            if (entry.getValue() > 0) {
                yaml.set("pending-earnings." + entry.getKey(), entry.getValue());
            }
        }

        Path target = dataFile.toPath();
        Path temporary = target.resolveSibling(dataFile.getName() + ".tmp");
        Files.write(
                temporary,
                yaml.saveToString().getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
        try {
            Files.move(
                    temporary,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public Collection<Listing> all() {
        return new ArrayList<>(listings.values());
    }

    public Listing get(UUID id) {
        return listings.get(id);
    }

    public void put(Listing listing) {
        listings.put(listing.getId(), listing);
    }

    public Listing remove(UUID id) {
        return listings.remove(id);
    }

    public int size() {
        return listings.size();
    }

    public long getPending(UUID owner) {
        Long value = pendingEarnings.get(owner);
        return value == null ? 0L : value;
    }

    public void setPending(UUID owner, long amount) {
        if (amount <= 0) {
            pendingEarnings.remove(owner);
        } else {
            pendingEarnings.put(owner, amount);
        }
    }
}

