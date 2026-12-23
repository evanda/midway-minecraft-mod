# Running the Midway Misc Mods server

This is how to run the server on a home computer so everyone can play together. It takes about half an hour the first time.

## What you need

- A computer that stays on while people play, with sleep turned off and a wired network connection.
- Java 25 ([Adoptium Temurin 25](https://adoptium.net/temurin/releases/?version=25) works on Windows, Mac and Linux).
- 4 GB of memory for the server (6 GB above 8 players) and about 20 GB of disk for the world and backups.

## First-time setup

1. **Make a folder** for the server: `C:\minecraft` on Windows, or `/opt/minecraft` on Linux. Copy everything from this repo's `server/` folder into it.
2. **Get the Fabric server.** Go to [fabricmc.net/use/server](https://fabricmc.net/use/server/), choose Minecraft 26.4.1 and Loader 0.20.1, download the server jar into the folder, and keep its name (it starts with `fabric-server`).
3. **Settings.** On Linux copy `server.env.example` to `server.env` and fill it in. On Windows edit the three lines at the top of `start.bat`. `PACK_URL` is the link to the pack's `pack.toml`: `https://raw.githubusercontent.com/evanda/midway-minecraft-mod/packs/packs/workshop/pack.toml` for the Workshop pack, or the same link with `roadster` in place of `workshop` for the Midway Misc Pack. Each release updates the files behind that link. With `PACK_URL` set, the server updates its mods every time it starts.
4. **Mod updater.** Download `packwiz-installer-bootstrap.jar` from [its releases page](https://github.com/packwiz/packwiz-installer-bootstrap/releases) into the folder. Without `PACK_URL`, skip this and put the mods in a `mods` folder yourself: Fabric API and the three Midway Misc jars.
5. **First start.** Run `start.sh` (Linux) or double-click `start.bat` (Windows). It stops and asks about Minecraft's EULA. Read [the EULA](https://aka.ms/MinecraftEULA); if you agree, open `eula.txt`, change `eula=false` to `eula=true`, and save. Accepting it is your call as the server owner.
6. **Start it again** and wait for `Done`. Type `stop` to shut it down, then copy `server.properties.template` over `server.properties`.
7. **Bring the Realm world over** (below), then start again.
8. **Whitelist** (below).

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

Restart the server. With `PACK_URL` set it pulls the new mods by itself. Players update their pack in the Modrinth App (an Update button on the instance). Someone on an older version is told which pack version to install when they try to join.

## If the server is down

One player can open a copy of the world in single player and use Open to LAN for people in the same house.
