# Midway Misc Mods: design and build plan

Dec 22, 2026 · @Evanda

## Summary

Build a Fabric mod for Minecraft Java 26.4.1, called **Midway Misc Mods** (mod id `midway_misc`), that turns every rideable minecart into a black early-90s two-seat roadster with pop-up headlights. Carts run at 3x vanilla top speed (24 blocks/second), roll across one missing rail, seat two players, and flash their headlights at each other when they pass. The same mod adds a dyeable trail-style dirt bike, timed races with checkpoints and leaderboards, and a ready-made bike park. Two more mods in the same repo, **Ligand Lab** (crystal growing) and **Heat Treat** (alloys and heat treating), go on the Workshop server along with the Create mod once Create has a compatible build.

**Where it runs (since 2.0.0):** only on Evanda’s own Fabric dedicated server. Players use the normal Minecraft launcher with nothing installed; the server sends them a resource pack when they join (section “2.0.0: server-only”). Version 1.0.0 needed the mods on every player’s computer too; the plan below describes that design, and the 2.0.0 section says what changed.

**The old Realm:** Java Realms cannot run mods. The Realm world moves to Evanda’s server (steps in “Running your own server”). **Create:** no Create build exists yet for Minecraft 26.x on any loader. Evanda chose to stay on 26.4.1 and add Create to the Workshop pack when a matching build ships (section “Create and the version choice”).

**Naming rule:** no car brand or model names or logos anywhere in code, assets, descriptions or listings. It is always “black roadster”.

| Piece | Choice |
| --- | --- |
| Edition and version | Java Edition 26.4.1 (released Dec 17, 2026) |
| Loader | Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, Loom 1.20, Gradle 9.9.4, Java 25 |
| Our mods | Midway Misc Mods (vehicles, races), Ligand Lab (crystals), Heat Treat (alloys) |
| Physics | Vanilla’s newer minecart physics, forced on, with a configurable top speed |
| Distribution | Server jars on GitHub Releases; players install nothing (2.0.0) |
| Hosting | Evanda’s own Fabric server with Polymer, which sends players a resource pack |

## 2.0.0: server-only

Dec 23, 2026, Evanda: “as simple for end-users as possible … avoid prism and fabric if possible.” Since 2.0.0 only the server runs Fabric; players use the normal launcher.

