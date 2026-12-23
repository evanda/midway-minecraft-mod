# Vanilla notes for Minecraft 26.4.1 (milestone 2)

> **Historical, from the 1.0 build.** The minecart, passenger and riding notes still describe what the server-side mixins hook. The rendering section and the Mod Protocol API note are about the 1.0 client design, which 2.0.0 removed.

Read from Loom's decompiled sources (`./gradlew :midway-misc-mods:genSources`), Mojang names.
Paths are relative to the decompiled common or client source roots.

## Toolchain actually used

- Loom `1.20-SNAPSHOT` and Gradle `9.9.4`, the versions in Fabric's official example mod for 26.4.1 on Dec 19, 2026 (the design first listed Loom 1.19 and Gradle 9.8.0).
- Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, JDK 25.
- Maven Central rate-limits the shared cloud egress (HTTP 429 and occasional false 404). On the cloud machine only, `~/tools/central_mirror.py` plus `~/.gradle/init.d/central-mirror.gradle` retry through a local cache. Nothing in the repo depends on it.

## Minecarts (`net/minecraft/world/entity/vehicle/minecart/`)

| Item | Where | Notes |
| --- | --- | --- |
| Behavior choice | `AbstractMinecart` constructor, line 102 | `useExperimentalMovement(level) ? new NewMinecartBehavior(this) : new OldMinecartBehavior(this)`; field `private final MinecartBehavior behavior` (line 64); `getBehavior()` line 147 |
| `public static boolean useExperimentalMovement(final Level level)` | `AbstractMinecart` line 594 | `level.enabledFeatures().contains(FeatureFlags.MINECART_IMPROVEMENTS)`. Also read by `CollisionContext`, `MinecartItem`, `getCurrentBlockPosOrRailBelow`, `move`, `applyEffectsFromBlocks`, interpolation choice (line 337). Server packets (`ServerEntity` line 146), client packet handling (`ClientPacketListener` line 717), `Camera`, `EntityRenderer` and `AbstractMinecartRenderer` branch on `getBehavior() instanceof NewMinecartBehavior`, so one mixin on this method switches everything consistently on both sides. |
| Tick | `AbstractMinecart.tick()` line 270 calls `behavior.tick()`; `NewMinecartBehavior.tick()` line 47: server applies gravity then `minecart.moveAlongTrack(serverLevel)`; client lerps |
| Track loop | `NewMinecartBehavior.moveAlongTrack(ServerLevel)` line 227 | Iterates sub-steps. On a rail: `calculateTrackSpeed`, then `minecart.makeStepAlongTrack(pos, shape, movementLeft)`. Off rail: `minecart.comeOffTrack(level)` and stops iterating. |
| Off rail | `protected void comeOffTrack(final ServerLevel level)` in `AbstractMinecart` line 360 | Clamps to max speed, halves on ground, `move`, air drag 0.95. Gap bridging hooks here (inject at head, cancellable). |
| Per-step rail | `protected double makeStepAlongTrack(BlockPos pos, RailShape shape, double movementLeft)` line 379 | Good place to record the last rail position and shape. |
| Top speed | `public double getMaxSpeed(final ServerLevel level)` in `NewMinecartBehavior` line 479 | Reads `GameRules.MAX_MINECART_SPEED`, halves in water, divides by 20. Replace at head. |
| Speed clamp | `calculateTrackSpeed` line 298 | First iteration clamps to `minecart.getMaxSpeed(level)` (which calls the behavior's). |
| Powered rail push | `private Vec3 calculateBoostTrackSpeed(Vec3, BlockPos, BlockState)` line 389 | Adds constant `0.06` per tick when moving, `0.2` from standstill. Scale with `@ModifyConstant`. |
| Unpowered powered rail | `calculateHaltTrackSpeed` line 381 | Halves speed, stops under 0.03. |
| Current rail | `public BlockPos getCurrentBlockPosOrRailBelow()` line 297 | New physics checks `y - 0.1` for a rail. |
| Gamerule | `GameRules.MAX_MINECART_SPEED` (`net/minecraft/world/level/gamerules/GameRules.java` line 53) | Only `NewMinecartBehavior.getMaxSpeed` reads it, so overriding that method means the experiment is never needed. |

Decision: Plan A (force the newer physics) is viable; no Plan B needed unless game tests disagree.

## Passengers

- `protected boolean canAddPassenger(final Entity passenger)` in `Entity` line 2600: `passengers.isEmpty()`. `AbstractMinecart` does not override it.
- `protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale)`: `Entity` line 2474, overridden in `AbstractMinecart` line 179 (lowers villagers). Seat offsets go here.
- `protected void positionRider(Entity passenger, Entity.MoveFunction)` in `Entity` line 2457.

## Rendering (client, `net/minecraft/client/renderer/entity/`)

- `MinecartRenderer extends AbstractMinecartRenderer<AbstractMinecart, MinecartRenderState>`; constructor `(EntityRendererProvider.Context, ModelLayerLocation)`.
- `AbstractMinecartRenderer.submit(S state, PoseStack, SubmitNodeCollector, CameraRenderState)` line 37 and `extractRenderState(T entity, S state, float partialTicks)` line 100. New-physics carts use `behavior.getCartLerpYRot/XRot/Position`.
- Registration: `EntityRenderers.register(Registry<EntityRendererProvider<?>>, EntityType, provider)` keyed by entity id into `BuiltInClientRegistries.ENTITY_RENDERER`; vanilla already registers `EntityTypes.MINECART` (line 137). `EntityRenderers.createEntityRenderers(Context)` (line 268) builds the map; replace the minecart entry there with `@ModifyReturnValue` (MixinExtras) so the config fallback can keep vanilla.
- Emissive pass: `RenderTypes.eyes(Identifier texture)` (`client/renderer/rendertype/RenderTypes.java` line 712).

## Riding a living entity (dirt bike)

- `LivingEntity` (line 151): `private void travelRidden(Player controller, Vec3 selfInput)` line 2631, `protected void tickRidden(Player controller, Vec3 riddenInput)` line 2642, `protected Vec3 getRiddenInput(Player controller, Vec3 selfInput)` line 2645, `protected float getRiddenSpeed(Player controller)` line 2649. Travel goes ridden when `getControllingPassenger() instanceof Player` (line 3106).
- `Entity.getControllingPassenger()` line 3635 (returns null by default; override to return the first player passenger).
- Step height: living entities with a player controller already get `max(stepHeight, 1.0)` (line 4013). Attributes `STEP_HEIGHT`, `JUMP_STRENGTH` exist.

## Items and data

- `DataComponents.DYED_COLOR` (`DyedItemColor`), with `DyedItemColor.applyDyes(ItemStack, List<DyeColor>)` and `getOrDefault(ItemStack, int)`.

## Fabric API

- Mod Protocol API (`fabric-mod-protocol-api-v1`): declared in `fabric.mod.json` under `custom` key `fabric:mod_protocol_v1`; value is a version string, or an object with `id`, `name`, `version`, `require`, `require_client`, `require_server` (read from `ModProtocolLocator`). Mismatches show Fabric's own disconnect screen.
- Present modules include `fabric-gametest-api-v1`, `fabric-client-gametest-api-v1`, `fabric-data-generation-api-v1`, `fabric-networking-api-v1`, `fabric-events-interaction-v0`.
