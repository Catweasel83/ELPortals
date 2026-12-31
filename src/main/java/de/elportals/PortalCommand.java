package de.elportals;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.*;

public final class PortalCommand implements CommandExecutor, TabCompleter, Listener {

    private final ELPortals plugin;
    private final PortalStore store;

    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    private static final String ADMIN_PERMISSION = "elportals.admin";

    public PortalCommand(ELPortals plugin, PortalStore store) {
        this.plugin = plugin;
        this.store = store;

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        // Öffentliche Befehle
        switch (sub) {
            case "list" -> {
                list(sender);
                return true;
            }

            case "info" -> {
                info(sender, args);
                return true;
            }
        }

        // Alle weiteren Befehle benötigen Administratorrechte
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage("§cDu hast keine Berechtigung für diesen Befehl!");
            return true;
        }

        if (sub.equals("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§aELPortals-Konfiguration neu geladen.");
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage("§cDieser Befehl kann nur von Spielern verwendet werden.");
            return true;
        }

        switch (sub) {

            case "gui" -> p.openInventory(
                    PortalMenu.create(store, plugin.getServer())
            );

            case "pos1" -> {
                pos1.put(
                        p.getUniqueId(),
                        p.getLocation().getBlock().getLocation()
                );
                p.sendMessage("§aPosition 1 gesetzt.");
            }

            case "pos2" -> {
                pos2.put(
                        p.getUniqueId(),
                        p.getLocation().getBlock().getLocation()
                );
                p.sendMessage("§aPosition 2 gesetzt.");
            }

            case "create" -> create(p, args);

            case "destination", "dest" ->
                    destination(p, args, false);

            case "setdest" ->
                    destination(p, args, true);

            case "delete", "remove" -> delete(p, args);

            case "enable" -> setEnabled(p, args, true);

            case "disable" -> setEnabled(p, args, false);

            case "rename" -> rename(p, args);

            default -> help(p);
        }

