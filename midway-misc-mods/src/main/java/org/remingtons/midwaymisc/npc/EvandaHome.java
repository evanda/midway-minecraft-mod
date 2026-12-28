package org.remingtons.midwaymisc.npc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.config.Configs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Evanda's home: one Evanda in every overworld who is always there. On the first start the server picks a pleasant
 * spot near world spawn (a flower forest, meadow, sunflower plains or cherry grove, next to a bee nest if there is one;
 * otherwise a grassy spot by spawn, with flowers planted around it) and places him there. He strolls a few blocks
 * around it, never despawns, and if he's removed (by /kill or anything else) he comes back there a few seconds later.
 *
 * <p>The home and which Evanda lives there are kept in {@code midway_misc_evanda.json} in the world folder. Operators
 * move the home with {@code /midwaymisc evanda home}, and {@code /midwaymisc set evandaAutoSpawn false} stops all of
 * this. Anyone can ask where he is with {@code /evanda}.
 */
public final class EvandaHome {
	private static final Logger LOG = LoggerFactory.getLogger("midway_misc");
	/** Marks the Evanda who lives at the home, as opposed to ones placed with /midwaymisc evanda. */
	public static final String RESIDENT_TAG = "midway_evanda_resident";
	/** How far he strolls from home. */
	static final int HOME_RADIUS = 5;
	/** How far from spawn to look for a pleasant biome: a short walk. */
	static final int SEARCH_RADIUS = 640;
	/** How long after he's removed he comes back: five seconds. */
	static final int RETURN_TICKS = 100;
	private static final List<net.minecraft.resources.ResourceKey<Biome>> PLEASANT = List.of(Biomes.FLOWER_FOREST,
			Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.CHERRY_GROVE);
	private static final List<Block> FLOWERS = List.of(Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.ALLIUM,
			Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.LILY_OF_THE_VALLEY);

	private static BlockPos home;
	private static UUID resident;
	private static String where = "";
	private static long returnAt = -1;
	private static int missingChecks;
	private static boolean setUpFailed;

	private EvandaHome() {
	}

	/** Game tests run their own Evanda; the home would only get in their way. */
	private static boolean active() {
		return Configs.get().evandaAutoSpawn && !FabricLoader.getInstance().isModLoaded("midway_misc_test");
	}

	private static Path file(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("midway_misc_evanda.json");
	}

	public static void onServerStarted(MinecraftServer server) {
		home = null;
		resident = null;
		where = "";
		returnAt = -1;
		missingChecks = 0;
		setUpFailed = false;
		load(server);
		if (active()) {
			setUp(server.overworld());
		}
	}

	public static void onServerStopped(MinecraftServer server) {
		home = null;
		resident = null;
		returnAt = -1;
	}

	/** Where he lives, or null before the server has picked a home. */
	public static BlockPos home() {
		return home;
	}

	/** What kind of spot the home is, like "a flower forest, by a bee nest". */
	public static String where() {
		return where;
	}

	private static void setUp(ServerLevel level) {
		if (home == null) {
			try {
				pickHome(level);
			} catch (RuntimeException e) {
				LOG.warn("Couldn't pick a home for Evanda", e);
				setUpFailed = true;
				return;
			}
		}
		if (resident == null) {
			placeResident(level);
		}
	}

	public static void tick(MinecraftServer server) {
		if (!active() || setUpFailed) {
			return;
		}
		ServerLevel level = server.overworld();
		if (home == null || resident == null) {
			setUp(level); // just turned on with /midwaymisc set evandaAutoSpawn true
			return;
		}
		long now = level.getGameTime();
		if (returnAt >= 0 && now >= returnAt) {
			returnAt = -1;
			if (level.getEntity(resident) == null) {
				placeResident(level);
			}
		}
		// in case he went missing some other way: look whenever his home's entities are loaded
		if (now % 100 == 0) {
			if (level.areEntitiesLoaded(ChunkPos.containing(home).pack()) && level.getEntity(resident) == null) {
				if (++missingChecks >= 2) {
					missingChecks = 0;
					placeResident(level);
				}
			} else {
				missingChecks = 0;
			}
		}
	}

	/** He was removed: if he was killed or discarded, he comes back home shortly. */
	public static void onUnload(Entity entity, ServerLevel level) {
		if (entity instanceof EvandaEntity && entity.getUUID().equals(resident) && level.dimension() == net.minecraft.world.level.Level.OVERWORLD
				&& entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy() && active()) {
			returnAt = level.getGameTime() + RETURN_TICKS;
		}
	}

	/** An older copy of the resident (from before he came back) is let go when it loads, so there's only ever one. */
	public static void onLoad(Entity entity, ServerLevel level) {
		if (entity instanceof EvandaEntity && entity.entityTags().contains(RESIDENT_TAG) && resident != null
				&& !entity.getUUID().equals(resident)) {
			entity.discard();
		}
	}

	/** Moves his home to this spot and him with it (placing him if he isn't around). */
	public static void moveHome(ServerLevel level, BlockPos pos) {
		home = pos.immutable();
		where = "a spot an operator chose";
		save(level.getServer());
		Entity e = resident == null ? null : level.getEntity(resident);
		if (e instanceof EvandaEntity evanda) {
			evanda.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
			evanda.setHomeTo(home, HOME_RADIUS);
			evanda.getNavigation().stop();
		} else {
			placeResident(level);
		}
	}

