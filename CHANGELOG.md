# Changelog

## 2.2.2 (December 27, 2026)

**Evanda**
- Evanda now lives in every world by himself. On the first start after the update, the server picks a pleasant spot near spawn: the nearest flower forest, meadow, sunflower field or cherry grove within about 640 blocks, next to a bee nest if there is one, or else a spot near spawn with flowers planted around it. He strolls a few blocks around his home, never despawns, and comes back a few seconds after he's removed.
- `/evanda`, for everyone, says where he lives and how far away that is. Operators move his home with `/midwaymisc evanda home` and turn this off with `/midwaymisc set evandaAutoSpawn false`. `/midwaymisc evanda` still places extra copies of him.
- Hitting him now throws you about 14 blocks up and 15 blocks back (it was 7 straight up). You still land without fall damage, and the chickens find you where you land.

## 2.2.1 (December 27, 2026)

**Resource pack from GitHub**
- Players now download the resource pack from the GitHub release instead of from the Minecraft server. Some home routers stall when a player inside the house joins by the public address and the pack download loops back through the router; a download from GitHub skips the router. Each release now carries `midway-misc-resource-pack.zip` and its SHA-1, built exactly as the server builds the pack.
- The server checks that the release's pack is the same as the one it built itself. If it isn't (other mods add to the pack), or GitHub can't be reached, the server sends the pack itself as before.
- `/midwaymisc set packFromGitHub false` always serves the pack from the server. `packBaseUrl` in `config/midway_misc.json` points a copy of this project at its own releases.

**Fixes**

- Hitting Evanda can no longer kill you: the chickens stop pecking at two hearts.
- Evanda's revenge chickens drop no meat, feathers or experience when killed, so hitting him is no longer a free chicken farm.
- Renaming a course with `/race rename` no longer cancels races under way on it.
- `/race start` for a course in another dimension says so instead of starting riders who happen to be at the same spot.
- A settings file the server can't read no longer stops it from starting. It is kept as `midway_misc.json.bad-…` before the defaults are written.
- Server scripts: `update-mods.sh` and `update-mods.ps1` check the release list before using it, and `backup.sh` never deletes every backup when `KEEP_BACKUPS` is 0 or not a number.
- Releases now carry `server-mods.sha256`, and the update scripts check every downloaded jar against it before anything goes into `mods`. A jar that doesn't match leaves the current mods in place. Older releases without the file still update, with a warning.
- The headlight greeting checks only the roadsters loaded in each world instead of every entity, every tick.
- A lit forge with nothing on it, and a crucible cooling off its heat, now save their progress, so a restart no longer hands back burnt fuel or melting.
- A coal block goes only into an empty forge. Before, it could go in just under the fuel cap and nearly double it.
- `/midwaymisc` shows each number setting's allowed range, and `/midwaymisc set` says so when it pulls a value into range.
- The guide's Races chapter has a page on the race commands: list, top and start for everyone, and laps, vehicles and rename for a course's owner.

## 2.2.0 (December 25, 2026)

Fixes and improvements from the December 2026 audit.

**Races**
- Whoever places a Race Controller owns its course. Only the owner or an operator can change it with the controller, the Course Wand (gates and leaderboard links) or `/race laps`, `vehicles` and `rename`; anyone else just sees the course. Riders can still start a countdown.
- Race Controllers, gates, leaderboards, jump ramps and the Course Wand can be crafted from iron and vanilla parts. The guide shows the recipes.
- A course goes with its controller however the controller is removed (breaking, explosions, `/setblock`), taking its best times and board links with it. Pistons can't move a controller. `/race place` over an old course replaces it, but rebuilding the same course in the same spot keeps its best times, board links and owner.
- Group races start in any dimension, and players who leave mid-race no longer count as rivals.
- Race data is saved safely: a damaged file is kept as `.bad-…` and never overwritten.

**Roadster and dirt bike**
- Only roadsters flash their headlights, and Space flashes them only for the driver while the greeting is on.
- Dyeing a placed bike earns Fresh Paint. Checkered Flag now sits under the root advancement.

**Ligand Lab**
- Every crystal has its own real colour, now including cobalt(III) with water, oxalate or phen, iron(III) with phen, copper(II) with phen and chromium(III) with oxalate or phen, and formulas follow the geometry (for example [CoCl₄]²⁻ and [CrCl₆]³⁻), with brackets around en and ox.
- Iron(III) with en now fails like iron(III) with ammonia, leaving rust-coloured sludge instead of a crystal.
- The crystallizer refuses a ligand once the salt has dissolved, and a second salt of the same metal, without using them up.
- Sea salt comes only from water bottles, not from any potion.
- The paramagnetic charm no longer pulls back items you just threw, and the iron detector scans far less.
- `chemistry.json` can be overridden by a data pack, and `/reload` picks up changes.

**Heat Treat**
- Breaking a forge, alloy crucible or crystallizer drops what's inside (unburnt forge fuel comes back as the coal, charcoal or coal blocks that went in).
- Every temper colour can be caught: hardened tools heat more slowly through the temper range, and the forge names the colour. Heating past 600 °C softens the tool.
- Crucible tip-out gives back exactly what went in, including charcoal, each steel grade and other mods' nickel, chromium and cobalt.
- The tool's glow matches the forge's readout, and the forge sends far less network traffic.
- The root advancement accepts any alloy. Spectators can't quench.
- `steel.json` and `alloys.json` can be overridden by a data pack.