        return true;
    }

    private void create(Player p, String[] a) {

        if (a.length != 2) {
            p.sendMessage("§c/elp create <name>");
            return;
        }

        Location x = pos1.get(p.getUniqueId());
        Location y = pos2.get(p.getUniqueId());

        if (x == null || y == null) {
            p.sendMessage("§cZuerst /elp pos1 und /elp pos2 verwenden.");
            return;
        }

        if (!x.getWorld().equals(y.getWorld())) {
            p.sendMessage("§cBeide Ecken müssen in derselben Welt liegen.");
            return;
        }

        if (!a[1].matches("[A-Za-z0-9_-]{1,32}")
                || store.get(a[1]) != null) {
            p.sendMessage("§cUngültiger oder bereits verwendeter Name.");
            return;
        }

        Location d = p.getLocation();

        Portal portal = new Portal(
                a[1],
                x.getWorld().getUID(),

                Math.min(x.getBlockX(), y.getBlockX()),
                Math.min(x.getBlockY(), y.getBlockY()),
                Math.min(x.getBlockZ(), y.getBlockZ()),

                Math.max(x.getBlockX(), y.getBlockX()),
                Math.max(x.getBlockY(), y.getBlockY()),
                Math.max(x.getBlockZ(), y.getBlockZ()),

                d.getWorld().getUID(),
                d.getX(),
                d.getY(),
                d.getZ(),
                d.getYaw(),
                d.getPitch()
        );

        store.put(portal);
        store.save();

        p.sendMessage("§aPortal erstellt: §f" + portal.name());
        p.sendMessage("§7Ziel: aktuelle Position.");
    }

    private void destination(Player p, String[] a, boolean current) {

        if (current) {

            if (a.length != 2) {
                p.sendMessage("§c/elp setdest <name>");
                return;
            }

            Portal old = store.get(a[1]);

            if (old == null) {
                p.sendMessage("§cPortal nicht gefunden.");
                return;
            }

            updateDestination(old, p.getLocation());

            store.save();
            p.sendMessage("§aAktuelle Position als Portalziel gespeichert.");
            return;
        }

        if (a.length != 6) {
            p.sendMessage("§c/elp destination <name> <welt> <x> <y> <z>");
            return;
        }

        Portal old = store.get(a[1]);
        World world = plugin.getServer().getWorld(a[2]);

        if (old == null || world == null) {
            p.sendMessage("§cPortal oder geladene Welt nicht gefunden.");
            return;
        }

        try {

            double x = Double.parseDouble(a[3]);
            double y = Double.parseDouble(a[4]);
            double z = Double.parseDouble(a[5]);

            Location destination = new Location(
                    world,
                    x,
                    y,
                    z,
                    p.getLocation().getYaw(),
                    p.getLocation().getPitch()
            );

            updateDestination(old, destination);

            store.save();
            p.sendMessage("§aPortalziel aktualisiert.");

        } catch (NumberFormatException ex) {
            p.sendMessage("§cKoordinaten müssen Zahlen sein.");
        }
    }

    private void updateDestination(Portal old, Location d) {

        Portal updated = new Portal(
                old.name(),
                old.worldId(),

                old.minX(), old.minY(), old.minZ(),
                old.maxX(), old.maxY(), old.maxZ(),

                d.getWorld().getUID(),
                d.getX(),
                d.getY(),
                d.getZ(),
                d.getYaw(),
                d.getPitch(),

                old.enabled(),
                old.cooldownMs(),
                old.teleportSound(),
                old.particles(),
                old.particleCount(),
                old.teleportMessage()
        );

        store.put(updated);
    }

    private void setEnabled(Player p, String[] a, boolean enabled) {

        if (a.length != 2) {
            p.sendMessage(
                    enabled
                            ? "§c/elp enable <name>"
                            : "§c/elp disable <name>"
            );
            return;
        }

        Portal old = store.get(a[1]);

        if (old == null) {
            p.sendMessage("§cPortal nicht gefunden.");
            return;
        }

        Portal updated = new Portal(
                old.name(),
                old.worldId(),

                old.minX(), old.minY(), old.minZ(),
                old.maxX(), old.maxY(), old.maxZ(),

                old.destinationWorldId(),
                old.destinationX(),
                old.destinationY(),
                old.destinationZ(),
                old.destinationYaw(),
                old.destinationPitch(),

                enabled,
                old.cooldownMs(),
                old.teleportSound(),
                old.particles(),
                old.particleCount(),
                old.teleportMessage()
        );

        store.put(updated);
        store.save();

        p.sendMessage(
                enabled
                        ? "§aPortal aktiviert: §f" + old.name()
                        : "§cPortal deaktiviert: §f" + old.name()
        );
    }

    private void rename(Player p, String[] a) {

        if (a.length != 3) {
            p.sendMessage("§c/elp rename <alt> <neu>");
            return;
        }

        Portal old = store.get(a[1]);

        if (old == null) {
            p.sendMessage("§cPortal nicht gefunden.");
            return;
        }

        String newName = a[2];

        if (!newName.matches("[A-Za-z0-9_-]{1,32}")) {
            p.sendMessage("§cUngültiger Portalname.");
            return;
        }

        Portal existing = store.get(newName);

        if (existing != null && existing != old) {
            p.sendMessage("§cDieser Portalname ist bereits vergeben.");
            return;
        }

        store.remove(old.name());

        Portal renamed = new Portal(
                newName,
                old.worldId(),

                old.minX(), old.minY(), old.minZ(),
                old.maxX(), old.maxY(), old.maxZ(),

                old.destinationWorldId(),
                old.destinationX(),
                old.destinationY(),
                old.destinationZ(),
                old.destinationYaw(),
                old.destinationPitch(),

                old.enabled(),
                old.cooldownMs(),
                old.teleportSound(),
                old.particles(),
                old.particleCount(),
                old.teleportMessage()
        );

        store.put(renamed);
        store.save();

        p.sendMessage("§aPortal umbenannt: §f" + old.name()
                + " §7→ §f" + newName);
    }

    private void delete(Player p, String[] a) {

        if (a.length != 2) {
            p.sendMessage("§c/elp delete <name>");
            return;
        }

        if (store.remove(a[1]) == null) {
            p.sendMessage("§cPortal nicht gefunden.");
        } else {
            store.save();
            p.sendMessage("§aPortal gelöscht.");
        }
    }

    private void info(CommandSender sender, String[] a) {

        if (a.length != 2) {
            sender.sendMessage("§c/elp info <name>");
            return;
        }

        Portal q = store.get(a[1]);

        if (q == null) {
            sender.sendMessage("§cPortal nicht gefunden.");
            return;
        }

        World source = plugin.getServer().getWorld(q.worldId());
        World target = plugin.getServer().getWorld(q.destinationWorldId());

        sender.sendMessage("§d§lPortal: §f" + q.name());
        sender.sendMessage("§7Status: "
                + (q.enabled() ? "§aAktiviert" : "§cDeaktiviert"));

        sender.sendMessage("§7Quelle: §f"
                + (source == null ? "Unbekannt" : source.getName()));

        sender.sendMessage("§7Ziel: §f"
                + (target == null ? "Nicht geladen" : target.getName()));

        sender.sendMessage("§7Koordinaten: §f"
                + q.destinationX() + ", "
                + q.destinationY() + ", "
                + q.destinationZ());

        sender.sendMessage("§7Cooldown: §f" + q.cooldownMs() + " ms");
        sender.sendMessage("§7Sound: §f" + q.teleportSound());
        sender.sendMessage("§7Partikel: §f" + q.particles());
    }

    private void list(CommandSender sender) {

        sender.sendMessage("§6ELPortals: §e"
                + store.all().size() + " Portal(e)");

        for (Portal portal : store.all()) {
            sender.sendMessage("§7- §f" + portal.name()
                    + (portal.enabled() ? " §a(Aktiv)" : " §c(Inaktiv)"));
        }
    }

    private void help(CommandSender sender) {

        sender.sendMessage("§6--- ELPortals 0.3.0 ---");

        sender.sendMessage("§e/elp help §7- Hilfe");
        sender.sendMessage("§e/elp list §7- Portale auflisten");
        sender.sendMessage("§e/elp info <name> §7- Portalinformationen");

        if (sender.hasPermission(ADMIN_PERMISSION)) {

            sender.sendMessage("§8--- Administrator ---");
            sender.sendMessage("§e/elp gui §7- Portalverwaltung");
            sender.sendMessage("§e/elp pos1 | pos2 §7- Bereich markieren");
            sender.sendMessage("§e/elp create <name> §7- Portal erstellen");
            sender.sendMessage("§e/elp setdest <name> §7- Ziel ändern");
            sender.sendMessage("§e/elp destination <name> <welt> <x> <y> <z>");
            sender.sendMessage("§e/elp delete <name> §7- Portal löschen");
            sender.sendMessage("§e/elp enable <name> §7- Portal aktivieren");
            sender.sendMessage("§e/elp disable <name> §7- Portal deaktivieren");
            sender.sendMessage("§e/elp rename <alt> <neu> §7- Portal umbenennen");
            sender.sendMessage("§e/elp reload §7- Konfiguration neu laden");
        }
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent e) {

        String inventoryTitle =
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                        .legacySection()
                        .serialize(e.getView().title());

        if (!inventoryTitle.equals("§8ELPortals §7| §fPortalverwaltung")) {
            return;
        }

        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }

        if (!p.hasPermission(ADMIN_PERMISSION)) {
            p.closeInventory();
            p.sendMessage("§cKeine Berechtigung.");
            return;
        }

        if (e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }

        if (e.getCurrentItem() == null
                || !e.getCurrentItem().hasItemMeta()) {
            return;
        }

        net.kyori.adventure.text.Component displayName =
                e.getCurrentItem().getItemMeta().displayName();

        if (displayName == null) {
            return;
        }

        String name = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                .legacySection()
                .serialize(displayName)
                .replaceAll("§[0-9a-fk-or]", "");

        Portal portal = store.get(name);

        if (portal == null) {
            return;
        }

        if (e.getClick() == org.bukkit.event.inventory.ClickType.RIGHT) {
            info(p, new String[]{"info", portal.name()});
            return;
        }

        if (e.getClick() != org.bukkit.event.inventory.ClickType.LEFT) {
            return;
        }

        boolean newStatus = !portal.enabled();

        setEnabled(
                p,
                new String[]{newStatus ? "enable" : "disable", portal.name()},
                newStatus
        );

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (p.isOnline()) {
                p.openInventory(
                        PortalMenu.create(store, plugin.getServer())
                );
            }
        });
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {

        if (args.length == 1) {

            List<String> commands = new ArrayList<>(
                    List.of("help", "list", "info")
            );

            if (sender.hasPermission(ADMIN_PERMISSION)) {
                commands.addAll(List.of(
                        "gui", "pos1", "pos2", "create",
                        "destination", "setdest", "delete",
                        "enable", "disable", "rename", "reload"
                ));
            }

            return partial(commands, args[0]);
        }

        if (args.length == 2 && sender.hasPermission(ADMIN_PERMISSION)) {

            if (List.of(
                    "delete", "remove", "destination", "dest",
                    "setdest", "info", "enable", "disable", "rename"
            ).contains(args[0].toLowerCase(Locale.ROOT))) {

                return partial(
                        store.all().stream().map(Portal::name).toList(),
                        args[1]
                );
            }
        }

        if (args.length == 3
                && sender.hasPermission(ADMIN_PERMISSION)
                && List.of("destination", "dest").contains(
                        args[0].toLowerCase(Locale.ROOT))) {

            return partial(
                    plugin.getServer().getWorlds()
                            .stream().map(World::getName).toList(),
                    args[2]
            );
        }

        return List.of();
    }

    private List<String> partial(List<String> list, String token) {

        return list.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT)
                        .startsWith(token.toLowerCase(Locale.ROOT)))
                .toList();
    }
}
