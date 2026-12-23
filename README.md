# Midway Misc Mods

Fabric mods for Minecraft Java 26.4.1:

- **Midway Misc Mods** (`midway_misc`): minecarts become black two-seat roadsters with pop-up headlights, faster carts that roll over a single missing rail, a dyeable trail-style dirt bike, and timed races.
- **Midway Misc: Ligand Lab** (`ligand_lab`): grow colored crystals from metals and ligands.
- **Midway Misc: Heat Treat** (`heat_treat`): alloys, quenching, tempering and annealing.

The full design and build plan is in [DESIGN.md](DESIGN.md).

## Build

Requires JDK 25.

```
./gradlew build
```

Jars land in each mod's `build/libs/`.

## More

- [docs/INSTALL.md](docs/INSTALL.md): installing a pack, for users.
- [docs/SERVER.md](docs/SERVER.md): running the server; scripts are in `server/`.
- [docs/TESTING.md](docs/TESTING.md): what the automated tests cover and the hand checks before a release.
- `packs/roadster` and `packs/workshop`: the two packwiz packs. `python3 tools/make_packs.py` refreshes them after a build.
- `tools/gen_*.py`: the scripts that draw every texture and write the models, recipes and guide pages.
