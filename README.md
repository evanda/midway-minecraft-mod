# Midway Misc Mods

Server-only Fabric mods for Minecraft Java 26.4.1. Players join with the normal launcher and nothing installed; the server sends them a resource pack (built with [Polymer](https://modrinth.com/mod/polymer)).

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

- [docs/INSTALL.md](docs/INSTALL.md): joining the server, for players.
- [docs/SERVER.md](docs/SERVER.md): running the server, operator commands; scripts are in `server/`.
- [docs/TESTING.md](docs/TESTING.md): what the automated tests cover, the hand checks before a release, and how releases publish.
- `tools/gen_*.py`: the scripts that draw every texture and write the models, recipes and guide pages.
