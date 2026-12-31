package de.elportals;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PortalManager implements Listener {

    private final ELPortals plugin;
    private final PortalStore store;

    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Set<UUID> teleporting = new HashSet<>();

    public PortalManager(ELPortals plugin, PortalStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {

        Location from = event.getFrom();
        Location to = event.getTo();

        if (to == null) return;

        if (from.getWorld() != null
                && from.getWorld().equals(to.getWorld())
                && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!player.hasPermission("elportals.use")) return;
        if (teleporting.contains(uuid)) return;

        long now = System.currentTimeMillis();

        for (Portal portal : store.all()) {

            if (!portal.enabled()) continue;
            if (!portal.contains(to)) continue;

            long cooldownUntil = cooldowns
                    .getOrDefault(uuid, Collections.emptyMap())
                    .getOrDefault(portal.name(), 0L);

            if (cooldownUntil > now) return;

            Location destination = portal.destination(plugin.getServer());

            if (destination == null) {
                player.sendMessage(
                        LegacyComponentSerializer.legacySection()
                                .deserialize("§cELPortals: Das Ziel ist aktuell nicht geladen.")
                );
                return;
            }

            teleporting.add(uuid);

            try {

                player.teleportAsync(destination).whenComplete((success, error) -> {

                    if (!plugin.isEnabled()) return;

                    try {

                        plugin.getServer().getScheduler().runTask(plugin, () -> {

                            if (!plugin.isEnabled()) return;

                            teleporting.remove(uuid);

                            if (error != null || !Boolean.TRUE.equals(success)) {
                                plugin.getLogger().warning(
                                        "Teleport für Spieler "
                                                + player.getName()
                                                + " über Portal "
                                                + portal.name()
                                                + " fehlgeschlagen."
                                );
                                return;
                            }

                            if (!player.isOnline()) return;

                            long cooldown = Math.max(0L, portal.cooldownMs());

                            cooldowns.computeIfAbsent(
                                    uuid,
                                    k -> new HashMap<>()
                            ).put(
                                    portal.name(),
                                    System.currentTimeMillis() + cooldown
                            );

                            playEffects(player, portal);
                        });

                    } catch (org.bukkit.plugin.IllegalPluginAccessException ex) {
                        // Plugin wurde während des asynchronen Vorgangs deaktiviert.
                    }
                });

            } catch (RuntimeException ex) {

                teleporting.remove(uuid);

                plugin.getLogger().warning(
                        "Teleport konnte nicht gestartet werden: "
                                + ex.getMessage()
                );
            }

            return;
        }
    }

    private void playEffects(Player player, Portal portal) {

        String message = portal.teleportMessage();

        if (message != null && !message.isEmpty()) {
            player.sendMessage(
                    LegacyComponentSerializer.legacyAmpersand()
                            .deserialize(message)
            );
        }

        String configuredSound = portal.teleportSound();

        if (configuredSound != null && !configuredSound.isBlank()) {

            String soundKeyString = configuredSound.toLowerCase(Locale.ROOT);

            NamespacedKey soundKey;

            if (soundKeyString.contains(":")) {
                soundKey = NamespacedKey.fromString(soundKeyString);
            } else {
                soundKey = NamespacedKey.minecraft(
                        soundKeyString.replace('_', '.')
                );
            }

            Sound sound = soundKey == null
                    ? null
                    : Registry.SOUND_EVENT.get(soundKey);

            if (sound != null) {

                player.playSound(
                        player.getLocation(),
                        sound,
                        0.8f,
                        1.1f
                );

            } else {

                plugin.getLogger().warning(
                        "Ungültiger Sound '" + configuredSound
                                + "' bei Portal " + portal.name()
                );
            }

        } else {

            plugin.getLogger().warning(
                    "Kein Sound konfiguriert bei Portal " + portal.name()
            );
        }

        try {

            Particle particle = Particle.valueOf(portal.particles());

            player.getWorld().spawnParticle(
                    particle,
                    player.getLocation().add(0, 1, 0),
                    Math.max(0, portal.particleCount()),
                    0.35,
                    0.5,
                    0.35,
                    0.02
            );

        } catch (IllegalArgumentException | NullPointerException ignored) {

            plugin.getLogger().warning(
                    "Ungültige Partikel bei Portal " + portal.name()
            );
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {

        UUID uuid = event.getPlayer().getUniqueId();

        cooldowns.remove(uuid);
        teleporting.remove(uuid);
    }
}
