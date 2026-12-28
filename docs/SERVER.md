# Running the Midway Misc Mods server

This is how to run the server on a home computer so everyone can play together. It takes about half an hour the first time.

## What you need

- A computer that stays on while people play, with sleep turned off and a wired network connection.
- Java 25 ([Adoptium Temurin 25](https://adoptium.net/temurin/releases/?version=25) works on Windows, Mac and Linux).
- 4 GB of memory for the server (6 GB above 8 players) and about 20 GB of disk for the world and backups.

## First-time setup

Only the server runs mods. Players use the normal Minecraft launcher with nothing installed; the server sends them a resource pack when they join.

1. **Make a folder** for the server: `C:\minecraft` on Windows, or `/opt/minecraft` on Linux or a Mac. Copy everything from this repo's `server/` folder into it.
2. **Get the Fabric server.** Go to [fabricmc.net/use/server](https://fabricmc.net/use/server/), choose Minecraft 26.4.1 and Loader 0.20.1, download the server jar into the folder, and keep its name (it starts with `fabric-server`).
3. **Settings.** On Linux or a Mac, copy `server.env.example` to `server.env` and change it if you like. On Windows, edit the three lines at the top of `start.bat`. With `AUTO_UPDATE=yes` (the default), the start script puts the latest release in the `mods` folder every time it starts: the three Midway Misc jars, Fabric API and Polymer. Each download is checked against the release's `server-mods.sha256`; if a jar doesn't match, the script keeps the mods you already have. To manage the `mods` folder by hand instead, set `AUTO_UPDATE=no`, download the jars that the release's `server-mods.txt` lists and check them with `sha256sum -c server-mods.sha256`.
4. **First start.** Run `start.sh` (Linux or Mac) or double-click `start.bat` (Windows). It stops and asks about Minecraft's EULA. Read [the EULA](https://aka.ms/MinecraftEULA); if you agree, open `eula.txt`, change `eula=false` to `eula=true`, and save. Accepting it is your call as the server owner.
5. **Start it again** and wait for `Done` and `Resource pack created`. Type `stop` to shut it down, then copy `server.properties.template` over `server.properties`.
6. **Bring the Realm world over** (below), then start again.
7. **Whitelist** (below).

## The resource pack

The mods build the pack themselves each time the server starts, so there's nothing to host. The first start writes `config/polymer/auto-host.json` with the pack turned on and required. Players who decline it can't join; the install guide tells them how to turn server packs back on.

Players download the pack from the GitHub release for the server's version, which carries an exact copy (`midway-misc-resource-pack.zip`). This avoids home routers that stall when a player inside the house joins by the public address and the download loops back through the router. The server checks the release's copy against the pack it built: if they differ (another mod adds to the pack) or GitHub can't be reached, it sends the pack itself on the Minecraft port, as before. The server log says which, with a line starting `This version's release has the resource pack` or `players get it from this server`.

- `/midwaymisc set packFromGitHub false` always serves the pack from the server (`true` goes back to GitHub). It applies to the next player who joins.
- `packBaseUrl` in `config/midway_misc.json` is where releases are downloaded from. Change it only if you build and release your own copy of this project.
- `settings.forced_address` in `auto-host.json` only matters when the server serves the pack itself. You can leave it or set it back to `""`.

## Testing as an operator

Make yourself an operator in the server window with `op <your name>`. Then, in the game:

- `/midwaymisc kit` gives you a test kit: rails, minecarts, a dirt bike, the race blocks, the guide and samples from Ligand Lab and Heat Treat.
- Evanda, a friendly character, lives at a pleasant spot near spawn: on the first start the server picks the nearest flower forest, meadow, sunflower field or cherry grove within about 640 blocks (by a bee nest if there is one), or else a spot near spawn and plants flowers around it. The server log says where (`Evanda's home: x y z`), and anyone can type `/evanda` to find out. He comes back home a few seconds after he's removed. The spot is kept in `world/midway_misc_evanda.json`.
- `/midwaymisc evanda home` moves his home to where you stand. `/midwaymisc set evandaAutoSpawn false` stops keeping him there (he stays until you `/kill` him). `/midwaymisc evanda` places extra copies of him in front of you; `/kill` removes those for good.
- `/midwaymisc track` builds a small powered rail loop where you stand, with a roadster on it, a dirt bike and two jump ramps. Right-click the roadster to get in.
- `/race place bike_park` and `/race place rail_circuit` build the two full courses, replacing any other course in that spot. Rebuilding the same course in the same place, for example after griefing, keeps its best times. Players can craft race blocks and build their own; the player who places a controller owns that course, and only they or an operator can change it.
- `/midwaymisc` lists the settings with each number's allowed range, `/midwaymisc set <name> <value>` changes one (for example `/midwaymisc set twoSeats true` for the roadster's second seat), and `/midwaymisc reload` rereads `config/midway_misc.json`.

## Moving the Realm world

1. The Realm owner opens Minecraft, goes to Realms, picks the Realm, then Configure Realm, World Backups, Download Latest.
2. The world lands in that player's `saves` folder as a single-player world.
3. Stop the server. Copy that world folder into the server folder and name it `world` (delete or rename the empty `world` the server made).
4. Start the server. The Realm keeps its own copy, so nothing is lost if you change your mind.

The server has to be on Minecraft 26.4.1 or newer than the Realm, since a world can't move to an older version.

## Who can join

In the server window, type `whitelist add <player name>` for each player. Only names on the list can join, even if someone else gets the address. `op <name>` gives someone admin powers; keep that to yourself and anyone you choose.

## How friends connect

- **In the house:** they join with the server computer's local address, like `192.168.1.20`. Give that computer a fixed address in your router's settings (often called a DHCP reservation) so it doesn't change.
- **From their own homes:** in your router, forward TCP port 25565 to that fixed address, and share your home's public address (or a free dynamic DNS name if it changes). Keep the whitelist on.
- Allow TCP port 25565 through the server computer's firewall either way.

## Keeping it running (Linux)

```
sudo useradd -r -m -d /opt/minecraft minecraft
sudo chown -R minecraft:minecraft /opt/minecraft
sudo cp /opt/minecraft/midway-minecraft*.service /opt/minecraft/midway-minecraft-backup.timer /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now midway-minecraft midway-minecraft-backup.timer
```

- `sudo systemctl status midway-minecraft` shows whether it's running; `journalctl -u midway-minecraft -f` shows its log.
- The backup runs every night at 4 am: it stops the server for about a minute, saves `backups/world-DATE.tar.gz`, keeps the newest 7 and starts the server again.
- To restore a backup: stop the server, move `world` aside, unpack the backup (`tar -xzf backups/world-DATE.tar.gz`), start the server.

## Keeping it running (Windows)

- In Task Scheduler, create a task that runs `start.bat` at startup.
- For backups, copy the `world` folder somewhere safe while the server is stopped. Once a week is fine to start.

## After each release

Restart the server. With `AUTO_UPDATE=yes` it fetches the new mods by itself, and players get the new resource pack the next time they join. Players never update anything.

## If the server is down

Wait for it to come back. Don't open a copy of the server's world in single player: without the mods, the game removes the mod blocks and items from that copy.
