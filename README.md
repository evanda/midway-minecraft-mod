# Midway Misc Mods

Three Fabric mods for Minecraft Java Edition 26.4.1 that run **only on the server**. Players join with the normal Minecraft launcher and nothing installed. The server sends them a resource pack when they join, built with [Polymer](https://modrinth.com/mod/polymer), so every new block, item and vehicle shows up in a plain game.

![Two black roadsters on parallel rails, one passing the other with its pop-up headlights raised](docs/screenshots/roadster-headlights.png)

## What the mods add

### Midway Misc Mods (`midway_misc`)

- **Roadster minecarts:** every rideable minecart looks like a black two-seat roadster. Carts run about three times faster on straight track and roll over a single missing rail.
- **Headlight greeting:** when two roadsters pass each other, or one drives past a parked one, both pop up their headlights and flash them. Press Space while driving to flash yours.
- **Dirt bike:** a classic trail bike you can paint with any dye. It needs no fuel and tops out at 16 blocks a second. A and D steer it, it climbs one-block steps, and a charged hop clears two blocks.
- **Races:** start and finish gates, checkpoint gates, a Race Controller, a Course Wand, leaderboards and jump ramps, all craftable from iron and vanilla parts. There are two ready-made courses, a bike park and a rail circuit.
- **Evanda:** a friendly character in a red shirt and jeans, carrying a purple book. He lives near spawn in a pleasant spot (a flower forest, meadow, sunflower field or cherry grove, by a bee nest if there is one), and comes back if he goes missing. Type `/evanda` to see where. Right-click him for a line from Proverbs (King James Version), Tennyson or Poe, or a Shakespearean insult, and some food once a day. He can't be hurt, and anyone who hits him is thrown high into the air and far back, then pecked by chickens for a few seconds.
- **Guide book:** every player gets the Midway Misc Guide on first join. It explains each mod, with crafting grids for the main recipes. Advancement trails point to what to try next.

![Six dirt bikes painted red, blue, white, green, yellow and black](docs/screenshots/dirt-bikes.png)

![A checkpoint gate, a start and finish gate and a leaderboard](docs/screenshots/race-gates.png)

![Evanda in a red shirt and jeans, holding a purple book](docs/screenshots/evanda.png)

### Midway Misc: Ligand Lab (`ligand_lab`)

Grow colored crystals from metals and ligands, the way coordination chemistry works.

- **Ores and salts:** nickel, cobalt and chromium ores, and a Lab Bench that turns ingots into metal salts.
- **Growing:** the Crystallizer takes water, a salt and a ligand, dissolves them over heat and grows a crystal as it cools. The color depends on the metal and the ligand, and slow cooling grows better crystals.
- **What crystals do:** a humidity sensor, an iron detector and a paramagnetic charm.

![Crystallizers, crystals in several colors and the Lab Bench](docs/screenshots/ligand-lab.png)

![Purple, red, blue, violet and pale blue crystals in front of the three new ores](docs/screenshots/crystals.png)

### Midway Misc: Heat Treat (`heat_treat`)

Alloys and heat treating.

- **Alloys:** tin and zinc ores, and the Alloy Crucible for bronze, brass, cupronickel, three carbon steels, stainless steel and cobalt-chrome.
- **Tools and armor:** bronze, steel, stainless and cobalt-chrome tools, and steel armor.
- **Heat treating:** the Forge heats a tool until it glows. Quench it in water or in oil in a cauldron, then temper it to its color, or anneal it. Every steel tool shows its hardness and toughness.

![The alloy crucible, metal blocks, three crucibles and a lit forge](docs/screenshots/heat-treat.png)

![The guide book showing the crafting grid for the dirt bike](docs/screenshots/guide-crafting-grid.png)

## Playing

Players need Minecraft Java Edition 26.4.1 and nothing else:

1. In the normal launcher, play **Minecraft: Java Edition** 26.4.1.
2. Click **Multiplayer**, then **Add Server**, and enter the server's address.
3. Click **Yes** when the server offers its resource pack.

[docs/INSTALL.md](docs/INSTALL.md) is the player guide, with fixes for common problems.

## Running a server

The server runs Fabric with Fabric API, Polymer and the three Midway Misc jars. The scripts in [server/](server/) do the rest. `start.sh` (Linux or Mac) or `start.bat` (Windows) checks the Minecraft EULA, puts the latest release's jars in the `mods` folder and starts the server. Each release lists every jar the server needs in `server-mods.txt`, and the scripts download from that list.

[docs/SERVER.md](docs/SERVER.md) covers first-time setup, moving a Realm world over, the whitelist, letting friends connect, backups and running it as a service.

### Operator commands

| Command | What it does |
| --- | --- |
| `/midwaymisc kit` | Gives you a test kit: rails, minecarts, a dirt bike, the race blocks, the guide, and samples from Ligand Lab and Heat Treat |
| `/midwaymisc track` | Builds a small powered rail loop where you stand, with a roadster, a dirt bike and two jump ramps |
| `/midwaymisc evanda` | Places another Evanda two blocks in front of you, facing you. Remove extra ones with `/kill` |
| `/midwaymisc evanda home` | Moves Evanda's home to where you stand, and him with it |
| `/midwaymisc set evandaAutoSpawn false` | Stops keeping an Evanda at his home (`true` turns it back on) |
| `/evanda` | For everyone: says where Evanda lives and how far away that is |
| `/race place bike_park`, `/race place rail_circuit` | Builds one of the two ready-made courses, replacing any course already there (rebuilding the same course in the same spot keeps its best times) |
| `/race list`, `/race top <course>`, `/race start <course>` | Lists courses, shows a course's best times, or starts a countdown for riders at the start gate (anyone can use these) |
| `/race laps`, `vehicles`, `rename` | Changes a course (operators and the course's owner) |
| `/race reset`, `/race remove` | Clears a course's times or removes the course (operators) |

Whoever places a Race Controller owns that course. Any rider can use the controller to start a countdown. On foot, the owner or an operator cycles the allowed vehicles (sneak to cycle laps), and the Course Wand relinks gates and leaderboards only for them; anyone else just sees the course. Breaking or replacing a controller removes its course and best times.
| `/midwaymisc` | Lists the settings, each number with its allowed range |
| `/midwaymisc set <name> <value>` | Changes a setting and saves it. A value outside the setting's range is set to the nearest end, and the reply gives the range |
| `/midwaymisc reload` | Rereads `config/midway_misc.json` |

![The test loop from /midwaymisc track](docs/screenshots/test-loop.png)

### Settings

Settings live in `config/midway_misc.json` on the server. If the file can't be read, the server starts with defaults and keeps the broken file as `midway_misc.json.bad-<time>`.

| Setting | Default | What it does |
| --- | --- | --- |
| `speedMultiplier` | 3.0 | Top speed of carts on straight track, times vanilla |
| `curveSpeedMultiplier` | 2.0 | Top speed on curves, times vanilla |
| `poweredRailBoost` | 2.0 | Extra push from powered rails |
| `gapBridging`, `maxGapBlocks`, `minBridgeSpeed` | on, 1, 2.0 | Rolling over a missing rail, and how fast a cart has to go to do it |
| `twoSeats` | off | A second seat in the roadster (a plain game draws both riders in the same spot) |
| `headlightGreeting`, `greetRadius`, `greetCooldownSeconds`, `greetRequiresRider` | on, 3.0, 10, off | When roadsters flash at each other |
| `bikeTopSpeed` | 16.0 | Bike top speed, in blocks a second |
| `bikeTurnDegrees` | 4.0 | How fast A and D turn the bike, in degrees a tick |
| `bikeHopHeight` | 2.25 | Height of a fully charged hop, in blocks |
| `bikePassenger` | off | A passenger seat on the bike |
| `raceIdleTimeoutMinutes` | 10 | How long a race waits for a racer before it's called off |
| `forceNewPhysics` | on | Vanilla's newer minecart physics for everyone. Gap bridging needs it, and players pick up a change when they next join |
| `roadsterModel` | on | Show carts as roadsters; off leaves plain minecarts (carts change as they load) |

## How it works with a plain game

Only the server knows the mods exist. Polymer turns everything into something a plain game understands:

- **Items** are sent as paper or a stick with our model from the resource pack. Tools and armor are sent as iron ones with our model.
- **Blocks** use spare vanilla block states drawn with our models. Crystals, crystallizers and quench oil are drawn by display entities.
- **The roadster** is a vanilla minecart with its body texture made clear, carrying a display of the roadster model.
- **The dirt bike** is an invisible, saddled, scaled-down horse carrying a display of the bike model. The server turns the rider's view on A and D, and pushes the bike off jump ramps.
- **The guide** is a written book.

The server also turns on vanilla's newer minecart physics for every player.

The resource pack is built by the server when it starts. Each release also carries an exact copy, and players download that copy from GitHub, falling back to the server itself if the copies differ or GitHub can't be reached ([docs/SERVER.md](docs/SERVER.md#the-resource-pack)).

[DESIGN.md](DESIGN.md) has the full design, with a section on the server-only version.

## Building

You need JDK 25.

```
./gradlew build
```

This compiles the three mods and runs the unit tests and the server game tests. The jars land in each mod's `build/libs/` folder.

`tools/plain_client_test.sh` starts a throwaway server with the mods and joins it from a plain game with no mods. It checks what players see and saves screenshots to `plain-client-test/build/run/clientGameTest/screenshots/`. On Linux without a screen, run it under `xvfb-run -a`. The screenshots in this README come from its `readme` scene:

```
xvfb-run -a tools/plain_client_test.sh readme
```

[docs/TESTING.md](docs/TESTING.md) lists what the tests cover.

## Releasing

To release, change `mod_version` in `gradle.properties`, add a section for it to `CHANGELOG.md`, and push to `main`. The release workflow builds, runs the tests and publishes a GitHub release with the jars and `server-mods.txt`. Pushes that don't change `gradle.properties` don't release.

## Adapting it

- **Layout:** `midway-misc-mods/`, `ligand-lab/` and `heat-treat/` are separate mods that share `gradle/mod.gradle`. You can drop the two workshop mods, or add your own next to them.
- **Textures and models:** most textures, models, recipes, guide pages and advancements are generated by the Python scripts in `tools/` (`gen_*.py`, which need Pillow). Change the script and rerun it rather than editing the output. Run `gen_help.py` after the others, because it adds the guide and advancement text to the language files they write. A few display models (`items/display/*` in Ligand Lab and Heat Treat, and Heat Treat's `models/display/oil_surface_*`) are hand-made.
- **Tuning data:** Ligand Lab's `chemistry.json` and Heat Treat's `steel.json` and `alloys.json` can be overridden by a data pack at the same path; `/reload` picks up changes.
- **Recipe book:** after adding or changing a recipe, run `python3 tools/gen_recipe_unlocks.py` so the recipe book can find it.
- **Guide pages:** each mod's guide pages are JSON files in `assets/<mod>/guide/`. Any installed mod's chapters appear in the guide, and a page with `"recipe": "<mod>:<id>"` draws that recipe's crafting grid.
- **New blocks, items and entities:** each one needs a stand-in for plain games. The shared helpers in `common/src/main/java` (copied into each mod's `poly/` and `help/` packages at build time) show how this project does it with Polymer.
- **Versions:** the Minecraft, Fabric and Polymer versions are in `gradle.properties`. Polymer has to match the Minecraft version exactly.

## License

MIT, see [LICENSE](LICENSE). Polymer, Fabric and Fabric API have their own licenses; the release links to them rather than bundling them.
