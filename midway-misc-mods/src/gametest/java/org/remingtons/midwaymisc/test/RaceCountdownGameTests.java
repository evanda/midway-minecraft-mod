package org.remingtons.midwaymisc.test;

import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/** Group countdowns: GO in any dimension, and racers who leave stop counting. */
public class RaceCountdownGameTests {
	private static final String AREA = "midway_misc_test:track_area";

	/** A course (data only) whose start gate faces east at {@code gate}; riders wait just behind it. */
	private static void course(ServerLevel level, String name, BlockPos gate) {
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = level.dimension().identifier().toString();
		c.cx = gate.getX();
		c.cy = gate.getY() - 1;
		c.cz = gate.getZ() + 4;
		c.gates.add(new RaceData.Gate(gate.getX(), gate.getY(), gate.getZ(), "east"));
		c.gates.add(new RaceData.Gate(gate.getX() + 10, gate.getY(), gate.getZ(), "east"));
		RaceData.get(level.getServer()).courses.put(name, c);
	}

	/** A mock player sitting in a still cart on a stone block at {@code pos} in {@code level}. */
	@SuppressWarnings("removal")
	private static ServerPlayer riderAt(GameTestHelper h, ServerLevel level, BlockPos pos) {
		level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
		Minecart cart = EntityTypes.MINECART.create(level, EntitySpawnReason.COMMAND);
		cart.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		level.addFreshEntity(cart);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		if (level != h.getLevel()) {
			p.teleportTo(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, Set.of(), 0, 0, false);
		}
		h.assertTrue(p.startRiding(cart, false, true), "the rider gets in");
		return p;
	}

	private static void leave(GameTestHelper h, ServerPlayer p) {
		p.stopRiding();
		h.getLevel().getServer().getPlayerList().remove(p);
	}

	@GameTest(maxTicks = 200, structure = AREA, padding = 8, skyAccess = true)
	public void racerWhoLeavesStopsCounting(GameTestHelper h) {
		BlockPos gate = h.absolutePos(new BlockPos(40, TrackBuilder.Y + 1, 10));
		String name = "leave_" + gate.getX();
		course(h.getLevel(), name, gate);
		ServerPlayer stays = riderAt(h, h.getLevel(), gate.offset(-2, -1, -1));
		ServerPlayer goes = riderAt(h, h.getLevel(), gate.offset(-2, -1, 1));
		RaceManager.startCountdown(h.getLevel(), name, stays);
		h.runAfterDelay(70, () -> {
			h.assertTrue(RaceManager.hasRun(stays.getUUID()) && RaceManager.hasRun(goes.getUUID()), "both racers start on GO");
			h.getLevel().getServer().getPlayerList().remove(goes);
			h.runAfterDelay(25, () -> {
				h.assertFalse(RaceManager.hasRun(goes.getUUID()), "a racer who left should no longer count as a rival");
				h.assertTrue(RaceManager.hasRun(stays.getUUID()), "the racer who stayed keeps going");
				leave(h, stays);
				RaceData.get(h.getLevel().getServer()).courses.remove(name);
				h.succeed();
			});
		});
	}

	@GameTest(maxTicks = 200, structure = AREA, padding = 8, skyAccess = true)
	public void countdownInTheNetherSaysGo(GameTestHelper h) {
		ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
		if (nether == null) {
			System.out.println("[RaceCountdownGameTests] the test server has no Nether; skipping countdownInTheNetherSaysGo");
			h.succeed();
			return;
		}
		// far above the Nether's roof, one spot per test position
		BlockPos gate = new BlockPos(h.absolutePos(BlockPos.ZERO).getX(), 200, 8);
		nether.setChunkForced(gate.getX() >> 4, gate.getZ() >> 4, true);
		String name = "nether_" + gate.getX();
		course(nether, name, gate);
		ServerPlayer p = riderAt(h, nether, gate.offset(-2, -1, 0));
		h.assertTrue(p.level() == nether && p.getVehicle() != null, "the racer sits in a cart in the Nether");
		RaceManager.startCountdown(nether, name, p);
		h.runAfterDelay(30, () -> h.assertFalse(RaceManager.hasRun(p.getUUID()), "no run before GO"));
		h.runAfterDelay(75, () -> {
			h.assertTrue(RaceManager.hasRun(p.getUUID()), "GO should start the run in the Nether too");
			leave(h, p);
			nether.setChunkForced(gate.getX() >> 4, gate.getZ() >> 4, false);
			RaceData.get(h.getLevel().getServer()).courses.remove(name);
			h.succeed();
		});
	}

	@GameTest(maxTicks = 200, structure = AREA, padding = 8, skyAccess = true)
	public void countdownForACourseInAnotherDimensionStartsNobody(GameTestHelper h) {
		ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
		if (nether == null) {
			System.out.println("[RaceCountdownGameTests] the test server has no Nether; skipping countdownForACourseInAnotherDimensionStartsNobody");
			h.succeed();
			return;
		}
		// the course lives in the Nether; a rider sits at the same numbers here
		BlockPos gate = h.absolutePos(new BlockPos(40, TrackBuilder.Y + 1, 10));
		String name = "elsewhere_" + gate.getX();
		course(nether, name, gate);
		ServerPlayer p = riderAt(h, h.getLevel(), gate.offset(-2, -1, 0));
		RaceManager.startCountdown(h.getLevel(), name, p);
		h.runAfterDelay(75, () -> {
			h.assertFalse(RaceManager.hasRun(p.getUUID()), "a countdown for a course in another dimension should start nobody here");
			leave(h, p);
			RaceData.get(h.getLevel().getServer()).courses.remove(name);
			h.succeed();
		});
	}

	@GameTest(maxTicks = 200, structure = AREA, padding = 8, skyAccess = true)
	public void renamingACourseKeepsItsRunsGoing(GameTestHelper h) {
		BlockPos gate = h.absolutePos(new BlockPos(40, TrackBuilder.Y + 1, 10));
		String name = "before_" + gate.getX();
		String renamed = "after_" + gate.getX();
		course(h.getLevel(), name, gate);
		ServerPlayer p = riderAt(h, h.getLevel(), gate.offset(-2, -1, 0));
		RaceManager.startCountdown(h.getLevel(), name, p);
		h.runAfterDelay(70, () -> {
			h.assertTrue(RaceManager.hasRun(p.getUUID()), "the racer starts on GO");
			h.getLevel().getServer().getCommands().performPrefixedCommand(
					h.getLevel().getServer().createCommandSourceStack(h.getLevel()).withSuppressedOutput(),
					"race rename " + name + " " + renamed);
			h.assertTrue(RaceData.get(h.getLevel().getServer()).courses.containsKey(renamed), "the course is renamed");
			h.runAfterDelay(10, () -> {
				h.assertTrue(RaceManager.hasRun(p.getUUID()), "renaming the course shouldn't cancel a run on it");
				leave(h, p);
				RaceData.get(h.getLevel().getServer()).courses.remove(renamed);
				h.succeed();
			});
		});
	}
}
