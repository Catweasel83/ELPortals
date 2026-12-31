package de.elportals;

import org.bukkit.Location;
import org.bukkit.Server;

import java.util.UUID;

public record Portal(
        String name,
        UUID worldId,
        int minX, int minY, int minZ,
        int maxX, int maxY, int maxZ,
        UUID destinationWorldId,
        double destinationX,
        double destinationY,
        double destinationZ,
        float destinationYaw,
        float destinationPitch,
        boolean enabled,
        long cooldownMs,
        String teleportSound,
        String particles,
        int particleCount,
        String teleportMessage
) {

    // Rückwärtskompatibilität mit bisherigen Portal-Konstruktoren
    public Portal(
            String name,
            UUID worldId,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            UUID destinationWorldId,
            double destinationX,
            double destinationY,
            double destinationZ,
            float destinationYaw,
            float destinationPitch
    ) {
        this(
                name,
                worldId,
                minX, minY, minZ,
                maxX, maxY, maxZ,
                destinationWorldId,
                destinationX, destinationY, destinationZ,
                destinationYaw, destinationPitch,
                true,
                1500L,
                "ENTITY_ENDERMAN_TELEPORT",
                "PORTAL",
                18,
                "&aDu wurdest teleportiert!"
        );
    }

    public boolean contains(Location location) {
        if (location.getWorld() == null
                || !worldId.equals(location.getWorld().getUID())) {
            return false;
        }

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public Location destination(Server server) {
        var world = server.getWorld(destinationWorldId);

        return world == null
                ? null
                : new Location(
                        world,
                        destinationX,
                        destinationY,
                        destinationZ,
                        destinationYaw,
                        destinationPitch
                );
    }
}
