package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

public class CartGameTests {
	static Minecart cart(GameTestHelper h, double x, double z, double vx, double vz) {
		Minecart m = h.spawn(EntityTypes.MINECART, new Vec3(x + 0.5, TrackBuilder.Y + 0.1, z + 0.5));
		m.setDeltaMovement(vx, 0, vz);
		return m;
	}

	/** A cart with a rider, as players use them (ridden carts lose less speed per tick than empty ones). */
	static Minecart riddenCart(GameTestHelper h, double x, double z, double vx, double vz) {
		Minecart m = cart(h, x, z, vx, vz);
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.startRiding(m);
		return m;
	}

	static void trace(GameTestHelper h, Minecart m, String name) {
		h.onEachTick(() -> {
			if (h.getTick() % 10 == 0) {
				var rel = h.relativeVec(m.position());
				System.out.printf("[trace %s] t=%d pos=(%.2f, %.2f, %.2f) speed=%.2f bps rails=%s%n", name, h.getTick(), rel.x, rel.y, rel.z,
						m.getDeltaMovement().horizontalDistance() * 20, m.isOnRails());
			}
		});
	}

	@GameTest(maxTicks = 200, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void usesNewPhysicsWithoutTheExperiment(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 4, 0, 0);
		TrackBuilder.eastWest(h, 0, 4, 0, 0);
		Minecart m = cart(h, 1, 0, 0, 0);
		h.assertTrue(m.getBehavior() instanceof NewMinecartBehavior, "cart should use the newer physics");
		h.succeed();
	}

	@GameTest(maxTicks = 200, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void reachesTopSpeed(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 80, 0, 0);
		TrackBuilder.eastWest(h, 0, 80, 0, 4);
		Minecart m = riddenCart(h, 1, 0, 0.5, 0);
		trace(h, m, "top");
		double[] peak = {0};
		h.onEachTick(() -> peak[0] = Math.max(peak[0], m.getDeltaMovement().horizontalDistance()));
		h.succeedWhen(() -> {
			double bps = peak[0] * 20.0;
			h.assertTrue(bps >= 22.0, "peak speed " + bps + " blocks/s, want at least 22");
			h.assertTrue(bps <= 24.5, "peak speed " + bps + " blocks/s, want at most 24.5");
		});
	}

	@GameTest(maxTicks = 200, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void curveAtSpeed(GameTestHelper h) {
		// 40 blocks east, a curve at x=40 turning south, then 20 blocks south
		TrackBuilder.floor(h, 0, 41, 0, 22);
		TrackBuilder.eastWest(h, 0, 39, 0, 4);
		TrackBuilder.rail(h, 40, 0, RailShape.SOUTH_WEST);
		for (int z = 1; z <= 20; z++) {
			TrackBuilder.rail(h, 40, z, RailShape.NORTH_SOUTH);
		}
		Minecart m = riddenCart(h, 1, 0, 0.5, 0);
		trace(h, m, "curve");
		double[] onCurvePeak = {0};
		h.onEachTick(() -> {
			if (m.getBlockX() == h.absolutePos(new net.minecraft.core.BlockPos(40, 0, 0)).getX()
					&& m.getBlockZ() == h.absolutePos(new net.minecraft.core.BlockPos(40, 0, 0)).getZ()) {
				onCurvePeak[0] = Math.max(onCurvePeak[0], m.getDeltaMovement().horizontalDistance());
			}
		});
		h.succeedWhen(() -> {
			int southLeg = m.getBlockZ() - h.absolutePos(new net.minecraft.core.BlockPos(40, 0, 0)).getZ();
			h.assertTrue(southLeg >= 10, "cart should be well down the south leg, is at +" + southLeg);
			h.assertTrue(m.isOnRails(), "cart should still be on rails");
			h.assertTrue(onCurvePeak[0] * 20.0 <= 17.0, "curve speed " + onCurvePeak[0] * 20.0 + " should be capped near 16");
		});
	}
}
