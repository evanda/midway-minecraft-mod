package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

public class GapGameTests {
	private static final String AREA = "midway_misc_test:track_area";

	private static Vec3 rel(GameTestHelper h, Minecart m) {
		return h.relativeVec(m.position());
	}

	/** Track with powered rails to build speed, then a test section starting at x = 30. */
	private static Minecart runUp(GameTestHelper h, int z) {
		TrackBuilder.floor(h, 0, 95, z, z);
		TrackBuilder.eastWest(h, 0, 29, z, 4);
		return CartGameTests.riddenCart(h, 1, z, 0.5, 0);
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void crossesSingleGap(GameTestHelper h) {
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 49, 2, 0);
		h.setBlock(40, TrackBuilder.Y, 2, Blocks.AIR);
		double[] before = {0};
		h.onEachTick(() -> {
			if (rel(h, m).x < 39 && rel(h, m).x > 37) {
				before[0] = m.getDeltaMovement().horizontalDistance();
			}
		});
		h.succeedWhen(() -> {
			Vec3 p = rel(h, m);
			h.assertTrue(p.x >= 44, "cart should be 4 blocks past the gap, is at x=" + p.x);
			h.assertTrue(m.isOnRails(), "cart should be back on rails");
			double after = m.getDeltaMovement().horizontalDistance();
			h.assertTrue(after >= before[0] * 0.9, "speed loss over the gap should be under 10%: " + before[0] * 20 + " -> " + after * 20);
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void refusesDoubleGap(GameTestHelper h) {
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 49, 2, 0);
		h.setBlock(40, TrackBuilder.Y, 2, Blocks.AIR);
		h.setBlock(41, TrackBuilder.Y, 2, Blocks.AIR);
		h.runAtTickTime(120, () -> {
			Vec3 p = rel(h, m);
			boolean onFarRail = p.x >= 42 && m.isOnRails();
			h.assertTrue(!onFarRail, "cart should not reach the far rail over two missing rails (x=" + p.x + ")");
			h.succeed();
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void endOfTrackNoFlight(GameTestHelper h) {
		// floor continues, rails stop at x = 39; a wall-free open run
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 39, 2, 0);
		h.runAtTickTime(150, () -> {
			Vec3 p = rel(h, m);
			h.assertTrue(m.isOnRails() || p.x < 39.5 + 2.5 + 40, "sanity");
			h.succeed();
		});
		h.onEachTick(() -> {
			// while airborne the cart must never be lifted: height stays at or below the rail height
			Vec3 p = rel(h, m);
			if (p.y > TrackBuilder.Y + 0.6) {
				h.fail("cart flew up to y=" + p.y);
			}
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void gapIntoCurve(GameTestHelper h) {
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 39, 2, 0);
		// gap at x=40, curve at x=41 opening west and south, then south
		TrackBuilder.floor(h, 41, 41, 2, 20);
		for (int z = 3; z <= 20; z++) {
			TrackBuilder.rail(h, 41, z, RailShape.NORTH_SOUTH);
		}
		TrackBuilder.rail(h, 41, 2, RailShape.SOUTH_WEST);
		h.succeedWhen(() -> {
			Vec3 p = rel(h, m);
			h.assertTrue(p.z >= 8, "cart should turn south after the gap, z=" + p.z);
			h.assertTrue(m.isOnRails(), "cart should be on rails");
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void gapIntoWrongCurve(GameTestHelper h) {
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 39, 2, 0);
		TrackBuilder.floor(h, 41, 41, 2, 20);
		for (int z = 3; z <= 20; z++) {
			TrackBuilder.rail(h, 41, z, RailShape.NORTH_SOUTH);
		}
		TrackBuilder.rail(h, 41, 2, RailShape.SOUTH_EAST); // opens east and south: no west opening
		h.runAtTickTime(150, () -> {
			Vec3 p = rel(h, m);
			h.assertTrue(p.z < 6, "cart should not have been bridged onto the wrong-way curve (z=" + p.z + ")");
			h.succeed();
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void gapDownOneLevel(GameTestHelper h) {
		Minecart m = runUp(h, 2);
		TrackBuilder.eastWest(h, 30, 39, 2, 0);
		// gap at x=40, next rail one lower at x=41 (on a floor at y=0)
		for (int x = 41; x <= 60; x++) {
			h.setBlock(x, TrackBuilder.Y - 1, 2, Blocks.AIR);
			h.setBlock(x, TrackBuilder.Y - 2, 2, Blocks.STONE);
			TrackBuilder.railAt(h, x, TrackBuilder.Y - 1, 2, RailShape.EAST_WEST);
		}
		h.succeedWhen(() -> {
			Vec3 p = rel(h, m);
			h.assertTrue(p.x >= 46, "cart should continue on the lower track, x=" + p.x);
			h.assertTrue(m.isOnRails(), "cart should be on rails");
			h.assertTrue(p.y < TrackBuilder.Y, "cart should be on the lower level, y=" + p.y);
		});
	}

	@GameTest(structure = AREA, padding = 8, skyAccess = true, maxTicks = 200)
	public void gapAtSlopeTop(GameTestHelper h) {
		Minecart m = runUp(h, 2);

		TrackBuilder.eastWest(h, 30, 38, 2, 0);
		// slope at x=39 rising east to y+1; gap at x=40 (y+1); flat rail at x=41.. on y+1
		for (int x = 40; x <= 60; x++) {
			h.setBlock(x, TrackBuilder.Y, 2, Blocks.STONE);
		}
		TrackBuilder.rail(h, 39, 2, RailShape.ASCENDING_EAST);
		for (int x = 41; x <= 60; x++) {
			TrackBuilder.railAt(h, x, TrackBuilder.Y + 1, 2, RailShape.EAST_WEST);
		}
		h.succeedWhen(() -> {
			Vec3 p = rel(h, m);
			h.assertTrue(p.x >= 46, "cart should continue on the upper track, x=" + p.x);
			h.assertTrue(m.isOnRails(), "cart should be on rails");
		});
	}
}