**Server**
- The resource-pack prompt names only what the installed mods add.
- Heat Treat recommends Ligand Lab, so the log notes when it's missing.

## 2.1.0 (December 23, 2026)

**Evanda**
- A new character: Evanda, in a red shirt, jeans and black shoes, carrying a purple book. Operators place him with `/midwaymisc evanda`, and plain Minecraft draws him with his own skin from the server's resource pack.
- Right-click him for a line chosen at random from Proverbs (King James Version), Tennyson or Poe, or a Shakespearean insult. The first time each day he also hands you some food.
- He can't be hurt. Hit him and he says "I'm not mad, just disappointed.", launches you into the air (you land without fall damage), and a ring of chickens pecks you for a few seconds before they vanish.
- The guide has a new Evanda chapter.

**Fixed**
- The asset generators in `tools/` write to the right folders again.

## 2.0.3 (December 23, 2026)

**Dirt bike**
- A and D steer the bike: holding one turns the bike and your view about 80 degrees a second (`/midwaymisc set bikeTurnDegrees` changes the rate, in degrees a tick). Plain Minecraft still slides a ridden horse a little to that side, so the bike model now points the way it is really going, and the slide looks like carving the turn.

## 2.0.2 (December 23, 2026)

**Roadster**
- Press Space while driving to flash the headlights.
- Driving past a parked roadster now flashes both cars' headlights too, not only two moving cars.

**Dirt bike**
- A fully charged hop (hold Space for half a second) clears more than two blocks. Settings files from older versions are raised to the new height, and their second seats are turned off, since a plain game draws both riders in one spot.
- The bike slides along a wall when it hits it at an angle, instead of stopping.
- Jump ramps throw a ridden bike up into the air.

**Guide and recipes**
- The guide draws the crafting grid for the dirt bike, lab bench, crystallizer, alloy crucible and forge.
- Every recipe in the three mods joins the recipe book as soon as you hold one of its ingredients, so searching finds it.

## 2.0.1 (December 23, 2026)

**Fixed**
- Dirt bikes and roadsters could show sunk into the ground, because a player's game sometimes didn't learn that the model rides the bike or cart. The server now tells it again a moment after each player first sees one.
- The server's mod updater (`update-mods.sh` and `update-mods.ps1`) removed mods that were already the current version, such as Fabric API, whenever another mod had an update. It now removes only older copies.

## 2.0.0 (December 23, 2026)

Players no longer install anything. They use the normal Minecraft launcher; only the server runs Fabric, with Polymer, and it sends everyone a resource pack when they join.

**Changed**
- The roadster, the dirt bike, the race blocks, crystals, crystallizers, the forge, the crucible and the oil cauldron are drawn from the server's resource pack, so a plain game sees them.
- The dirt bike steers like a horse: it turns where you look, and Space charges a hop. Top speed, hops and one-block steps are the same as before.
- The guide is a written book, with its pictures.
- Settings are changed by operators with `/midwaymisc` (there is no settings screen in the game any more).
- Crystals can be walked through.
- The roadster's second seat and the bike's passenger seat are off by default, because a plain game draws both riders in the same spot. Operators can turn them on with `/midwaymisc set twoSeats true` and `/midwaymisc set bikePassenger true`.

**New**
- `/midwaymisc kit` gives an operator a test kit: rails, minecarts, a dirt bike, the race blocks and samples from Ligand Lab and Heat Treat.
- `/midwaymisc track` builds a small powered test loop with a roadster, a dirt bike and two jump ramps where you stand.
- Each release lists the server's jars in `server-mods.txt`, and the server start scripts fetch the latest release by themselves.

**Removed**
- The Prism and Modrinth App packs, the Mod Menu settings screen and the recipe viewer add-on.
- Spinning wheels, the hurt wobble and the rising engine note.

## 1.0.0 (December 23, 2026)

First release, for Minecraft Java 26.4.1 with Fabric.

**Midway Misc Mods**
- Minecarts look like a black two-seat roadster, run about three times faster on straight track, and hop a single missing rail.
- Two roadsters passing each other raise and flash their pop-up headlights.
- A dyeable dirt bike: 16 blocks a second, hops, climbs one-block steps, no fuel.
- Race gates, a Race Controller, a Course Wand, leaderboards and jump ramps, plus two ready-made courses (`/race place bike_park`, `/race place rail_circuit`).
- The Midway Misc Guide book, given once on first join, and advancement trails for every mod.
- Settings in Mod Menu or with `/midwaymisc`.

**Ligand Lab**
- Nickel, cobalt and chromium ores, metal salts, five ligands, the Lab Bench and the Crystallizer.
- Crystals in each complex's color, a humidity sensor, an iron detector and a paramagnetic charm.

**Heat Treat**
- Tin and zinc ores, the Alloy Crucible, bronze, brass, cupronickel, three carbon steels, stainless steel and cobalt-chrome.
- Bronze, steel, stainless and cobalt-chrome tools, and steel armor.
- The Forge, quenching in water or oil, tempering colors and annealing, with hardness and toughness on every steel tool.
