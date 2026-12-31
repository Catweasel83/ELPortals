package de.elportals;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class ELPortals extends JavaPlugin {

    private PortalStore store;

    @Override
    public void onEnable() {

        saveDefaultConfig();

        // PortalStore initialisieren und Daten laden
        store = new PortalStore(this);
        store.load();

        // PortalManager registrieren
        PortalManager manager = new PortalManager(this, store);
        getServer().getPluginManager().registerEvents(manager, this);

        // PortalCommand registrieren
        PortalCommand command = new PortalCommand(this, store);

        if (getCommand("elportals") == null) {
            getLogger().severe(
                    "Missing elportals command in plugin.yml."
            );

            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        getCommand("elportals").setExecutor(command);
        getCommand("elportals").setTabCompleter(command);

        boolean multiverse =
                Bukkit.getPluginManager().getPlugin("Multiverse-Core") != null;

        showStartupBanner();

        getLogger().info("ELPortals 0.4.1 enabled successfully.");

        getLogger().info(
                "Multiverse-Core detected: " + multiverse + " (optional)."
        );
    }

    public PortalStore getPortalStore() {
        return store;
    }

    private void showStartupBanner() {

        Bukkit.getConsoleSender().sendMessage(Component.empty());

        Bukkit.getConsoleSender().sendMessage(
                Component.text(
                        "================================================",
                        NamedTextColor.DARK_AQUA
                )
        );

        Bukkit.getConsoleSender().sendMessage(
                Component.text(
                        "             ELPortals v0.4.1",
                        NamedTextColor.AQUA
                )
        );

        Bukkit.getConsoleSender().sendMessage(Component.empty());

        Bukkit.getConsoleSender().sendMessage(
                Component.text(
                        "             Author: Catweasel",
                        NamedTextColor.GOLD
                )
        );

        Bukkit.getConsoleSender().sendMessage(
                Component.text(
                        "             Status: Successfully enabled",
                        NamedTextColor.GREEN
                )
        );

        Bukkit.getConsoleSender().sendMessage(
                Component.text(
                        "================================================",
                        NamedTextColor.DARK_AQUA
                )
        );

        Bukkit.getConsoleSender().sendMessage(Component.empty());
    }

    @Override
    public void onDisable() {

        if (store != null) {
            store.save();
            getLogger().info("Portal data saved.");
        }
    }
}
