package de.elportals;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class PortalStore {

    private static final long DEFAULT_COOLDOWN = 1500L;
    private static final String DEFAULT_SOUND = "ENTITY_ENDERMAN_TELEPORT";
    private static final String DEFAULT_PARTICLES = "PORTAL";
    private static final int DEFAULT_PARTICLE_COUNT = 18;
    private static final String DEFAULT_MESSAGE = "&aDu wurdest teleportiert!";

    private final ELPortals plugin;
    private final File file;

    private final Map<String, Portal> portals =
            new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public PortalStore(ELPortals plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "portals.yml");
    }

    public Collection<Portal> all() {
        return Collections.unmodifiableCollection(portals.values());
    }

    public Portal get(String name) {
        return portals.get(name);
    }

    public void put(Portal portal) {
        portals.put(portal.name(), portal);
    }

    public Portal remove(String name) {
        return portals.remove(name);
    }

    public void load() {
        portals.clear();

        if (!file.exists()) {
            return;
        }

        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("portals");

        if (root == null) {
            return;
        }

        for (String key : root.getKeys(false)) {
            ConfigurationSection p = root.getConfigurationSection(key);

            if (p == null) {
                continue;
            }

            try {
                ConfigurationSection settings = p.getConfigurationSection("settings");

                UUID worldId = UUID.fromString(p.getString("world"));
                UUID destinationWorldId =
                        UUID.fromString(p.getString("destination.world"));

                Portal portal = new Portal(
                        key,
                        worldId,

                        p.getInt("min.x"),
                        p.getInt("min.y"),
                        p.getInt("min.z"),

                        p.getInt("max.x"),
                        p.getInt("max.y"),
                        p.getInt("max.z"),

                        destinationWorldId,

                        p.getDouble("destination.x"),
                        p.getDouble("destination.y"),
                        p.getDouble("destination.z"),

                        (float) p.getDouble("destination.yaw"),
                        (float) p.getDouble("destination.pitch"),

                        settings == null || settings.getBoolean("enabled", true),

                        settings == null
                                ? DEFAULT_COOLDOWN
                                : Math.max(0L, settings.getLong("cooldown-ms", DEFAULT_COOLDOWN)),

                        settings == null
                                ? DEFAULT_SOUND
                                : settings.getString("teleport-sound", DEFAULT_SOUND),

                        settings == null
                                ? DEFAULT_PARTICLES
                                : settings.getString("particles", DEFAULT_PARTICLES),

                        settings == null
                                ? DEFAULT_PARTICLE_COUNT
                                : Math.max(0, settings.getInt("particle-count", DEFAULT_PARTICLE_COUNT)),

                        settings == null
                                ? DEFAULT_MESSAGE
                                : settings.getString("teleport-message", DEFAULT_MESSAGE)
                );

                portals.put(key, portal);

            } catch (Exception ex) {
                plugin.getLogger().warning(
                        "Invalid portal '" + key + "' skipped: " + ex.getMessage()
                );
            }
        }

        plugin.getLogger().info("Loaded " + portals.size() + " portal(s).");
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();

        for (Portal p : portals.values()) {
            String b = "portals." + p.name() + ".";

            y.set(b + "world", p.worldId().toString());

            y.set(b + "min.x", p.minX());
            y.set(b + "min.y", p.minY());
            y.set(b + "min.z", p.minZ());

            y.set(b + "max.x", p.maxX());
            y.set(b + "max.y", p.maxY());
            y.set(b + "max.z", p.maxZ());

            y.set(b + "destination.world", p.destinationWorldId().toString());
            y.set(b + "destination.x", p.destinationX());
            y.set(b + "destination.y", p.destinationY());
            y.set(b + "destination.z", p.destinationZ());
            y.set(b + "destination.yaw", p.destinationYaw());
            y.set(b + "destination.pitch", p.destinationPitch());

            y.set(b + "settings.enabled", p.enabled());
            y.set(b + "settings.cooldown-ms", p.cooldownMs());
            y.set(b + "settings.teleport-sound", p.teleportSound());
            y.set(b + "settings.particles", p.particles());
            y.set(b + "settings.particle-count", p.particleCount());
            y.set(b + "settings.teleport-message", p.teleportMessage());
        }

        try {
            if (!plugin.getDataFolder().exists()
                    && !plugin.getDataFolder().mkdirs()) {
                throw new IOException("Cannot create data folder");
            }

            y.save(file);

        } catch (IOException ex) {
            plugin.getLogger().severe(
                    "Saving portals failed: " + ex.getMessage()
            );
        }
    }
}
