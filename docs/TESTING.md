# Testing

## Automated (runs in the cloud build and on GitHub for every push)

`./gradlew build` compiles the three mods and runs:

- **Unit tests** for the pure rules: roadster speed and gap planning, the headlight pass detector and animation, bike handling, race timing, crystal-field chemistry and colors, crystal growth, the steel heat-treatment model and alloy ratios.
- **Server game tests** in a real Minecraft server with Polymer: carts on track and over gaps, seats, the greeting, bikes, races and course building, the test kit and test loop, the crystallizer, lab bench, sensors and charm, the crucible, forge, quenching, tempering and annealing, the first-join guide and advancements, and Evanda (no damage, the purple book, one meal a day, the chickens). Since the December 2026 audit they also cover course ownership, recipes and removal, race data recovery, countdowns in other dimensions, contents dropped from broken blocks, crucible tip-out, tempering colours, every crystal pair, data-pack loading and the shared helpers.

`tools/plain_client_test.sh` checks what players see. It starts a throwaway Fabric server with Polymer and the three mods in `plain-client-test/build/testsrv`, then starts a stock game with no mods on a virtual screen, joins, accepts the resource pack and walks through each scene: racing, lab, forge, items, guide, kit, riding the bike and Evanda. It checks what the game was told (new minecart physics, item names, the guide as a book, the bike's horse stand-in, Evanda's skin and book) and what happens to the player (the launch, a soft landing, the pecks) and saves screenshots to `plain-client-test/build/run/clientGameTest/screenshots/`. Name scenes to run only some, like `tools/plain_client_test.sh ride`. On Linux without a screen, run it under `xvfb-run -a`.

These test runs accept the Minecraft EULA for the automated test servers only. A real server's owner accepts it themselves (docs/SERVER.md).

## By hand, before a release

1. Start a server from `server/start.sh` with the new jars and join it from the normal Minecraft launcher with nothing installed. Accept the resource pack.
2. As an operator, run `/midwaymisc kit` and `/midwaymisc track`. Ride the roadster round the loop and watch another cart's headlights as it passes.
3. Paint a dirt bike, ride it over a fence and through the bike park (`/race place bike_park`).
4. Grow a crystal in a crystallizer with wool around it, and make a charm.
5. Make bronze and steel in the crucible, heat a steel pickaxe in the forge, quench it in oil and temper it.

## Releasing

Change `mod_version` in `gradle.properties` and add its section to `CHANGELOG.md`, then merge to `main`. The release workflow builds, runs the tests and publishes the GitHub release with the jars and `server-mods.txt`. If a release for that version already exists, it does nothing.
