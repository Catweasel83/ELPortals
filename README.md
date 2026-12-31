# ELPortals 0.4.1

A clean-room Paper plugin implementation. No Multiverse-Portals source code is included.

## Compatibility
- Compiled against Paper API 26.3 (`26.3.build.266-stable`).
- Java 25.
- Intended to run on compatible Paper 26.3 and 26.4.1 servers; 26.4.1 compatibility still requires an actual server test.
- Multiverse-Core is optional. ELPortals stores its own portals and uses Bukkit/Paper loaded worlds, including worlds loaded by Multiverse-Core.

## Build
Install JDK 25 and Maven, then run `mvn clean package`.

Output: `target/ELPortals-0.4.1.jar`.

## Commands
- `/elp gui`
- `/elp pos1`
- `/elp pos2`
- `/elp create <name>`
- `/elp setdest <name>` — saves your current position as destination
- `/elp destination <name> <world> <x> <y> <z>`
- `/elp delete <name>`
- `/elp list`
- `/elp info <name>`
- `/elp reload`

## Permissions
- `elportals.admin` (default op)
- `elportals.use` (default true)

Portal definitions are stored in `plugins/ELPortals/portals.yml`.
Settings are in `plugins/ELPortals/config.yml`.

## Status
Development build. ELPortals provides a graphical portal overview with controls to enable and disable individual portals. Right-clicking a portal displays additional information.

Further features, improvements, and a comprehensive integration test suite are planned for future releases.

Back up your server before testing.
