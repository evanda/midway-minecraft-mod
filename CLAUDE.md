# CLAUDE.md

Rules and orientation for agents working in this repo. Read this first; `README.md` is the user-facing overview and `DESIGN.md` the long design history.

## What this is

Three Fabric mods for Minecraft Java Edition 26.4.1 (Java 25), built from one Gradle repo:

| Folder | Mod id | Package | What it adds |
| --- | --- | --- | --- |
| `midway-misc-mods/` | `midway_misc` | `org.remingtons.midwaymisc` | Roadster minecarts, headlight greeting, dirt bike, races, the Evanda character, guide book, `/midwaymisc` and `/race` |
| `ligand-lab/` | `ligand_lab` | `org.remingtons.ligandlab` | Ores, salts, ligands, crystallizer, crystals |
| `heat-treat/` | `heat_treat` | `org.remingtons.heattreat` | Tin and zinc, alloy crucible, steels, forge, quenching, tempering |
| `plain-client-test/` | (test only) | `org.remingtons.plaintest` | A stock game that joins a test server and checks what players see |

Heat Treat's cupronickel, stainless and cobalt-chrome need Ligand Lab's metals (`recommends` in its `fabric.mod.json`).

## The design rule that matters most: server-only

Since 2.0.0 the mods run **only on the server**. Players use the normal launcher with nothing installed; Polymer sends them a resource pack and vanilla stand-ins.

- Never add client entrypoints, `src/client` source sets, client-only classes, renderers, screens, keybinds or custom packets. A plain game ignores them.
- Every new block, item and entity needs a Polymer stand-in (see each mod's `poly/` package and the "2.0.0: server-only" section of `DESIGN.md`): items as paper, sticks or vanilla tools with our model; blocks as spare vanilla states; anything shaped or animated as a vanilla entity carrying an item display (`look/` in `midway-misc-mods`).
- Anything that removes a block or entity must also remove its display holder, or the model is left floating for players.
- All assets live in `src/main/resources/assets/<mod>/`; Polymer packs them into the resource pack when the server starts.
- `animateTick`, block-entity client sync (`getUpdatePacket`) and creative tabs do nothing for a plain game. Don't rely on them.
- Check player-visible changes with `tools/plain_client_test.sh` (see Testing), not only server game tests.

## Published-content rules (from Evanda)

These apply to code, assets, lang strings, guide pages, commit messages, PRs, issues, releases and docs, because the repo is public:

- **No car or motorcycle brand or model names, ever.** The cart is "the roadster" or "black roadster"; the bike is "the dirt bike" or "trail bike".
- **Never mention kids or children.** Say "players" or "users".
- **In-game help is the main documentation.** The guide book (`assets/<mod>/guide/*.json`) and advancement trails teach the mods. `docs/install-page/` and the README are download and setup spots, not manuals.
- Don't quote copyrighted text (TV shows, songs, modern books) in lang files or the guide. Public-domain sources are fine.

## Releases: changing `mod_version` publishes

`.github/workflows/release.yml` runs on every push to `main` that touches `gradle.properties`. If no GitHub release exists for `mod_version`, it builds, runs every test and publishes a release with the three jars, `server-mods.txt`, `server-mods.sha256` (the hash of every jar in the list) and the resource pack (`midway-misc-resource-pack.zip` plus `.sha1`, built by `tools/build_resource_pack.sh`; servers send players to it when it matches their own pack, see `pack/PackRedirect`), which `server/update-mods.sh` and `update-mods.ps1` read on every server start. Never add a column to `server-mods.txt`: scripts already on servers read it as `name url`.

- **Only change `mod_version` when you mean to release**, and add a matching `## <version> (<date>)` section to `CHANGELOG.md` in the same commit (rename `## Unreleased` if it has the notes); its text becomes the release notes, and the release fails if that section is empty.
- Changing Fabric, Polymer or Minecraft versions in `gradle.properties` without a new `mod_version` does not release.
- Never push to `main` from an audit or side task; open a PR from a branch. Releases don't need Evanda's approval each time, but merges of other people's PRs do.
- Modrinth upload (`tools/modrinth_publish.py`) runs only if the `MODRINTH_TOKEN` secret and `MODRINTH_PROJECTS` variable are set.
- `release.yml` holds a write token, so it pins its actions to full commit SHAs (update the SHA and the version comment together), gives tokens only to the steps that use them, and passes step outputs through `env:` rather than `${{ }}` inside `run:`. Keep it that way when editing it.

## Building and testing

- JDK 25 is required (`./gradlew build`). The cloud machine has JDK 21 by default; install JDK 25 first or rely on CI.
- `./gradlew build` compiles all three mods and runs unit tests (`src/test`) and server game tests (`src/gametest`). CI runs the same on every push and PR (`.github/workflows/build.yml`).
- `tools/plain_client_test.sh [scene ...]` starts a throwaway server with the mods and joins it from a stock game, saving screenshots to `plain-client-test/build/run/clientGameTest/screenshots/`. On a headless machine use `xvfb-run -a`. The `readme` scene makes the README screenshots.
- Pure rules (`logic/`, `chem/`, `HeatTreatModel`) have no Minecraft imports and get JUnit tests. Anything touching Minecraft gets a game test.
- The test configs set `eula = true`: Evanda accepted the Minecraft EULA for automated test servers only. A real server's owner accepts it themselves.
- Don't commit run output: `srv.in`, `srv.log`, `build/`, `run/` and `__pycache__/` are ignored.

## Generated files

- Most models, textures, recipes, advancements, lang strings and guide pages come from `tools/gen_*.py` (Python 3 with Pillow; `python3 -I tools/<script>.py` from the repo root). Change the generator and rerun it rather than editing the output; rerunning should leave the tree unchanged.
- After adding or changing a recipe, run `python3 tools/gen_recipe_unlocks.py` so the recipe book can find it.
- Hand-made exceptions: `items/display/*` in Ligand Lab and Heat Treat, and Heat Treat's `models/display/oil_surface_*`.

## Code conventions

- Tabs for Java, Mojang mappings, Java 25.
- Shared helpers (`EventTrigger`, `AutoHostDefaults`, `Models`, `Poly`) live once in `common/src/main/java/org/remingtons/midwaycommon/` (shared test in `common/src/test/java`). `gradle/mod.gradle` copies them into each mod's own package at build time, replacing `@MOD_ID@`. Edit them there, and never add a class of the same name to a mod's own `help/` or `poly/` package.
- Per-entity state (greeting timers, display bookkeeping) must be cleared on Fabric's entity-unload event: Polymer doesn't destroy an entity's display holder for you.
- In 26.x, `PushReaction.BLOCK` is named `PushReaction.IMMOVEABLE`.
- Server settings live in `config/midway_misc.json` (`RoadsterConfig`). Adding a setting means a default, a clamp range, a `/midwaymisc` entry, a row in the README settings table and one in the `DESIGN.md` Config table. Bump `CURRENT_VERSION` and add a `migrate` step only when old files must change.
- Persisted data (race courses, block entities) must survive a crash: write via a temp file, and never overwrite a file you couldn't read.

## Docs to keep in step

When behaviour changes, update in the same PR: the guide page in `assets/<mod>/guide/`, `README.md` (commands, settings, what the mods add), `docs/INSTALL.md` (players), `docs/SERVER.md` (server owners), `docs/TESTING.md`, and `CHANGELOG.md` if it will ship. `DESIGN.md` marks 1.0-only sections as superseded; add to "As built" rather than rewriting history.

## Open work

GitHub issues hold the backlog; `docs/AUDIT-2026-12.md` has the December 2026 audit and a prioritized plan.