	private static void placeResident(ServerLevel level) {
		level.getChunk(home); // loads (or generates) his chunk, so he lands on the ground
		EvandaEntity evanda = ModContent.EVANDA.create(level, EntitySpawnReason.EVENT);
		if (evanda == null) {
			return;
		}
		evanda.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, level.getRandom().nextFloat() * 360F, 0F);
		evanda.setHomeTo(home, HOME_RADIUS);
		evanda.addTag(RESIDENT_TAG);
		resident = evanda.getUUID(); // before he's added, or onLoad would take him for an old copy
		level.addFreshEntity(evanda);
		save(level.getServer());
		LOG.info("Evanda is at his home at {} {} {}", home.getX(), home.getY(), home.getZ());
	}

	// ---- choosing the spot ----

	private static void pickHome(ServerLevel level) {
		BlockPos spawn = level.getRespawnData().globalPos().pos();
		Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(h -> PLEASANT.stream().anyMatch(h::is), spawn, SEARCH_RADIUS, 16, 64);
		if (found != null) {
			BlockPos p = found.getFirst();
			ChunkPos c = ChunkPos.containing(p);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					level.getChunk(c.x() + dx, c.z() + dz);
				}
			}
			String biome = found.getSecond().unwrapKey().map(k -> k.identifier().getPath()).orElse("meadow");
			biome = switch (biome) {
				case "flower_forest" -> "flower forest";
				case "sunflower_plains" -> "sunflower field";
				case "cherry_grove" -> "cherry grove";
				default -> biome.replace('_', ' ');
			};
			Optional<BlockPos> nest = level.getPoiManager().findClosest(t -> t.is(PoiTypes.BEE_NEST) || t.is(PoiTypes.BEEHIVE), p, 40,
					PoiManager.Occupancy.ANY);
			BlockPos ground = groundNear(level, nest.orElse(p), nest.isPresent() ? 6 : 16);
			if (ground != null) {
				home = ground;
				where = "a " + biome + (nest.isPresent() ? ", by a bee nest" : "");
				save(level.getServer());
				LOG.info("Evanda's home: {} {} {}, in {}", home.getX(), home.getY(), home.getZ(), where);
				return;
			}
		}
		// no pleasant biome close by: a bee nest near spawn, or else just spawn, with flowers planted around him either way
		Optional<BlockPos> nest = level.getPoiManager().findClosest(t -> t.is(PoiTypes.BEE_NEST) || t.is(PoiTypes.BEEHIVE), spawn, 96,
				PoiManager.Occupancy.ANY);
		BlockPos ground = nest.map(n -> groundNear(level, n, 6)).orElse(null);
		boolean byNest = ground != null;
		if (ground == null) {
			ground = groundNear(level, spawn, 24);
		}
		if (ground == null) {
			level.getChunk(spawn);
			ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
		}
		home = ground;
		plantFlowers(level, home);
		where = byNest ? "a spot near spawn by a bee nest, with flowers around him" : "a grassy spot near spawn, with flowers around him";
		save(level.getServer());
		LOG.info("Evanda's home: {} {} {}, in {}", home.getX(), home.getY(), home.getZ(), where);
	}

	/** The nearest spot to {@code center} where he can stand on grass or dirt in the open air, or null. */
	private static BlockPos groundNear(ServerLevel level, BlockPos center, int radius) {
		for (int r = 0; r <= radius; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					BlockPos column = center.offset(dx, 0, dz);
					level.getChunk(column);
					BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
					BlockState below = level.getBlockState(top.below());
					if ((below.is(BlockTags.DIRT) || below.is(Blocks.GRASS_BLOCK)) && level.getFluidState(top).isEmpty()
							&& level.getBlockState(top).getCollisionShape(level, top).isEmpty() && level.getBlockState(top.above()).getCollisionShape(level, top.above()).isEmpty()) {
						return top;
					}
				}
			}
		}
		return null;
	}

	private static void plantFlowers(ServerLevel level, BlockPos center) {
		RandomSource random = level.getRandom();
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				if ((dx == 0 && dz == 0) || random.nextInt(3) == 0) {
					continue;
				}
				BlockPos column = center.offset(dx, 0, dz);
				BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
				BlockState flower = FLOWERS.get(random.nextInt(FLOWERS.size())).defaultBlockState();
				if (level.getBlockState(top).isAir() && level.getBlockState(top.below()).is(Blocks.GRASS_BLOCK)
						&& Math.abs(top.getY() - center.getY()) <= 2) {
					level.setBlockAndUpdate(top, flower);
				}
			}
		}
	}

	// ---- the world file ----

	private static void load(MinecraftServer server) {
		Path f = file(server);
		if (!Files.exists(f)) {
			return;
		}
		try {
			JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
			if (o.has("x") && o.has("y") && o.has("z")) {
				home = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
			}
			if (o.has("resident")) {
				resident = UUID.fromString(o.get("resident").getAsString());
			}
			where = o.has("where") ? o.get("where").getAsString() : "";
		} catch (IOException | RuntimeException e) {
			LOG.warn("Couldn't read {}; Evanda's home will be picked again", f, e);
			home = null;
			resident = null;
		}
	}

	private static void save(MinecraftServer server) {
		JsonObject o = new JsonObject();
		if (home != null) {
			o.addProperty("x", home.getX());
			o.addProperty("y", home.getY());
			o.addProperty("z", home.getZ());
			o.addProperty("where", where);
		}
		if (resident != null) {
			o.addProperty("resident", resident.toString());
		}
		try {
			Files.writeString(file(server), o.toString());
		} catch (IOException e) {
			LOG.warn("Couldn't save Evanda's home", e);
		}
	}
}
