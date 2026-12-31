package de.elportals;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class PortalMenu {

    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.legacySection();

    private static final String TITLE =
            "§8ELPortals §7| §fPortalverwaltung";

    private PortalMenu() {}

    public static Inventory create(
            PortalStore store,
            org.bukkit.Server server
    ) {

        Inventory inv = Bukkit.createInventory(
                null,
                54,
                LEGACY.deserialize(TITLE)
        );

        int slot = 0;

        for (Portal portal : store.all()) {

            if (slot >= 45) break;

            Material material = portal.enabled()
                    ? Material.END_PORTAL_FRAME
                    : Material.BARRIER;

            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();

            if (meta == null) continue;

            meta.displayName(
                    LEGACY.deserialize(
                            (portal.enabled() ? "§a" : "§c")
                                    + portal.name()
                    )
            );

            World source = server.getWorld(portal.worldId());
            World target = server.getWorld(portal.destinationWorldId());

            List<String> lore = new ArrayList<>();

            lore.add("§7Status: "
                    + (portal.enabled() ? "§aAktiviert" : "§cDeaktiviert"));

            lore.add("");

            lore.add("§7Quellwelt: §f"
                    + (source == null ? "Unbekannt" : source.getName()));

            lore.add("§7Zielwelt: §f"
                    + (target == null ? "Nicht geladen" : target.getName()));

            lore.add("§7Zielkoordinaten:");

            lore.add("§f"
                    + String.format(
                            Locale.US,
                            "%.1f, %.1f, %.1f",
                            portal.destinationX(),
                            portal.destinationY(),
                            portal.destinationZ()
                    ));

            lore.add("");

            lore.add("§7Cooldown: §f"
                    + portal.cooldownMs() + " ms");

            lore.add("§7Sound: §f"
                    + portal.teleportSound());

            lore.add("§7Partikel: §f"
                    + portal.particles());

            lore.add("§7Partikelanzahl: §f"
                    + portal.particleCount());

            lore.add("");

            lore.add("§eVerwaltung über /elp");

            meta.lore(
                    lore.stream()
                            .map(LEGACY::deserialize)
                            .toList()
            );

            item.setItemMeta(meta);

            inv.setItem(slot++, item);
        }

        // Hilfebereich
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta im = info.getItemMeta();

        if (im != null) {

            im.displayName(
                    LEGACY.deserialize("§e§lELPortals Hilfe")
            );

            im.lore(
                    List.of(
                            "§7Portale: §f" + store.all().size(),
                            "",
                            "§eVerwaltungsbefehle:",
                            "§7/elp create <name>",
                            "§7/elp setdest <name>",
                            "§7/elp enable <name>",
                            "§7/elp disable <name>",
                            "§7/elp rename <alt> <neu>",
                            "§7/elp delete <name>",
                            "",
                            "§eInformationen:",
                            "§7/elp list",
                            "§7/elp info <name>"
                    ).stream()
                            .map(LEGACY::deserialize)
                            .toList()
            );

            info.setItemMeta(im);
        }

        inv.setItem(49, info);

        // Dekoration der unteren Inventarreihe
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();

        if (fm != null) {
            fm.displayName(Component.text(" "));
            filler.setItemMeta(fm);
        }

        for (int i = 45; i < 54; i++) {
            if (i != 49) {
                inv.setItem(i, filler);
            }
        }

        return inv;
    }
}
