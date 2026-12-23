# Testing

## Automated (runs in the cloud build and on GitHub for every push)

`./gradlew build` compiles the three mods and runs:

- **Unit tests** for the pure rules: roadster speed and gap planning, the headlight pass detector and animation, bike handling, race timing, crystal-field chemistry and colors, crystal growth, the steel heat-treatment model and alloy ratios.
- **Server game tests** in a real Minecraft server: carts on track and over gaps, seats, the greeting, bikes, races and course building, the crystallizer, lab bench, sensors and charm, the crucible, forge, quenching, tempering and annealing, the first-join guide and advancements.

`xvfb-run -a ./gradlew runClientGameTest` starts the real game on a virtual screen, checks the client side (settings screen, joining a dedicated server, riding the bike) and saves screenshots to each module's `build/run/clientGameTest/screenshots/`.

These test runs accept the Minecraft EULA for the automated test servers only. A real server's owner accepts it themselves (docs/SERVER.md).

## By hand, before a release

1. Install the local test pack (`python3 tools/make_packs.py --mrpack build/mrpack`) in Prism Launcher and start the game.
2. Ride a roadster around a loop with a one-rail gap. Pass another cart and watch the headlights.
3. Craft and paint a dirt bike, ride it over a fence and through the bike park (`/race place bike_park`).
4. Grow a crystal in a crystallizer with wool around it, and make a charm.
5. Make bronze and steel in the crucible, heat a steel pickaxe in the forge, quench it in oil and temper it.
6. Start the server from `server/start.sh`, join it from the game, and check a friend on an old pack version gets the update message.