**How:** [Polymer](https://modrinth.com/mod/polymer) (0.19.1+26.4.1, LGPL, a server-side library) is a required dependency of all three mods. Each mod's assets go into the pack Polymer builds when the server starts, and Polymer's auto-host hands it out on the Minecraft port, marked required. A pre-launch hook writes `config/polymer/auto-host.json` with that turned on the first time. Every custom block, item and entity tells Polymer what a plain game should be sent in its place:

| Ours | Sent to a plain game |
| --- | --- |
| Items (salts, ingots, the wand, crystals) | Paper or a stick with our item model; tools and armor are iron ones with our model, so they keep working the same |
| Full blocks (ores, metal blocks, lab bench, race controller, forge) | Spare note-block states with our model |
| Shaped blocks (gates, ramps, crucibles, leaderboard) | Spare tripwire, stair, trapdoor or cactus states with our model |
| Crystals, crystallizers, oil in a cauldron | An empty spare state (or a vanilla cauldron) plus an item display showing the model, tinted per crystal color |
| Leaderboard text | A text display on the board's face |
| Roadster | A vanilla minecart with its body texture made clear, carrying an item display of the roadster model (closed, half-open, open and lit headlights for the greeting) |
| Dirt bike | An invisible, silent, saddled horse scaled to the bike's seat height, with its speed and jump set from the bike's settings, carrying an item display of the dyed bike model that leans in turns |
| Guide | A written book built from every installed mod's guide chapters, pictures included (drawn with a font) |

The minecarts' newer physics needs the client to know the `minecart_improvements` feature flag; the server adds it to the features it sends at login.

**What changed for players:** the bike steers like a horse (it goes where you look, Space charges a hop) and has no gradual speed-up. A plain game slides a ridden horse sideways on A and D; the server reads those keys and turns the rider's view (`bikeTurnDegrees` a tick, which turns the horse), and the bike model points along its real direction of travel, so the slide reads as carving a turn. Its server hitbox is a hair smaller than the scaled horse so the server never rejects a move the rider's game allowed; jump ramps send a ridden bike its upward push directly. In a roadster, Space (which a plain game still sends) flashes the headlights. The roadster's second seat and the bike's passenger seat are off by default, since a plain game draws both riders in the same spot (`/midwaymisc set twoSeats true` turns it on). Settings are an operator command, not a screen. The creative menu doesn't list mod items, and there's no recipe viewer. Crystals have no collision. Wheels don't spin, there's no hurt wobble, and the engine sound is a plain loop.

**Operators:** `/midwaymisc kit` gives a test kit from all installed mods; `/midwaymisc track` builds a 20 x 10 powered test loop with a roadster, a bike and two ramps.

**Releases:** `release.yml` runs on every push to `main` that touches `gradle.properties`. If no release exists for `mod_version`, it builds, runs the tests and publishes the release with the jars, `server-mods.txt` (every jar the server needs, with links) and `server-mods.sha256` (their hashes). `server/start.sh` and `start.bat` read that list from the latest release and update the `mods` folder before each start.

**Testing:** `plain-client-test` is a stock game with only Fabric API's test runner. `tools/plain_client_test.sh` starts a throwaway server with the mods, joins it from that game, accepts the pack and checks and screenshots each scene.

## Edition, version and loader

Target Java Edition 26.4.1 on Fabric only. Pin these in `gradle.properties` and re-check the newest patch numbers at [fabricmc.net/develop](https://fabricmc.net/develop) on build day.

| Item | Version | Why |
| --- | --- | --- |
| Minecraft | 26.4.1 | Newest stable ([release notes](https://www.minecraft.net/article/minecraft-java-edition-26-4-1)). Realms run the newest version, so a world downloaded from the old Realm opens in 26.4.1 and cannot go back to an older version. |
| Java | 25 | Required since 26.1 ([wiki](https://minecraft.wiki/w/Java_Edition_26.1-snapshot-1)). |
| Fabric Loader | 0.20.1 | Latest stable in the [26.4 Fabric post](https://fabricmc.net/feed.xml). |
| Fabric Loom | 1.19, plugin id `net.fabricmc.fabric-loom` | 26.x is unobfuscated, so the non-remapping plugin and Mojang’s own names are used ([26.1 post](https://fabricmc.net/2026/03/14/261.html)). |
| Gradle | 9.8.0 (wrapper) | Version the 26.4 post was written against. |
| Fabric API | 0.170.1+26.4.1 | Newest 26.4.1 build on [Modrinth](https://modrinth.com/mod/fabric-api/versions) on Dec 22. |
| Mod Menu | latest 26.4.x | Optional, client only ([Modrinth](https://modrinth.com/mod/modmenu)). |

**Why Fabric:** lightest toolchain, fastest updates after a Minecraft release, built-in game tests, and the friend modpack only needs one loader. **NeoForge is not worth a second target for v1.** Everyone installs the same modpack, so a second loader adds a build and a test matrix with no player benefit. Keep game-logic classes free of Fabric imports (see repo layout) so a NeoForge port stays possible later.

**Why not just the experimental minecart rule:** vanilla’s Minecart Improvements experiment (game rule `max_minecart_speed`, renamed from `minecartMaxSpeed` in 1.21.11) is still experimental in 26.4 ([wiki](https://minecraft.wiki/w/Minecart_Improvements)). Turning it on marks the world experimental for good and still gives no roadster, gap tolerance, two seats or headlights. The mod borrows its newer physics code without needing the experiment switched on (see Speed).

## Repo layout and Gradle setup

**As built (2.x):**

```
settings.gradle  build.gradle  gradle.properties (versions, mod_version)  gradle/mod.gradle (shared setup)
midway-misc-mods/   mod id midway_misc, org.remingtons.midwaymisc
  src/main/java/.../  MidwayMisc (entrypoint)  ModContent  bike/  block/  config/  greet/  help/  item/
                      logic/ (pure Java, unit-tested)  look/ (display entities)  mixin/  physics/  poly/ (Polymer stand-ins)  race/
  src/main/resources/ fabric.mod.json  midway_misc.mixins.json  assets/midway_misc/  data/midway_misc/
  src/test/  JUnit tests for logic/ and config/      src/gametest/  server game tests
ligand-lab/         mod id ligand_lab, org.remingtons.ligandlab: block/ chem/ item/ poly/ help/
heat-treat/         mod id heat_treat, org.remingtons.heattreat: block/ item/ logic/ poly/ help/
plain-client-test/  a stock game (no mods) that joins a test server; see docs/TESTING.md
server/             start.sh, start.bat, update-mods.sh/.ps1, backup.sh, systemd units, server.properties.template
tools/              gen_*.py asset generators, modrinth_publish.py, plain_client_test.sh
docs/               INSTALL.md, SERVER.md, TESTING.md, VANILLA_NOTES.md, screenshots/, install-page/
```

There is no `src/client` source set any more: everything runs on the server and every asset ships in `src/main/resources`, which Polymer packs into the resource pack.

**Original plan (1.0, kept for history):**

One Gradle repo with three mod subprojects, repo name `midway-misc-mods`, Java packages under `org.remingtons`. Start from the official template generated at fabricmc.net/develop/template for 26.4.1 with split client sources turned on, then turn it into subprojects. Each subproject has the same inner layout; Midway Misc Mods is shown in full.

```
midway-misc-mods/
  settings.gradle (includes the three mods)  build.gradle (shared config)  gradle.properties  gradlew  gradle/wrapper/
  midway-misc-mods/                          mod id midway_misc, package org.remingtons.midwaymisc
    src/main/java/.../
      RoadsterCarts.java                   common entrypoint (ModInitializer)
      config/RoadsterConfig.java
      logic/                               pure Java, no net.minecraft or Fabric imports
        SpeedMath  GapBridge  RailShapeLite  RailView  Facing  PassDetector
        HeadlightAnimation  BikeMath  RaceLogic
      physics/  McRailView  CartState      adapters to Minecraft classes
      greet/    HeadlightFlashPayload  GreetingTicker
      bike/     DirtBikeEntity  DirtBikeItem  BikeColor
      race/     RaceControllerBlock  GateBlock  JumpRampBlock  CourseWandItem  RaceSavedData  RaceCommands
      mixin/    AbstractMinecartMixin  NewMinecartBehaviorMixin
    src/main/resources/  fabric.mod.json  midway_misc.mixins.json  data/midway_misc/recipe/ ...
    src/client/java/.../client/
      RoadsterCartsClient.java
      render/   RoadsterModel  RoadsterRenderer  RoadsterRenderState  DirtBikeModel  DirtBikeRenderer
      greet/HeadlightClientState  race/RaceHud  race/LeaderboardRenderer
      config/RoadsterConfigScreen  ModMenuIntegration
    src/client/resources/assets/midway_misc/  textures/entity/ (roadster, roadster_lights, dirt_bike, dirt_bike_paint)  lang/en_us.json
    src/test/java/                         JUnit 5 tests for logic/
    src/gametest/java/  src/gametest/resources/fabric.mod.json
    src/datagen/java/                      BikeParkBuilder, RailCircuitBuilder, recipes, loot tables
  ligand-lab/                              mod id ligand_lab, package org.remingtons.ligandlab
    logic/ CrystalField  CrystalGrowth  ComplexColor   blocks: LabBench  Crystallizer  CrystalCluster   items: salts, ligands, charm
    data/ligand_lab/  complex/*.json  metal/*.json  ligand/*.json  worldgen ores
  heat-treat/                              mod id heat_treat, package org.remingtons.heattreat
    logic/ HeatTreatModel  AlloyRatio      blocks: AlloyCrucible  Forge   items: ingots, steel tools, quench oil
    data/heat_treat/  alloy/*.json  treatment/*.json  worldgen ores
  art/  roadster.bbmodel  dirt_bike.bbmodel
  tools/gen_textures.py                     draws starter textures
  packs/roadster/  packs/workshop/         packwiz sources for the two .mrpack files
  server/  start.sh  start.bat  backup.sh  roadster-server.service  server.properties.template
  docs/  VANILLA_NOTES.md  INSTALL.md  SERVER.md  TESTING.md
  .github/workflows/  build.yml  release.yml
```

`gradle.properties`:

```
org.gradle.jvmargs=-Xmx3G
minecraft_version=26.4.1
loader_version=0.20.1
loom_version=1.20-SNAPSHOT
fabric_api_version=0.170.1+26.4.1
modmenu_version=<latest 26.4.x from Modrinth>
mod_version=1.0.0
maven_group=org.remingtons
archives_base_name=midway-misc-mods
```

`build.gradle` essentials:

```groovy
plugins {
    id 'net.fabricmc.fabric-loom' version "${loom_version}"
    id 'com.modrinth.minotaur' version '2.+'
}
version = "${mod_version}+mc${minecraft_version}"
java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }
loom {
    splitEnvironmentSourceSets()
    mods { midway_misc { sourceSet sourceSets.main; sourceSet sourceSets.client } }
}
repositories { maven { url 'https://api.modrinth.com/maven' } }
dependencies {
    minecraft "com.mojang:minecraft:${minecraft_version}"
    implementation "net.fabricmc:fabric-loader:${loader_version}"
    implementation "net.fabricmc.fabric-api:fabric-api:${fabric_api_version}"
    clientCompileOnly "maven.modrinth:modmenu:${modmenu_version}"
    testImplementation 'org.junit.jupiter:junit-jupiter:5.+'
    testImplementation "net.fabricmc:fabric-loader-junit:${loader_version}"
}
fabricApi { configureTests { createSourceSet = true; modId = 'midway_misc_test'; eula = true } }
test { useJUnitPlatform() }
```

The template’s generated file wins where it differs: copy its exact `minecraft` line and any `mappings` handling, since unobfuscated versions may need no mappings line. `eula = true` accepts the Minecraft EULA for test runs, which is Evanda’s call; the first milestone asks him once.

Each subproject has its own `fabric.mod.json` with environment `*`, entrypoints `main` and `client`, its mixin configs, and `depends` on `fabricloader >=0.20.1`, `minecraft ~26.4.1`, `java >=25`, `fabric-api *`; `suggests` `modmenu`. Midway Misc Mods description: “Minecarts become black two-seat roadsters with pop-up headlights, plus a dirt bike and timed races.” Ligand Lab: “Grow colored crystals from metals and ligands.” Heat Treat: “Alloys, quenching, tempering and annealing for better tools.” The shared `build.gradle` applies the plugin block above to every subproject.

## Roadster model, renderer and seats

The mod reskins the existing vanilla rideable minecart (`EntityType.MINECART`) instead of adding a new entity. Existing carts in every world become roadsters, nothing new goes into save files, and removing the mod leaves worlds untouched. Chest, furnace, hopper, TNT and command block carts stay vanilla.

**Look:** early-90s two-seat roadster, gloss black paint, tan interior, small round-edged body, pop-up headlights, chrome-look hubcaps, amber front corner lights, red rear lights, low windshield frame, no badges or lettering.

**Size limits:** the minecart hitbox stays vanilla (0.98 wide, 0.7 tall). The model fits 16 px wide, at most 22 px long and 12 px tall to the windshield top (1 px = 1/16 block). Carts that touch nose to tail may overlap a little, which is fine.

**Model parts** (names used in code and Blockbench):

| Part | Notes |
| --- | --- |
| `body` | lower tub, wheel arches, bumpers |
| `hood`, `trunk` | slight slope; the hood has two cutouts for the lamps |
| `headlight_left`, `headlight_right` | pop-up pods; pivot at the rear edge of each pod; rotate on X from 0 (closed, flush with hood) to -80 degrees (open) |
| `windshield` | thin frame only, no glass, so no translucent render pass |
| `seat_left`, `seat_right`, `headrest_left`, `headrest_right` | sunk into the body so riders sit low |
| `steering_wheel` | on the left seat side |
| `wheel_fl`, `wheel_fr`, `wheel_rl`, `wheel_rr` | spin with distance travelled |

**Blockbench workflow:**

1. Claude Code writes `RoadsterModel.createBodyLayer()` directly from the part table, with a 128x64 texture layout, and `tools/gen_textures.py` paints a starter `roadster.png` (flat black body, tan seats, grey wheels, lamp faces) and `roadster_lights.png` (only the lamp faces and tail lights, rest transparent).
2. Evanda (optional) opens the model in Blockbench with the “Modded Entity” format, refines shapes and paint, saves `art/roadster.bbmodel`, and exports Java with Mojang names. Paste the exported mesh code into `createBodyLayer()` and keep part names unchanged so the animation code still finds them.

**Renderer** (client source set only):

- `RoadsterRenderer` extends vanilla’s minecart renderer class for 26.4.1 (confirm the exact class and render-state type in milestone 1). Register it for `EntityType.MINECART` through the 26.4 client registry `BuiltInClientRegistries.ENTITY_RENDERER` (Fabric’s `EntityRendererRegistry` was removed in 26.4). Register the model layer `midway_misc:roadster#main`.
- `RoadsterRenderState` adds: `facingFlip` (boolean), `wheelSpin` (degrees), `headlightOpen` (0..1), `headlightsLit` (boolean).
- Facing: the car’s nose points the way it is moving. `Facing.resolve(yaw, velocity, lastFront)` picks the front from velocity, keeps the last front when speed is under 0.01 blocks/tick, and starts from the rider’s look direction. The renderer rotates the model 180 degrees when the front is opposite the vanilla yaw.
- Lamp faces and tail lights render a second time with the emissive “eyes” style render type and `roadster_lights.png`, so they glow at night. This is a visual glow only; real block lighting would need a dynamic-lights mod.
- Do not render the vanilla block-in-cart display.

**Vanilla fallback:** client config `roadsterModel` (default true). When false, the mod hands rendering back to vanilla’s renderer. The physics, gap and seat features are unaffected.

**Two seats:**

- Mixin `AbstractMinecart.canAddPassenger` to allow 2 passengers when config `twoSeats` is true. Only players may take the second seat; mobs are picked up only by an empty cart, as in vanilla.
- Mixin the passenger attachment point (in 26.4.1 the vanilla method that places riders, likely `Entity.getPassengerAttachmentPoint`; confirm in milestone 1). Passenger 0 is the driver, offset 0.22 blocks to the left of the car’s front; passenger 1 sits 0.22 to the right; both 2 px lower than vanilla. The same `Facing` result is used on server and client so seats match the model.
- The first player in drives; if the driver leaves, passenger 1 slides to the driver seat.

## Speed

Top speed is 24 blocks/second by default (3x vanilla’s 8), set by config `speedMultiplier` (default 3.0, allowed 1.0 to 5.0).

**Why the newer physics:** since 1.21.2, `AbstractMinecart` delegates movement to a behavior object: `OldMinecartBehavior` (default) or `NewMinecartBehavior` (used when the Minecart Improvements experiment is on). The old behavior handles one rail block per tick, so above roughly 20 blocks/second carts skip curves and derail. The new behavior walks the track in sub-steps each tick, turns smoothly at speed, and reads its top speed from one method. That is why High-Speed Rail, an existing Fabric mod, uses the new physics for high speeds ([Modrinth](https://modrinth.com/mod/highspeed-rail)).

**Plan A (default):**

1. Mixin the static `AbstractMinecart.useExperimentalMovement(Level)` to return true when config `forceNewPhysics` is on (default true). It must run on both server and client, because the client uses the same check to pick its smoothing and the server uses it to pick which movement packets to send.
2. Mixin `NewMinecartBehavior.getMaxSpeed(ServerLevel)` to return `SpeedMath.maxSpeedPerTick(cfg, inWater)` instead of reading the game rule. The mod never reads `max_minecart_speed`, so the experiment does not have to be on.
3. Powered rails: the new behavior’s powered-rail push is a constant per tick. Scale it by config `poweredRailBoost` (default 2.0) so a cart reaches 24 blocks/second in roughly the same run length vanilla needs for 8. Milestone 1 records the exact constant and method.
4. Curves: when the cart is on a curved rail shape (`NORTH_EAST`, `NORTH_WEST`, `SOUTH_EAST`, `SOUTH_WEST`), cap speed at config `curveSpeedMultiplier` x 8 (default 2.0, so 16 blocks/second). It reads like a car braking for a corner and keeps tight S-bends safe. Set it equal to `speedMultiplier` to turn the cap off.

`SpeedMath` (pure, unit tested):

```java
static final double VANILLA_MAX_BPS = 8.0;
static double maxSpeedPerTick(double mult, boolean inWater) {
    double bps = VANILLA_MAX_BPS * clamp(mult, 1.0, 5.0);
    return (inWater ? bps * 0.5 : bps) / 20.0;
}
static double curveCapPerTick(double curveMult, double mult) {
    return VANILLA_MAX_BPS * Math.min(curveMult, mult) / 20.0;
}
```

**Plan B (only if milestone 3 shows Plan A breaks something without the experiment):** keep the old behavior, raise its speed clamp, and split each tick’s move into sub-steps of at most 0.4 blocks by calling its track-movement routine repeatedly. Record the decision in `docs/VANILLA_NOTES.md`.

**Side effects to accept with Plan A:** the newer physics also changes how carts push each other, land jumps and rest on slopes, which is vanilla’s own planned behavior. Config `forceNewPhysics=false` turns it all off, and speed then falls back to vanilla’s 8 blocks/second so carts never derail from the mod.

**Worlds that already use the experiment:** the mod’s speed setting still wins over the game rule.

## Single-gap tolerance

A cart that runs off the end of a rail keeps going in a straight line across exactly one block of missing rail and snaps onto the next rail, if that rail lines up. Anything else behaves like vanilla. All of this runs on the server.

**Per-cart state** (fields added by mixin through a `CartState` duck interface; not saved to disk):

- `lastRailPos`, `lastRailShape`, `lastHeading` (one of N, S, E, W), `lastSpeed`
- `bridging` (boolean), `bridgeTarget` (block position), `bridgeTicks`
- `railBlocksSinceBridge` (counter)

**Recording:** at the end of every server tick where the cart is on a rail, store its rail position and shape. Heading = the cardinal direction of horizontal velocity along that rail. For a curve, heading is the curve’s exit direction for that velocity. Increment `railBlocksSinceBridge` when the rail position changes.

**Detecting a gap:** at the start of a tick (inject at the head of `NewMinecartBehavior.tick`, or of `AbstractMinecart.tick` under Plan B), if the cart was on a rail last tick and is not on one now, call `GapBridge.plan(view, lastRailPos, lastRailShape, lastHeading, speed, railBlocksSinceBridge)`.

**`GapBridge.plan` rules,** in order. Any failed rule returns `NONE` and vanilla carries on:

1. Config `gapBridging` is on, and `maxGapBlocks` is 1. The hard cap is 1; values above 1 are clamped.
2. Speed is at least config `minBridgeSpeed` (default 2 blocks/second). Slow carts drop into the gap like vanilla.
3. `railBlocksSinceBridge` is at least 1, so the cart needs at least one real rail between two bridges. No chaining across a dotted line.
4. Exit height `h`: the last rail’s Y, plus 1 if the last rail was ascending toward the heading.
5. The gap block `g = lastRailPos + heading` at height `h` is not a rail and has no collision box. A solid block there stops the bridge, so a wall still stops the cart.
6. The next rail `n` is searched at `lastRailPos + 2 x heading` at heights `h`, then `h - 1`, then `h + 1`, first match wins. `h + 1` is only allowed when the last rail was ascending toward the heading. `h - 1` is allowed from flat or descending track.
7. The rail at `n` must accept a cart arriving along the heading: a straight rail on that axis, a slope on that axis, or a curve whose open end faces back toward the cart. A curve facing the wrong way returns `NONE`.

**Crossing:** when the plan succeeds, set `bridging = true` and `bridgeTarget = n`. Each tick while bridging:

- Zero vertical velocity and turn off gravity for the cart; apply no friction.
- Move only along the heading axis at the stored speed, and hold the cart centred on the track line.
- Lift or lower Y linearly from `h` to the rail height at `n` over the crossing.
- Use the normal entity move so collisions still apply. If the move is blocked, end the bridge and let vanilla handle the cart.
- When the cart’s block position reaches `n`, place it on the rail, restore velocity along the new rail direction, clear `bridging` and reset `railBlocksSinceBridge` to 0.
- Safety stop: if `bridgeTicks` exceeds `ceil(2.0 / speedPerTick) + 2`, end the bridge and let the cart fall. It can never fly more than 2 blocks.

**Edge cases:**

| Situation | Result |
| --- | --- |
| One missing rail on flat track | Crosses and keeps its speed |
| Two or more missing rails | No bridge; vanilla derail |
| Gap right after a curve | Heading is the curve’s exit; crosses if the next rail lines up |
| Gap right before a curve | Crosses if the curve opens toward the cart, otherwise no bridge |
| Gap at the top of a slope | Crosses to a rail at the same level or one higher on the same slope |
| Gap on the way down | Crosses to a rail one lower |
| End of the track | No next rail, so no bridge; the cart rolls off like vanilla |
| Block in the gap | No bridge; the cart stops against it |
| Player gets out mid-gap | Bridge finishes; vanilla handles the empty cart |

`RailView` is a small interface (`railAt(x,y,z)` returns a `RailShapeLite` or null, `isPassable(x,y,z)`), so all of these cases are unit tested without starting Minecraft.

## Headlight greeting

When two roadsters pass each other, both raise their pop-up headlights, flash them twice and lower them. The server decides when a pass happens and tells nearby players, so everyone sees the same thing.

**Trigger** (`PassDetector`, pure and unit tested; run once per server tick per world by `GreetingTicker`):

- Both carts are rideable minecarts and both move at 4 blocks/second or more.
- Horizontal distance between centres is at most config `greetRadius` (default 3.0 blocks) and vertical distance at most 2.
- Headings are opposite (dot product of unit velocities at most -0.5) or crossing (absolute dot below 0.5). Overtaking in the same direction does not count.
- The pair has just passed its closest point: relative velocity times relative position was negative last tick and is zero or positive now.
- Cooldowns: 10 seconds per pair (config `greetCooldownSeconds`) and 3 seconds per cart.
- Riders are not required (config `greetRequiresRider`, default false).

Search cost: for each moving cart, query carts in a box of `greetRadius` + 1; handle each pair once (lower entity id first). Pair memory lives in a map keyed by both ids that drops entries after the cooldown.

**Sync:**

- Payload `midway_misc:headlight_flash` (a Fabric custom play payload) carries `int entityId` and `long startGameTime`. One payload per cart; both carts in a pass get one.
- Send to every player tracking that cart (`PlayerLookup.tracking(entity)`), only when `ServerPlayNetworking.canSend` is true, so a player without the mod is never sent it.
- The client keeps `HeadlightClientState`: a map from entity id to start game time. Entries are removed when the animation ends or the entity unloads.

**Animation** (`HeadlightAnimation.at(ticksSinceStart)`, pure; returns lamp angle 0..1 and lit on or off; the renderer adds partial ticks for smoothness):

| Ticks | State | Lamps |
| --- | --- | --- |
| 0 to 6 | Raising | Angle eases from 0 to 1, unlit |
| 6 to 10 | Flash 1 | Open, lit |
| 10 to 13 | Gap | Open, unlit |
| 13 to 17 | Flash 2 | Open, lit |
| 17 to 21 | Hold | Open, unlit |
| 21 to 27 | Lowering | Angle eases from 1 to 0, unlit |
| 27 and on | Closed | Removed from the map |

A new payload during an animation restarts it from 0. Config `headlightGreeting` (default true) turns detection off on the server; the client respects whatever it is sent.

## Dirt bike

A second vehicle in the same mod: a craftable dirt bike for fast travel over land. One rider steers, and a second player can ride behind. No brand names or logos.

**Entity:** new entity type `midway_misc:dirt_bike`, class `DirtBikeEntity`. Base it on `LivingEntity` with no AI (not `Mob`), because vanilla’s living-entity riding code already handles a controlling rider, step-up height, jumping, gravity and fall damage. Milestone 2 confirms the 26.4.1 hooks (`getControllingPassenger`, the ridden-input and ridden-speed methods, the step-height attribute). If they don’t fit, base it on `VehicleEntity` and drive it the way boats are driven. Hitbox 0.9 wide and 1.1 tall; 20 health.

**Getting one:** a shaped crafting recipe in `data/midway_misc/recipe/dirt_bike.json`, so a server owner can change it:

```
. . I      I = iron ingot
I F I      F = furnace (the engine)
W . W      W = black wool (the tires)
```

The `midway_misc:dirt_bike` item stacks to 1, places the bike on the clicked block facing away from the player (like a boat), and is in the Tools and Utilities creative tab.

**Controls** (the same keys as riding a horse, so players already know them):

| Input | Effect |
| --- | --- |
| W | Throttle up to top speed |
| S | Brake; once stopped, reverse at up to 3 blocks/second |
| Mouse, A and D | Steer toward where the rider looks, plus A and D for keyboard steering, with a turn-rate limit |
| Space | Hop up to 1.5 blocks when on the ground, 0.5 second cooldown; clears a fence |
| Sneak | Get off |

The second rider has no controls.

**Movement** (`BikeMath`, pure and unit tested):

- Top speed `bikeTopSpeed` 16 blocks/second by default (a sprinting player is about 5.6, the fastest horses about 14), allowed 6 to 24. Slower than the roadster’s 24 on rails.
- 0 to top speed in about 2 seconds on flat ground. With no throttle it loses about a quarter of its speed per second; braking stops it from top speed in about 1 second.
- Turn rate 12 degrees per tick at walking speed, tapering to 5 degrees per tick at top speed.
- Step-up 1.0 block, so it climbs full blocks, stairs and slabs without hopping. Two blocks needs a hop.
- Vanilla block speed effects apply (soul sand and honey slow it, ice is slippery). In water deeper than one block its speed drops to 2 blocks/second and it sinks; it does not float.
- Falls work like horses: up to 5 blocks hurts no one; longer falls pass reduced damage to the riders and the bike.
- Leaving a slope or ramp at speed keeps its momentum, so jumps work. While airborne the bike can’t steer.
- No fuel: bikes run without refueling (Evanda’s choice).

**Damage and pickup:**

- Player and mob hits, fire, lava and explosions take health. At 0 it breaks and drops the dirt bike item. A hit in Creative mode removes it.
- Sneak and use with an empty hand on an empty bike picks it up as an item.
- Mobs never target it, can’t ride it, and it can’t be leashed or saddled.

**Who moves it:** like a horse, the rider’s own game moves the bike from their input each tick and sends the position to the server, which checks it with vanilla’s vehicle movement checks. Other players see smooth interpolated motion. The server owns health, damage, pickup and seats. The new entity type and item are registered on both sides, so the both-sides install rule already covers the bike.

**Look:** a classic 250cc air-cooled trail bike: tall, flat seat; long-travel front forks with rubber fork boots; high front fender; small side number panels; upswept exhaust on the right side; round headlight in a small plate; single-cylinder engine with cooling fins and a skid plate; knobby tires, front wheel a little larger than the rear. No brand or model names, logos or lettering anywhere, the same rule as the roadster.

**Model** (client): parts `frame`, `engine`, `tank`, `side_panels`, `seat` (long, two-up), `fork` (turns with steering, includes the boots), `handlebars`, `headlight`, `wheel_front` and `wheel_rear` (spin with speed), `fender_front`, `fender_rear`, `exhaust`, `skid_plate`. Two textures from `gen_textures.py` (64x64), refinable in Blockbench as `art/dirt_bike.bbmodel`: `dirt_bike.png` for parts that never change color (black frame and seat, silver engine and exhaust, black tires), and `dirt_bike_paint.png`, a grey-shaded paint layer for the tank, side panels and fenders that is tinted with the bike’s color. `DirtBikeRenderer` leans the bike into turns (up to 15 degrees, from turn rate) and tips the nose up while airborne. The headlight glows with the same emissive pass as the roadster’s lamps. The driver sits mid-seat with hands on the bars; the passenger sits 0.45 blocks behind.

**Player-chosen color:**

- Crafting: dirt bike item plus one or more dyes in the crafting grid gives a colored bike, mixing colors the way leather armor does, so any shade is possible. The color is stored on the item in vanilla’s `minecraft:dyed_color` component, so the item icon shows it too.
- On a placed bike: use any dye on an empty bike to repaint it; the dye is used up.
- Default color: red with the black seat and silver engine.
- Sync: the entity keeps the color in one synced data value (an RGB integer), so every player sees it. Placing copies the color from the item; picking up or breaking the bike puts it back on the dropped item.

**Sound:** vanilla sound events only, no new audio files: a looped engine tone with pitch rising with speed (pick the vanilla sound in milestone 13), plus hop and hit sounds.

**Removing the mod:** the roadster is only a new look, but the bike is a new entity and item. If the mod is removed, bikes and bike items vanish from worlds. Minecarts are unaffected.

## Races, checkpoints and the bike park

Timed races for roadster and bike riders, with checkpoints, a timer and a leaderboard. Part of the Midway Misc Mods mod.

**Blocks and item:**

| Block or item | What it does |
| --- | --- |
| Race Controller | Holds one course: name, ordered checkpoints, laps (1 to 10), allowed vehicles (roadster, bike or both). Right-click opens a small screen to set these. |
| Start/Finish Gate | A 3-wide gate frame; the course starts and ends here |
| Checkpoint Gate | Same frame in another color; numbered by the order you link it |
| Course Wand | Click the controller, then each gate in order, to link the course |
| Leaderboard Board | A wall board that shows the top 10 times for one course |
| Jump Ramp | A slope block that adds an upward kick to a bike or cart crossing it at speed: extra vertical speed 0.6 plus 0.02 times speed in blocks/second |

**Racing rules** (server side; `RaceLogic` pure and unit tested):

- Solo time trial: riding through the start gate in an allowed vehicle starts a timer shown on the action bar.
- Group race: a rider uses the controller to start a countdown (3, 2, 1, Go) for everyone waiting inside the start gate; positions show live on the action bar.
- A gate counts when the vehicle’s box overlaps the gate opening during a server tick, checked between ticks so fast vehicles can’t skip through.
- Gates must be passed in order. Skipping one shows “Missed checkpoint 3” and the run won’t count.
- The run ends at the finish after the last lap. Getting off, switching vehicles or 10 minutes without progress cancels it.
- Times are kept per course and per vehicle type, best per player, in world save data. The board and `/race top <course>` show the top 10 with player name, vehicle and time to hundredths of a second.
- Operator commands: `/race list`, `/race reset <course>`, `/race remove <player> <course>`.

**Bike park:** a ready-made dirt bike trail with berms, rollers, a jump line of three Jump Ramps, and a start gate and checkpoints already linked. It ships as a structure template, `midway_misc:bike_park` (about 48 by 32 blocks), built by a data-generation class (`BikeParkBuilder`) so it lives in code, not hand-edited files. An operator places it with `/place template midway_misc:bike_park`. A second template, `midway_misc:rail_circuit`, is a looped track with two single-rail gaps and a start gate for roadster time trials.

## Workshop server: what is our code and what is an existing mod

The Workshop server gets everything above plus crystal growing, alloys and heat treating, and the Create mod. There is no player market. To keep things separable, the new content is two more mods in the same repo, each its own jar, and each server gets its own one-click pack. They stay separate sub-mods under the Midway Misc Mods name (shown in mod lists as “Midway Misc: Ligand Lab” and “Midway Misc: Heat Treat”) so the Midway Misc Pack can leave them out.

| Piece | Source | Midway Misc Pack | Workshop pack |
| --- | --- | --- | --- |
| Roadster, dirt bike, races, bike park | Our mod `midway_misc` | Yes | Yes |
| Crystal growing | Our mod `ligand_lab` (“Ligand Lab”) | No | Yes |
| Alloys and heat treating | Our mod `heat_treat` (“Heat Treat”) | No | Yes |
| Engineering machines | Existing mod: Create | No | When a compatible build exists (next section) |
| Fabric API, Mod Menu | Existing mods | Yes | Yes |

Ligand Lab and Heat Treat share ores through Fabric’s common tags (for example `c:ingots/nickel`, `c:ingots/zinc`), so they work together, and with Create’s zinc and brass later, without depending on each other.

## Create and the version choice

**Create has no build for Minecraft 26.x on any loader today.** The Create team’s [development status page](https://wiki.createmod.net/users/development-status) says Create is developed on NeoForge, a separate team does the Fabric port, both are “in progress” on a port to 26.1, and they give no dates. The newest builds are Create for NeoForge 1.21.1 (actively fixed) and [Create Fabric](https://modrinth.com/mod/create-fabric) for 1.20.1 (updated about 12 months ago). Even when the 26.1 port lands, a 26.1 build won’t load on 26.4.1, so the Workshop pack may have to sit on whatever version Create supports.

**Decision (Evanda, Dec 22): stay on 26.4.1 for both servers.** The Workshop server starts on 26.4.1 with vehicles, races, crystals and alloys, and Create joins the Workshop pack once a Create Fabric build for 26.4.x exists. The Midway Misc server is on 26.4.1 either way, because the Realm world can’t move to an older version.

Set aside: running the Workshop server on NeoForge 1.21.1 with Create right away (our mods would need a second build for that version, roughly doubling the work, and 1.21.1 predates the newer minecart physics), and Fabric 1.20.1 with Create Fabric (the same cost on an older version).

Milestones 16 and 23 check for a matching Create build. If Create ships only for a different 26.x version, ask Evanda before moving the Workshop pack; moving is easiest before the Workshop world has much in it.

**When Create is in the pack:** add small optional integrations through data files only: Create’s heated basin can mix Heat Treat alloys, a blaze burner counts as forge heat, and Create’s zinc works in brass through the shared tag.

## Crystal growing (Ligand Lab)

Players grow crystals of metal complexes. The metal and the ligand set the color and what the crystal does, loosely following real coordination chemistry, so anyone who knows chemistry will recognize it and can tune it. All chemistry values live in data files under `data/ligand_lab/`, not in code.

**Metals** (as salts, made from ingots or dusts at a Lab Bench): copper(II), nickel(II), cobalt(II) and cobalt(III), iron(II) and iron(III), chromium(III). Nickel, cobalt and chromium come from three new deepslate-level ores added to normal worldgen.

**Ligands**, ordered by field strength (the spectrochemical series), each with a game recipe that nods to real chemistry:

| Ligand | Field strength (f) | Game source |
| --- | --- | --- |
| Chloride | 0.80 (weak) | Salt from boiling water in a cauldron over fire |
| Oxalate | 0.99 | Sugar oxidized with redstone standing in for nitric acid |
| Water | 1.00 | Water bottle |
| Ammonia | 1.25 | Bone meal heated in a flask (old “spirit of hartshorn”) |
| Ethylenediamine (en) | 1.28 | Ammonia plus dried kelp (game shorthand) |
| Phenanthroline (phen) | about 1.4 (strong) | Ammonia plus glow ink sac and coal; rare |

**Crystal field rule** (`CrystalField`, pure and unit tested): splitting energy = f (ligand) x g (metal ion), the Jorgensen rule, with g values per ion in the data file. Chloride complexes of cobalt, copper, nickel and iron(III) are tetrahedral (splitting x 4/9, always high spin); the rest are octahedral. Low spin if splitting is above the ion’s pairing energy, otherwise high spin. Unpaired electrons follow from the d-electron count and spin state.

**Color:** a table of (metal, ligand) colors in `data/ligand_lab/complex/*.json`, seeded from well-known complexes: pale blue aqua copper, deep blue-violet ammine copper, yellow-green chloro copper; green aqua nickel and violet ammine nickel; pink aqua cobalt and blue tetrachloro cobalt; orange-yellow en cobalt(III); deep red iron(II) with phen; lime green iron(III) oxalate; violet aqua chromium(III). For pairs not in the table, color = complement of the absorbed wavelength, 10,000,000 / splitting (cm-1) nm. Some pairs fail like the real thing: iron(III) with ammonia makes rust-colored sludge instead of a crystal. The values are textbook approximations for anyone who knows chemistry to check and edit.

**Growing:** a Crystallizer block (a glass vessel). Add solvent (water), a metal salt and a ligand, then set the heat source below it. Crystals grow over in-game days through seed, small, medium, large and flawless stages. Slow cooling (heat removed gradually) and a clean vessel give larger, flawless crystals; fast cooling gives many small ones; mixing two metal salts gives a cloudy, impure crystal. Harvest with a pickaxe; Silk Touch keeps the stage.

**What crystals do:**

- Every crystal is a light-emitting cluster block in its complex’s color, for building.
- Paramagnetic charm: a high-spin crystal set in a copper frame makes a trinket that pulls dropped items toward the holder within 1 + (unpaired electrons) blocks. High-spin iron(III) (5 unpaired) is the strongest; low-spin cobalt(III) (0 unpaired) does nothing, which is the point.
- Humidity sensor: the tetrachloro cobalt crystal turns from blue to pink in rain or next to water and gives a redstone signal, like real cobalt chloride paper.
- Iron detector: the iron(II) phen crystal glows red and gives a redstone signal when iron ore is within 8 blocks.
- Flux: strong-field, low-spin crystals improve alloy quality in Heat Treat’s crucible (an optional link through tags).

## Alloys and heat treating (Heat Treat)

Players make alloys, then change a steel tool’s hardness and toughness by quenching, tempering and annealing. Properties and tooltips use real terms anyone who knows materials science will recognize. Recipes and curves live in data files under `data/heat_treat/`.

**Alloy Crucible** (a block heated by fire, lava or a campfire below; Create heat later): put in metals in the right ratio, wait, and pour ingots.

| Alloy | Inputs | Used for |
| --- | --- | --- |
| Bronze | 3 copper : 1 tin | Bronze tools (between stone and iron) |
| Brass | 2 copper : 1 zinc | Decorative blocks; Create parts later |
| Cupronickel | 3 copper : 1 nickel | Corrosion-proof blocks |
| Steel (low, medium or high carbon) | Iron plus 1, 2 or 3 coal per 8 iron | Steel tools and armor |
| Stainless steel | Steel plus chromium plus nickel | Tools that never rust-tint, armor |
| Cobalt-chrome | Cobalt plus chromium | High-heat tools |

Tin and zinc are two more new ores (zinc shares the tag with Create’s zinc).

**Heat treating steel** (tools and ingots; `HeatTreatModel`, pure and unit tested):

1. Heat in a Forge block. The item’s glow color shows its temperature: dull red, cherry, orange, yellow.
2. Quench in a cauldron of water (fastest, hardest, can crack high-carbon steel) or of quench oil made from seeds (slower, safer).
3. Temper by reheating gently. Tooltip temper colors go straw, bronze, purple, blue: each step trades some hardness for toughness.
4. Or anneal: heat and leave it to cool slowly in the Forge. Softest and toughest, and cheaper to repair.

Each steel item carries `heat_treat:carbon` (low, medium, high), `heat_treat:state` (as-forged, quenched, tempered with a color, annealed) and computed `hardness` and `toughness` (0 to 100). The tooltip names the microstructure: ferrite and pearlite (as-forged or annealed), martensite (quenched), tempered martensite.

**Effects on tools:**

- Hardness changes mining speed by up to plus or minus 30 percent and adds up to 1 attack damage.
- Toughness scales durability from 0.6x to 1.5x.
- Brittleness: quenched, untempered high-carbon tools have a chance to chip on stone and obsidian, losing 5 percent durability at once. Tempering removes most of the risk.
- Cracking: quenching high-carbon steel in water has a 20 percent chance to crack the item into scrap; oil makes it 5 percent.

## In-game help

> **Superseded in 2.0.0.** This section describes the 1.0 design, where every player installed the mods. See “2.0.0: server-only” for what replaced it.

Players learn everything inside the game; the web page is only for downloads. Four parts, all in our mods:

**Guide book** (Midway Misc Mods, client screen plus one item):

- Every player gets a “Midway Misc Guide” the first time they join a world or server with the mod (tracked per player, so it is given once). It can also be crafted from a book and an iron nugget if lost.
- No guide-book library has a Fabric build for 26.4.1 (Patchouli, Lavender and Modonomicon had none on Dec 22), so the book is our own simple screen: pages defined in `assets/midway_misc/guide/*.json` with headings, short paragraphs and pictures (PNG files in `assets/midway_misc/textures/guide/`). Turn pages with arrows; a contents page jumps to each chapter.
- Chapters: Roadster (placing, speed, gaps, two seats, headlights), Dirt Bike (crafting, colors, controls), Races (gates, wand, leaderboard, bike park), Crystals (metals, ligands, growing, what each crystal does), Alloys and Heat Treating (crucible, forge, quench, temper, anneal). The Crystals and Alloys chapters appear only when Ligand Lab and Heat Treat are installed, through a small chapter registry each mod adds to.
- Pictures: item and block icons drawn live in the screen, a few diagrams made by `gen_textures.py` (a rail gap, the spectrochemical series, the temper colors), and screenshots captured by the client game test.

**Advancements as a hint trail:** one tab per mod, data-generated, each description pointing at the next step:

| Tab | Trail |
| --- | --- |
| Midway Misc | Get the guide; Ride a roadster; Jump a gap; Get flashed (headlights); Craft a dirt bike; Paint a bike; Clear a fence; Finish a race; Beat your best time |
| Ligand Lab | Find nickel, cobalt or chromium; Make a salt; Make a ligand; Grow a crystal; Grow a flawless crystal; Build a charm; Build a humidity sensor |
| Heat Treat | Make bronze; Make steel; Quench a tool; Temper it; Anneal it; Crack one (a hidden, joking advancement) |

Custom criteria fire from our code (riding, bridging, greeting, race finish, growth, treatment).

**Recipe viewer:** JEI is in both packs (it had a Fabric 26.4.1 build on Dec 22; EMI did not). Our mods add a small JEI plugin, compiled against JEI’s API and loaded only when JEI is present, that shows the Alloy Crucible, Crystallizer and Forge recipes. Normal crafting recipes show without extra work.

**Tooltips:** short notes on every item and block, as planned in each section.

**Install page:** one modest page on Evanda’s GitHub Pages site (remingtons.org) with the two pack links, the server address, the whitelist request note and the short install steps from the friend install guide. It is written in milestone 23 and published only with his go-ahead at release.

## Client and server split

> **Superseded in 2.0.0.** This section describes the 1.0 design, where every player installed the mods. See “2.0.0: server-only” for what replaced it.

One jar works everywhere: it holds both the common code and the client code, and Fabric loads only the common part on a dedicated server. In single player, and when one player hosts for friends, that player’s game runs both halves.

| Feature | Runs on | Needed where |
| --- | --- | --- |
| Force new physics | Both | Server and every player (otherwise carts stutter on screen) |
| Top speed, curve cap, powered-rail boost | Server | Server |
| Gap bridging | Server | Server |
| Two seats: passenger limit | Server | Server |
| Two seats: rider placement | Both | Server and every player |
| Pass detection, sending the flash | Server | Server |
| Roadster model, wheels, headlight animation, glow | Client | Every player |
| Dirt bike entity, item, color, damage, pickup | Server (registered on both) | Server and every player |
| Dirt bike movement | Rider’s game, checked by the server | Server and every player |
| Dirt bike model, lean, sound | Client | Every player |
| Races: gates, timing, leaderboard data | Server | Server |
| Race timer on screen, leaderboard board text | Client | Every player |
| Ligand Lab and Heat Treat blocks, items, recipes, ores, growth, tool stats | Server (registered on both) | Server and every Workshop player |
| Crystal glow, tooltips | Client | Every Workshop player |
| Config screen | Client | Optional |

**Result:** host and players all need the mod, so the modpack is the only thing anyone installs. A player without the mod who joins a modded host would see stuttering vanilla carts, so the mod requires a matching install on both ends. Use Fabric API’s Mod Protocol API (added in Fabric API 0.167.0) so a player without the mod gets a clear “install Midway Misc Mods” message instead of joining. Confirm the API’s exact usage in milestone 1; if it does not fit, use a version handshake payload at join that disconnects with the same message.

## Config

One JSON file on the server, `config/midway_misc.json`, read with Gson (already bundled with Minecraft). Missing or broken files are replaced with defaults (a broken one is first copied to `midway_misc.json.bad-<time>`, and saves go through a temporary file); out-of-range values are clamped and written back. Operators change settings with `/midwaymisc set <name> <value>` and reread the file with `/midwaymisc reload`. Since 2.0.0 everything is read on the server; there are no client settings. `configVersion` (not a setting) lets a newer release migrate older files: version 2 (2.0.2) raised `bikeHopHeight` to at least 2.25 and turned the second seats off.

| Key | Default | Range | Notes |
| --- | --- | --- | --- |
| `speedMultiplier` | 3.0 | 1.0 to 5.0 | Times vanilla, on straight track |
| `curveSpeedMultiplier` | 2.0 | 1.0 to 5.0 | Times vanilla, on curves |
| `poweredRailBoost` | 2.0 | 1.0 to 4.0 | Scales the powered-rail push |
| `forceNewPhysics` | true | true or false | Turns on vanilla's newer minecart physics for everyone; gap bridging needs it. Players pick up a change when they next join |
| `gapBridging` | true | true or false | |
| `maxGapBlocks` | 1 | 0 or 1 | |
| `minBridgeSpeed` | 2.0 blocks/s | 0.5 to 10 | |
| `twoSeats` | false | true or false | Off because a plain game draws both riders in one spot |
| `headlightGreeting` | true | true or false | |
| `greetRadius` | 3.0 | 1.5 to 6.0 | |
| `greetCooldownSeconds` | 10 | 2 to 60 | |
| `greetRequiresRider` | false | true or false | |
| `bikeTopSpeed` | 16 blocks/s | 6 to 24 | |
| `bikeTurnDegrees` | 4.0 | 0 to 15 | Degrees a tick that A and D turn a ridden bike |
| `bikePassenger` | false | true or false | Off for the same reason as `twoSeats` |
| `bikeHopHeight` | 2.25 blocks | 0 to 3 | |
| `raceIdleTimeoutMinutes` | 10 | 2 to 60 | |
| `roadsterModel` | true | true or false | Shows carts as roadsters; false leaves plain minecarts. Applies to carts as they load |

Ligand Lab and Heat Treat keep their tuning in JSON files (`data/ligand_lab/chemistry/chemistry.json`, `data/heat_treat/heat_treat/steel.json` and `alloys.json`) rather than this config. Since the December 2026 audit they load through data packs: a pack with the same path overrides the jar's copy, and `/reload` picks up changes.

**Mod Menu screen:** removed in 2.0.0 along with every client-side piece; settings are the `/midwaymisc` command.

## Automated tests

Three layers, all runnable on a laptop and in CI.

**1. Unit tests** (`src/test/java`, JUnit 5, plain JVM; `logic/` has no Minecraft imports):

| Class | Cases |
| --- | --- |
| `SpeedMathTest` | 3x gives 1.2 blocks/tick; water halves; multiplier clamps at 1 and 5; curve cap never exceeds top speed |
| `GapBridgeTest` | every row of the gap edge-case table; slow cart refused; two bridges with no rail between refused; safety stop tick count |
| `FacingTest` | front follows velocity; holds when stopped; flips on reversal; starts from rider look |
| `PassDetectorTest` | head-on pass fires once; crossing fires; overtake does not; out of radius does not; pair and cart cooldowns |
| `HeadlightAnimationTest` | angle and lit state at ticks 0, 3, 6, 8, 11, 15, 19, 24, 27 |
| `RoadsterConfigTest` | defaults; clamping; broken JSON replaced by defaults |

**2. Server game tests** (`src/gametest/java`, Fabric game test API; they run during `./gradlew build`). Each test lays its own track with `setBlock` on a flat floor, spawns a minecart with a starting velocity, ticks, and asserts:

- `reachesTopSpeed`: 40 blocks of straight track with powered rails every 8 blocks; peak speed between 22 and 24.5 blocks/second.
- `crossesSingleGap`: straight track, one rail removed; cart is on a rail 4 blocks past the gap within 40 ticks and speed loss is under 10 percent.
- `refusesDoubleGap`: two rails removed; cart is not on the far rail after 60 ticks.
- `gapIntoCurve` and `gapIntoWrongCurve`: crosses into a curve that opens toward it; refuses one that does not.
- `slopeGapUpAndDown`: crosses at a slope top and on a descent.
- `endOfTrackNoFlight`: cart that leaves the last rail never travels more than 2.5 blocks past it.
- `curveAtSpeed`: a 90-degree curve entered at full speed; cart stays on rails and stays under the curve cap.
- `twoSeats`: two mock players ride one cart; a third is refused; a mob cannot take the second seat.
- `passTriggersGreeting`: two carts on parallel tracks head toward each other; the server-side greeting counter records exactly one event per cart.

If a mock player cannot ride in 26.4.1, test the passenger-limit method directly and cover riding manually.

**3. Client game test** (optional in CI): opens a world, places a cart on rails, screenshots it closed and mid-flash. Run locally with `./gradlew runClientGameTest`. In CI use the production client test task with `useXVFB = true` and the `-Dfabric.client.gametest.disableNetworkSynchronizer=true` flag the [Fabric testing docs](https://docs.fabricmc.net/zh_cn/develop/automatic-testing) suggest for GitHub Actions. Screenshots upload as build artifacts for a person to look at.

**Manual checks** (listed in `docs/TESTING.md`, done once per release): ride a 200-block loop with curves, slopes and three single gaps; two players in one cart; two carts passing at night; dedicated server plus two clients.

**Tests for the bike, races, crystals and alloys** (same three layers):

| Area | Unit tests | Game tests |
| --- | --- | --- |
| Dirt bike | `BikeMathTest`: acceleration to top speed in about 40 ticks, coasting, braking distance, reverse cap, turn-rate taper, hop cooldown; `BikeColorTest`: dye mixing matches leather armor | `placeBikeFromItem`, `colorSurvivesPickup`, `breakDropsItem`, `sneakUsePicksUp`, `twoRiders`, `stepUpOneBlock`, `noStepUpTwoBlocks`, `hopClearsFence`, `sinksInWater` (movement driven through a test-only input hook) |
| Races | `RaceLogicTest`: in-order gates, skipped gate, laps, fast vehicle crossing a gate between ticks, idle timeout, best-time ranking | `soloTimeTrial`, `missedCheckpointNoTime`, `leaderboardKeepsBestPerPlayer` |
| Bike park | none | `bikeParkTemplatePlaces` (template exists, start gate linked) |
| Ligand Lab | `CrystalFieldTest`: spin state and unpaired electrons for each metal and ligand; tetrahedral chloride rule; `ComplexColorTest`: table hits and wavelength fallback; `CrystalGrowthTest`: cooling rate and purity to stage | `crystallizerGrowsCrystal` (sped-up ticks), `ironAmmoniaMakesSludge`, `humiditySensorSignalsInRain` |
| Heat Treat | `HeatTreatModelTest`: hardness and toughness after each step; crack chances; `AlloyRatioTest` | `crucibleMakesBronze`, `quenchTemperChangesStats` |

## Build, versioning, CI and release

> **Superseded in 2.0.0.** The packwiz packs and `.mrpack` files described here are gone. Releases now publish the three jars and `server-mods.txt` whenever `mod_version` changes on `main` (see “2.0.0: server-only” and the README).

**Versioning:** `MAJOR.MINOR.PATCH+mc<minecraft>`, for example `1.0.0+mc26.4.1`. A new Minecraft version means a new build with the same mod version. Git tags are `v1.0.0`. Keep a `CHANGELOG.md`.

**Local commands:** `./gradlew build` (compiles, runs unit and server game tests, writes `build/libs/midway-misc-mods-1.0.0+mc26.4.1.jar`), `./gradlew runClient`, `./gradlew runServer`, `./gradlew runClientGameTest`.

**`.github/workflows/build.yml`** (every push and pull request):

```yaml
name: build
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '25' }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew build --stacktrace
      - uses: actions/upload-artifact@v4
        with: { name: jar, path: build/libs/*.jar }
      - if: failure()
        uses: actions/upload-artifact@v4
        with: { name: reports, path: build/reports }
```

Add a second job, allowed to fail at first, that runs the production client game test under XVFB and uploads screenshots.

**`.github/workflows/release.yml`** (on a `v*` tag): build, attach the jar to a GitHub release, then `./gradlew modrinth` with the Minotaur plugin using a `MODRINTH_TOKEN` repository secret. Minotaur settings: project slug `midway-misc-mods`, version type `release`, loaders `fabric`, game versions `26.4.1`, dependency `fabric-api` required, `modmenu` optional, changelog from `CHANGELOG.md`.

**Modrinth project:** name “Midway Misc Mods”, client and server both required, license MIT, a few screenshots, description written without any car brand or model name. Listing can start unlisted so only people with the link see it while friends test.

**Modpack (`.mrpack`):** maintained with [packwiz](https://packwiz.infra.link) in `modpack/` (`pack.toml`, one `.pw.toml` per mod). The [.mrpack format](https://docs.modrinth.com/modpacks/format) is a zip with `modrinth.index.json` listing each file with sha1 and sha512 hashes and download links from allowed hosts (cdn.modrinth.com, github.com). packwiz fills hashes and links for you.

| Mod | Midway Misc Pack | Workshop Pack | Client | Server |
| --- | --- | --- | --- | --- |
| Fabric API | Yes | Yes | required | required |
| Midway Misc Mods | Yes | Yes | required | required |
| Ligand Lab | No | Yes | required | required |
| Heat Treat | No | Yes | required | required |
| JEI (recipe viewer) | Yes | Yes | required | optional |
| Create | No | Once a matching build exists | required | required |
| Mod Menu | Yes | Yes | optional | not needed |
| Tunnel mod (fallback hosting) | Only if Evanda wants it | Only if Evanda wants it | optional | not needed |

Two packwiz packs live in `packs/roadster/` and `packs/workshop/`, each with its own version. Build with `packwiz modrinth export` to get `Midway-Misc-Pack-<version>.mrpack` and `Workshop-Pack-<version>.mrpack`. Publish each as a Modrinth modpack project so players install with one click from the Modrinth App, and attach the files to the GitHub release for Prism Launcher users. The server’s start script reads the matching pack’s `pack.toml` (section “Running your own server”). Before the mods are on Modrinth, a private test pack can point at the jars’ GitHub release links (the repo must be public for friends to download them), or testers can be handed the jars.

Creating the GitHub repo, adding the Modrinth token, publishing the projects and tagging releases all wait for Evanda’s go-ahead.

## Running your own server

> **Superseded in 2.0.0.** The server no longer uses packwiz. `docs/SERVER.md` and the scripts in `server/` are the current guide.

Evanda runs a Fabric dedicated server, and that is the main way people play. It replaces the Realm, which can’t run mods. One player hosting is kept as a fallback for when the server is down.

**Machine (Evanda’s choice: a home computer):** Java 25, 2 or more CPU cores, 4 GB of memory for the server (6 GB above 8 players), 20 GB of disk for the world and backups, a wired network connection, and sleep turned off. Give it a fixed local address (a DHCP reservation on the router) and allow TCP port 25565 through its firewall. Players in the house join with the local address. Friends outside the house need either router port forwarding of TCP 25565 to that fixed address (share the home’s public IP or a free dynamic DNS name, and keep the whitelist on) or a tunnel service that gives a public address without router changes; see the table below.

**Setup** (milestone 22 writes these files into `server/` in the repo, with a step-by-step `docs/SERVER.md`):

1. Install Java 25.
2. In a new folder, run Fabric’s server installer from fabricmc.net/use (Minecraft Server option), pick 26.4.1 and Loader 0.20.1, and let it generate the files. The server starts with `java -Xmx4G -jar fabric-server-launch.jar nogui` ([Fabric wiki](https://wiki.fabricmc.net/player:tutorials:server:windows)).
3. Accepting the Minecraft EULA (`eula=true` in `eula.txt`) is Evanda’s step.
4. Mods come from the pack, never copied by hand. Put `packwiz-installer-bootstrap.jar` ([releases](https://github.com/packwiz/packwiz-installer-bootstrap/releases)) in the folder. `start.sh` (and `start.bat`) runs `java -jar packwiz-installer-bootstrap.jar -g -s server <pack.toml URL>` and then starts the server ([packwiz docs](https://deploy-preview-54--packwiz.netlify.app/tutorials/installing/packwiz-installer)). `-s server` installs only the server-side mods: Fabric API and Midway Misc Mods. Mod Menu and the tunnel mod are marked client only and are skipped.
5. Copy the `server.properties` template below, start once, then stop.
6. Move the Realm world in (below), then start again.
7. Add the whitelist and operators (below).
8. Run it as a service with nightly backups (below).

`server.properties` template:

```
online-mode=true
white-list=true
enforce-whitelist=true
max-players=12
difficulty=normal
level-name=world
motd=Midway Misc Mods server
spawn-protection=0
view-distance=10
simulation-distance=8
```

**Whitelist and operators:** in the server console, `whitelist add <player name>` for each player. `op <name>` only for Evanda and anyone he chooses. Players who are not on the list cannot join, even with the address.

**Moving the Realm world:** the Realm owner opens Minecraft Realms, picks the Realm, then Configure Realm, World Backups, Download Latest, and confirms the download as a single-player world ([steps](https://shockbyte.com/help/knowledgebase/articles/how-to-download-and-use-your-realms-world)). The world folder lands in that game’s `saves` folder (the Modrinth App instance folder, or `.minecraft/saves` for the regular launcher). Stop the server, copy the folder into the server folder, rename it to match `level-name` (`world`), and start. The server must be on 26.4.1, since a world can’t move to an older version. The Realm keeps its own copy as a fallback until they decide to cancel it.

**Letting friends connect:**

| Where the server runs | How friends reach it | Cost | Notes |
| --- | --- | --- | --- |
| Home computer, players in the house | The server’s local address | Free | Simplest |
| Home computer, friends elsewhere | Forward TCP port 25565 on the router to the server; share the public IP or a dynamic DNS name | Free plus power | Exposes one port; the whitelist matters |
| Home computer behind a router you can’t change | A tunnel service that gives a public address | Often free tiers | No router changes |
| Small cloud VM | Its public address | Monthly fee | Always reachable; Evanda maintains the VM |
| Paid Fabric host | Its address | About $5 to $20 a month ([Modrinth Hosting](https://modrinth.com/hosting) listed $10 to $20 billed quarterly, all out of stock on Dec 22) | Least upkeep; upload the world and mods through its panel |

**Keeping server and players on the same version:** the packwiz pack in the repo is the one source of truth. Each release bumps the mod, updates the pack, and publishes it. The server’s start script pulls the pack on every restart, so restart the server after each release. Modrinth App players get an update button on the instance. Prism Launcher players can set the same bootstrap command (without `-s server`) as the instance’s pre-launch command so they update automatically. The Mod Protocol check refuses a player on a different version with “Install or update Midway Misc Pack \<version>”. The pack’s `pack.toml` URL is the raw GitHub link to `modpack/pack.toml` on the release tag, so the repo must be public.

**Running it as a service and backups:** on Linux, a systemd unit:

```
[Unit]
Description=Midway Misc Mods Minecraft server
After=network-online.target

[Service]
User=minecraft
WorkingDirectory=/opt/minecraft
ExecStart=/opt/minecraft/start.sh
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

On Windows, `start.bat` from Task Scheduler at startup. `backup.sh` runs nightly at 4 am: stop the service, zip the world folder to `backups/` with the date, keep 7, start the service. The server is down for about a minute.

**Fallback when the server is down:** one player opens a copy of the world in single player and shares it through the tunnel mod in the pack, or Open to LAN at home. [e4mc](https://modrinth.com/mod/e4mc) is simpler and needs no accounts but had no 26.4 build on Dec 22. [Essential](https://modrinth.com/mod/essential) works on 26.4 now but adds its own account, a friends chat and a cosmetics store. Since the server is the main route, the tunnel mod is optional; include it only if Evanda wants the fallback.

**Bedrock note:** this mod does not work on phones, tablets, consoles or Bedrock Edition.

## Friend install guide

> **Superseded in 2.0.0.** Players install nothing; `docs/INSTALL.md` is the current player guide.

This goes into the repo as `docs/INSTALL.md` and on the Modrinth page, written for users. Placeholders in angle brackets are filled in at release.

> **Midway Misc Mods: how to install**
>
> You need Minecraft Java Edition on a Windows, Mac or Linux computer, and the Microsoft account you play with. It does not work on phones, tablets, consoles or Bedrock.
>
> **Easiest way: the Modrinth App**
>
> 1. Download the free Modrinth App from modrinth.com/app and install it.
> 2. Open it and sign in with your Microsoft account (the same one you use for Minecraft).
> 3. Open this link: \<link to the Midway Misc Pack on Modrinth, or the Workshop Pack for the Workshop server>. Click **Install**. The app sets up the right Minecraft version, Fabric and Java for you.
> 4. Click **Play** on the new “Midway Misc Pack” instance.
>
> **Other way: Prism Launcher**
>
> 1. Download the pack file `Midway-Misc-Pack-<version>.mrpack` from \<link>.
> 2. Install Prism Launcher from prismlauncher.org and sign in with your Microsoft account.
> 3. Click **Add Instance**, then **Import**, choose the `.mrpack` file, and click **OK**.
> 4. Select the new instance and click **Launch**.
>
> **Play together**
>
> - Our server: in Minecraft, click Multiplayer, then Add Server, and type the server address you were given. Ask the server owner to add your Minecraft name to the whitelist first.
> - Friends: in Minecraft, click **Multiplayer**, then **Add Server** or **Direct Connection**, paste the address, and join. Everyone must use the same pack version.
> - If the server is down, one person can open the world on their own computer and share it; friends join with the address they share.
>
> **Using it**
>
> - Place a minecart on rails and it shows up as a black roadster. Two players fit in one car.
> - Powered rails get you up to top speed; the car slows a little for corners.
> - It can jump one missing rail, but not two.
> - When two cars pass each other, they flash their headlights. Craft a dirt bike (iron, a furnace and black wool), add dye in the crafting grid to paint it, and ride with W, the mouse and Space to hop. Ride through a race start gate to start a timed run.
>
> **Problems?**
>
> - “Install Midway Misc Mods” message when joining: install the pack, or update it to the host’s version.
> - Game will not start: in the app, check the instance uses the pack’s Minecraft version and try **Repair**.
> - Updates: when a new pack version is out, the Modrinth App shows an update button on the instance. In Prism, import the new `.mrpack`.

At release, Claude Code checks each step against the current Modrinth App and Prism Launcher screens and fixes button names that changed.

## Milestones for Claude Code

> **Historical.** The milestones that built 1.0.0. Later work is tracked in GitHub issues and `docs/AUDIT-2026-12.md`.

Do these in order. Commit after each with a message naming the milestone. Stop and ask Evanda only at the points marked **Ask**. Never use a car brand or model name in code, assets, commits or text.

1. **Project skeleton.** Generate the 26.4.1 template (split client sources), turn it into the three-subproject repo layout above (Ligand Lab and Heat Treat as empty stubs for now), apply `gradle.properties` and `build.gradle`, wrapper Gradle 9.9.4, Java 25 toolchain. **Ask** once whether Evanda accepts the Minecraft EULA for test runs (`eula = true`).
   - Check: `./gradlew build` passes; `./gradlew :midway-misc-mods:runClient` reaches the title screen with all three mods listed.
2. **Vanilla recon.** Run `./gradlew genSources`. In `docs/VANILLA_NOTES.md`, record exact class names, signatures and line references in 26.4.1 for: `AbstractMinecart.useExperimentalMovement`, its behavior field and constructor choice, `NewMinecartBehavior` tick, `getMaxSpeed`, powered-rail boost constant and method, off-rail handling, how rail position and shape are read, `canAddPassenger`, the passenger attachment method, the minecart renderer class and render-state type, `BuiltInClientRegistries.ENTITY_RENDERER` usage, Fabric API’s Mod Protocol API, the living-entity riding hooks for the dirt bike (controlling passenger, ridden input and speed, step height), the `dyed_color` component, entity synced data, structure template saving in data generation, and Fabric’s biome modification API for ores.
   - Check: every item has a signature and a file path.
3. **Pure logic and unit tests (carts).** `SpeedMath`, `RailShapeLite`, `RailView`, `GapBridge`, `Facing`, `PassDetector`, `HeadlightAnimation`, `RoadsterConfig`, with unit tests.
   - Check: `./gradlew test` passes; every gap edge-case row has a test.
4. **Physics spike: forced new physics and speed.** Mixins for `useExperimentalMovement` and `getMaxSpeed`, powered-rail boost, curve cap. Game tests `reachesTopSpeed` and `curveAtSpeed`.
   - Check: both pass in a world without the experiment; a cart in `runClient` looks smooth at full speed. If not, switch to Plan B, record why, and make the same tests pass.
5. **Gap bridging.** `CartState` mixin, recording, detection, crossing, safety stop, gap game tests.
   - Check: all gap game tests pass; a manual ride over three single gaps works; a two-block gap still derails.
6. **Two seats.** Passenger limit and seat placement using `Facing`.
   - Check: `twoSeats` passes; with a second dev client on LAN, both players sit side by side, driver on the left of the car’s front.
7. **Roadster model and renderer.** Model, textures, renderer registration, facing flip, wheels, glow pass, fallback.
   - Check: client game test screenshot shows the roadster; `roadsterModel=false` shows the vanilla cart; clean log.
8. **Headlight greeting.** Ticker, payload, client state, lamp animation.
   - Check: `passTriggersGreeting` passes; overtaking does not trigger; two carts passing at night raise, flash twice and lower their lamps.
9. **Config and Mod Menu screen.**
   - Check: config unit tests pass; changing speed in the screen changes top speed in single player without a restart.
10. **Both-sides requirement and dedicated server.** Mod Protocol API (or handshake fallback); `runServer` headless; join with a dev client.
    - Check: server starts with no client-class errors; a modded client joins; a client without the mod is refused with the install message.
11. **Dirt bike entity and item.** Entity type, item, recipe, creative tab entry, health, damage, break drop, sneak pickup, two riders, dye crafting and repainting, synced color.
    - Check: `BikeColorTest` and game tests `placeBikeFromItem`, `colorSurvivesPickup`, `breakDropsItem`, `sneakUsePicksUp`, `twoRiders` pass.
12. **Dirt bike riding.** `BikeMath`, controls, step-up, hop, water, falls, rider-driven movement with server checks.
    - Check: `BikeMathTest` and the movement game tests pass; in `runClient` a ride across hills reaches about 16 blocks/second; a second LAN client sees smooth motion.
13. **Dirt bike model, renderer and sound.** Trail-bike model, base and paint textures, tint, lean, airborne tilt, headlight glow, vanilla engine sound.
    - Check: client game test screenshots of three bike colors; no new audio files in the jar.
14. **Races.** Controller, gates, wand, `RaceLogic`, timer HUD, group countdown, saved times, leaderboard board, commands.
    - Check: `RaceLogicTest` and race game tests pass; a manual three-gate course times a bike run and a roadster run separately.
15. **Bike park and rail circuit.** Jump Ramp block, `BikeParkBuilder` and `RailCircuitBuilder` in data generation.
    - Check: `bikeParkTemplatePlaces` passes; in `runClient`, `/place template midway_misc:bike_park` builds a park whose jump line launches a bike at speed and whose course times a run.
16. **Create check.** Look up Create’s and Create Fabric’s current versions. The decision is to stay on 26.4.1, so go on to milestone 17 unless a Create Fabric build for 26.4.x now exists; if it does, add it to the Workshop pack as part of milestone 23.
17. **Ligand Lab: ores, salts and ligands.** Nickel, cobalt and chromium ores (with tin and zinc for Heat Treat in the same worldgen pass), Lab Bench, metal salts, ligand items and recipes, data files for metals, ligands and complexes.
    - Check: ores generate in a new test world; every salt and ligand can be made in survival.
18. **Ligand Lab: growing and effects.** `CrystalField`, `ComplexColor`, `CrystalGrowth`, Crystallizer block, crystal clusters, paramagnetic charm, humidity sensor, iron detector.
    - Check: unit tests and Ligand Lab game tests pass; copper with ammonia grows a deep blue-violet crystal in `runClient`; the high-spin iron(III) charm pulls items from 6 blocks and the low-spin cobalt(III) charm does nothing.
19. **Heat Treat: alloys.** Alloy Crucible, alloy data files, bronze, brass, cupronickel, steels, stainless, cobalt-chrome, bronze and steel tool tiers.
    - Check: `AlloyRatioTest` and `crucibleMakesBronze` pass; a full survival path from ore to steel pickaxe works.
20. **Heat Treat: heat treating.** Forge, quench cauldrons (water and oil), tempering, annealing, item components, tooltips, tool effects, chipping and cracking.
    - Check: `HeatTreatModelTest` and `quenchTemperChangesStats` pass; tooltips show microstructure names; a quenched high-carbon pick mines faster than an annealed one.
21. **In-game help.** Guide item and screen, page JSON for every chapter, chapter registry, first-join gift, data-generated advancement tabs with custom criteria, JEI plugin for the custom recipe types, tooltips review, guide diagrams.
    - Check: a new player gets the book once; every chapter opens and its pictures load; each advancement can be earned in a test world; JEI shows crucible, crystallizer and forge recipes; the Crystals and Alloys chapters hide when those mods are absent.
22. **Own server and server packs.** `server/` scripts, `server.properties` template, systemd unit, backup script, `docs/SERVER.md`; test locally by starting a Fabric 26.4.1 server through `start.sh` from a local `pack.toml` for each pack.
    - Check: the server syncs mods from the pack on start; vehicles, races, crystals and alloys all work on the dedicated server; a client on an older pack version is refused with the install message; the backup script produces a restorable world zip.
23. **CI and packaging.** `build.yml`, `release.yml` (not triggered), `CHANGELOG.md`, `docs/INSTALL.md`, `docs/TESTING.md`, both packwiz packs (with JEI), and the install page for remingtons.org (written, not published). Check Create’s status again and whether the tunnel mod fallback has a 26.4.1 build. Build local `.mrpack` files that use the locally built jars for testing only.
    - Check: workflow files pass `actionlint`; both local packs import into Prism Launcher and launch; the Workshop pack shows all three mods.
24. **Release (Ask first).** With Evanda’s yes: create the GitHub repo, add the `MODRINTH_TOKEN` secret, create the three mod projects and two modpack projects on Modrinth (unlisted to start), tag `v1.0.0`, publish the packs, point the server at the published `pack.toml` files.
    - Check: a fresh Modrinth App install of each pack joins Evanda’s server; Evanda confirms before anything is made public.

## As built: differences from this plan

Changes made while building, kept here so the plan matches the code.

- **Races:** the Race Controller has no screen. Used while riding, it starts a group countdown for riders at the start gate. Used on foot, it cycles which vehicles may race (sneak-use cycles the laps) and shows the course. `/race` commands do the rest, and `/race start <course>` starts a countdown from anywhere. `/race place bike_park` and `/race place rail_circuit` build the two ready-made courses in code instead of from structure files.
- **Leaderboard:** a 2 x 2 block board so the names fit.
- **Jump ramp:** the upward kick is 0.3 + 0.01 x speed in blocks per second (the plan said 0.6 + 0.02, which threw bikes far too high).
- **Ligand Lab chemistry values** ship inside the mod as `data/ligand_lab/chemistry/chemistry.json` (metals, ligands, colors and failures in one file). A data pack with the same path overrides it (since the December 2026 audit).
- **Lab Bench:** use it holding an ingot to get two salts (copper, iron, nickel, cobalt, chromium); a cobalt(II) or iron(II) salt plus one redstone makes the (III) salt; a crystal of at least small size plus four copper ingots makes a paramagnetic charm.
- **Crystallizer:** fill it with a water bucket or bottle, then a salt and a ligand. A campfire, fire, lava or magma block below dissolves it over 30 seconds; take the heat away and it cools and grows one stage every 5 minutes (a quarter of a Minecraft day). Wool on three sides means slow cooling, which can reach flawless. Use it with an empty hand to check on it; sneak-use to harvest early.
- **Heat Treat crucible:** use it holding an ingredient to add one (sneak to add the stack): copper, tin, zinc, iron, coal or charcoal, nickel, chromium, cobalt or any steel ingot. Once heated for 10 seconds, use it with an empty hand to pour. Sneak-use with an empty hand tips the metals back out. The ratios are in `data/heat_treat/heat_treat/alloys.json`; stainless steel is 7 steel : 2 chromium : 1 nickel. Nickel, chromium and cobalt come from Ligand Lab (through the `c:ingots/*` tags), so those three alloys need both mods.
- **Steel comes as three ingots** (mild, medium-carbon and high-carbon); a steel tool's carbon level is set by which ingot made it. Stainless steel tools heat treat as medium-carbon steel. Cobalt-chrome tools don't heat treat but survive fire and lava. Steel armor is plain (not heat treated). Steel ingots themselves aren't heat treated, only tools.
- **Forge:** fed with coal, charcoal or a coal block, it heats a tool to about 1100°C. Nearby players see the tool's temperature and glow color. Use it with an empty hand to take the tool out. Out of the forge a tool stays hot enough to harden for about 9 seconds.
- **Quench oil** is a bottle (glass bottle + 4 wheat seeds) poured into an empty cauldron, up to three bottles.

- **Guide book:** chapters are found by listing every `assets/<mod>/guide/*.json`, so Ligand Lab's and Heat Treat's chapters appear only when those mods are installed, with no code link between the mods. Every player gets the guide once on first join (tracked with a player tag); it's also crafted from a book and an iron nugget.
- **Advancements:** each mod has one custom trigger (`<mod>:event` with an `event` name) for what our code notices, plus vanilla triggers (`inventory_changed`, `recipe_crafted`) where they fit. Ligand Lab also has an advancement for placing the iron detector.
- **Recipe viewer:** the JEI plugin waits until `cdn.modrinth.com` can be reached from the cloud build (JEI's jar comes from there). Normal crafting and smelting recipes already show in JEI without it; only the crucible, crystallizer and forge steps need the plugin, and the guide book covers them.

- **Packs (1.0 only, removed in 2.0.0):** named Midway Misc Pack (`packs/roadster`) and Midway Workshop Pack (`packs/workshop`). `tools/make_packs.py` writes the packwiz files (external mods from the Modrinth API with their published hashes, our jars pointing at the GitHub release for the tag) and local test `.mrpack` files with our jars inside. JEI and Mod Menu are client-only in the packs, so the server skips them. No tunnel mod is included (e4mc still has no 26.4.1 build).
- **Releases (1.0 only; see “2.0.0: server-only” for the current flow):** `release.yml` made the packs and `.mrpack` files for the tag, creates the GitHub release, and publishes to Modrinth with `tools/modrinth_publish.py` (Modrinth's API directly, in place of the Minotaur plugin) only if a `MODRINTH_TOKEN` secret and a `MODRINTH_PROJECTS` variable are set. It also pushes the regenerated pack files to a `packs` branch, which is what the server's `PACK_URL` reads. Downloads come from GitHub Releases, so the repo is public. Nothing runs until a `v*` tag is pushed.

- **Sea salt** comes from smelting a water bottle (or cooking one on a campfire) rather than a cauldron step. As built the recipe accepts any potion, not only water.

- **Evanda (2.1.0):** a character added after the plan. Server side he is a `midway_misc:evanda` mob that can't be hurt and doesn't move; a plain game is told he's a Mannequin (the player-shaped entity in 26.x) whose profile points at the skin `midway_misc:entity/evanda` in the server's resource pack, holding a book with the `midway_misc:purple_book` model. Right-click: one line, picked first by kind (Proverbs in the King James Version, Tennyson or Poe, or a Shakespearean insult, a third each) and then at random, plus one food item per player per day (a player tag holds the day). When a player hits him he says "I'm not mad, just disappointed.", the player is thrown up about 7 blocks with fall damage cancelled, and on landing six chickens ring them, peck for half a heart about every 1.5 seconds (on Easy or harder) and vanish after 6 seconds. Since the second audit they stop pecking once the player is down to two hearts, so the joke can't kill anyone. Operators place him with `/midwaymisc evanda`; the guide has an Evanda chapter.

- **After the December 2026 audit:**
  - **Course ownership:** a course stores its placer as `owner`. The owner or an operator changes it; older courses without an owner are operator-only.
  - **Race blocks:** craftable at an iron-tier cost (recipes in `tools/gen_race_assets.py`).
  - **Bike driving:** the bike's server-side driving model (`travel()` for a ridden bike, `BikeMath` speed, steer and hop) is gone. A plain game drives the scaled horse from its attributes (`bikeTopSpeed`, `bikeHopHeight`) plus the server's `bikeTurnDegrees` view turn.
  - **Client leftovers:** block-entity client sync, `animateTick` and the oil cauldron block models are removed.
  - **Shared helpers:** these live once in `common/` and are copied into each mod at build time.
  - **Forge fuel:** the forge saves its unburnt fuel items (`FuelItems`) beside the burn time and drops them as they went in; older forges with only a burn time drop charcoal.
  - **`/race place`:** rebuilding the same kind of course with its controller in the same spot keeps its times, board links and owner; any other course in the area is replaced.
  - **Data files:** the crucible stores item ids, so tip-out returns exactly what went in. `steel.json` (new `temper_heat_ticks`), `alloys.json` and `chemistry.json` (ligands gained `charge` and `denticity`) load through data packs and reload with `/reload`.

- **Resource pack from GitHub (2.2.1):** Polymer writes its pack zip with sorted entries and a fixed time, so the same mods always give the same bytes. Each release attaches that pack (`tools/build_resource_pack.sh` runs a throwaway server in CI) with its SHA-1. When a server starts, `PackRedirect` reads the release's SHA-1 for its version; a mixin on `ServerCommonPacketListenerImpl.send` then rewrites Polymer's offer of its main pack to the release's address, only when the release's SHA-1 equals the hash in Polymer's offer. The pack keeps Polymer's main UUID, so Polymer still knows which players have it. Otherwise (setting `packFromGitHub` off, GitHub unreachable, other mods' assets in the pack) Polymer's own same-port offer goes out unchanged. This fixes home routers that stall on a looped-back pack download.

- **Evanda's home (2.2.2):** `EvandaHome` keeps one resident Evanda (entity tag `midway_evanda_resident`, his UUID and home in `world/midway_misc_evanda.json`). The home is picked once with `findClosestBiome3d` for flower forest, meadow, sunflower plains or cherry grove within 640 blocks of world spawn, then the nearest grass or dirt surface to a bee nest or beehive POI within 40 blocks of that point; with no such biome, a bee nest within 96 blocks of spawn or spawn itself, with flowers planted around it. He gets a vanilla home restriction (radius 5) that his stroll goals need, so command-placed copies stand still. When he's removed with a destroying reason he's placed again after 100 ticks, and a check every 5 seconds while his home's entities are loaded catches anything else; an older resident that loads later is discarded. The launch on a hit is now 1.62 up and 2.2 away from him (about 14 blocks up and 15 back for a player).

## Where to build, and open decisions

**Cloud build:** Evanda allowed the Fabric download sites on Dec 22, so milestones can run on the Claude cloud machine. That machine has Java 21, and Fabric for 26.x needs Java 25 to run Gradle itself, so the build first installs JDK 25. If a download is blocked, add its host. The full list a Fabric build normally fetches:

- `maven.fabricmc.net`, `meta.fabricmc.net` (Fabric libraries and versions)
- `piston-meta.mojang.com`, `piston-data.mojang.com`, `launchermeta.mojang.com`, `libraries.minecraft.net`, `resources.download.minecraft.net` (Minecraft jars, libraries and assets)
- `services.gradle.org`, `plugins.gradle.org`, `repo.maven.apache.org` (Gradle wrapper and plugins)
- `api.modrinth.com` (Mod Menu at compile time; optional)

JDK 25 itself may need extra hosts depending on where it comes from: the Adoptium Temurin builds use `api.adoptium.net` and GitHub release downloads (`github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`); Gradle’s automatic toolchain download also uses `api.foojay.io`. The build reports any host that is still blocked.

Otherwise run it on a laptop with JDK 25: clone or create the repo, put this file at `DESIGN.md`, and tell Claude Code “Follow DESIGN.md milestone by milestone.”

**Decisions for Evanda:**

- Decided Dec 22: stay on 26.4.1 and add Create when a matching build ships; server on a home computer; no bike fuel; name Midway Misc Mods; Fabric download sites allowed for cloud builds.
- Accept the Minecraft EULA for automated test runs and on the server (asked when the build reaches it).
- How friends outside the house connect: router port forwarding or a tunnel service.
- Tunnel mod fallback in the packs: none, e4mc (no accounts, waiting on a 26.4 build) or Essential (works now, adds accounts, friend chat and a store).
- Defaults to confirm: 16 blocks/second on curves for carts, 16 blocks/second top speed for bikes, 2 blocks/second minimum to jump a rail gap, headlight flash with no rider needed, red as the default bike color.
- Release step: GitHub repo name and visibility (public is needed for the pack links), Modrinth account, and when to go public.
