package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;

/** Screenshots of dirt bikes in three colors, then a real ride: hold W and check the top speed and the hop. */
public class DirtBikeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("summon midway_misc:dirt_bike 0.5 -60 0.5 {Rotation:[90f,0f]}");
			sp.getServer().runCommand("summon midway_misc:dirt_bike 0.5 -60 3.0 {Rotation:[90f,0f],Color:3949738}");
			sp.getServer().runCommand("summon midway_misc:dirt_bike 0.5 -60 5.5 {Rotation:[90f,0f],Color:16701501}");
			sp.getServer().runCommand("tp @a 4.5 -58.6 7.5 125 22");
			sp.getConnection().waitForChunksRender();
			if (!context.computeOnClient(mc -> mc.gui.hud.isHidden())) {
				context.getInput().pressKey(o -> o.keyToggleGui);
			}
			context.waitTicks(20);
			context.takeScreenshot("bikes_three_colors");
			sp.getServer().runCommand("tp @a -2.5 -59.0 1.8 -110 8");
			context.waitTicks(5);
			context.takeScreenshot("bike_side");

			// ride: a long flat run east, away from the parked bikes
			sp.getServer().runCommand("summon midway_misc:dirt_bike 0.5 -60 30.5 {Rotation:[-90f,0f],Tags:[\"ride\"]}");
			sp.getServer().runCommand("tp @a 0.5 -60 29.5 -90 0");
			context.waitTicks(5);
			sp.getServer().runCommand("ride @p mount @e[tag=ride,limit=1]");
			context.waitTicks(5);
			boolean riding = context.computeOnClient(mc -> mc.player.getVehicle() instanceof DirtBikeEntity);
			if (!riding) {
				throw new AssertionError("player should be on the bike");
			}
			context.getInput().holdKey(o -> o.keyUp);
			double peak = 0;
			double[] last = context.computeOnClient(mc -> new double[] {mc.player.getVehicle().getX(), mc.player.getVehicle().getZ()});
			for (int i = 0; i < 70; i++) {
				context.waitTick();
				double[] now = context.computeOnClient(mc -> new double[] {mc.player.getVehicle().getX(), mc.player.getVehicle().getZ()});
				double bps = Math.hypot(now[0] - last[0], now[1] - last[1]) * 20.0;
				peak = Math.max(peak, bps);
				if (i % 10 == 0) {
					float yaw = context.computeOnClient(mc -> mc.player.getVehicle().getYRot());
					System.out.printf("[bike] t=%d speed=%.2f yaw=%.1f%n", i, bps, yaw);
				}
				last = now;
			}
			// lean into a left turn, seen from behind
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			context.getInput().holdKey(o -> o.keyLeft);
			context.waitTicks(6);
			context.takeScreenshot("bike_riding_turn");
			context.getInput().releaseKey(o -> o.keyLeft);
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			if (peak < 14.5 || peak > 17.0) {
				throw new AssertionError("bike top speed " + peak + " blocks/s, want about 16");
			}
			// hop while riding
			double groundY = context.computeOnClient(mc -> mc.player.getVehicle().getY());
			context.getInput().holdKey(o -> o.keyJump);
			double top = groundY;
			for (int i = 0; i < 20; i++) {
				context.waitTick();
				top = Math.max(top, context.computeOnClient(mc -> mc.player.getVehicle().getY()));
			}
			context.getInput().releaseKey(o -> o.keyJump);
			context.getInput().releaseKey(o -> o.keyUp);
			if (top - groundY < 1.2) {
				throw new AssertionError("hop rose only " + (top - groundY) + " blocks, want about 1.5");
			}
			Entity bike = context.computeOnClient(mc -> mc.player.getVehicle());
			System.out.printf("[bike] peak %.2f blocks/s, hop %.2f blocks, color %06x%n", peak, top - groundY, ((DirtBikeEntity) bike).getColor());
		}
	}
}
