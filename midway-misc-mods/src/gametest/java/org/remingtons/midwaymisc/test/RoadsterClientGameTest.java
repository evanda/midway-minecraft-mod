package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import org.remingtons.midwaymisc.client.greet.HeadlightClientState;

/** Screenshots of the roadster for a person to look at (closed lights by day, raised lights at night). */
public class RoadsterClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("fill -4 -61 -2 4 -61 2 minecraft:stone");
			sp.getServer().runCommand("fill -4 -60 0 4 -60 0 minecraft:rail[shape=east_west]");
			sp.getServer().runCommand("summon minecraft:minecart 0.5 -60 0.5");
			// two riders facing east, to check both seats and that the car sits along its rail
			for (int i = 0; i < 2; i++) {
				sp.getServer().runCommand("summon minecraft:villager 0.5 -59 0.5 {NoAI:1b,Rotation:[-90f,0f],Tags:[\"rider" + i + "\"]}");
				sp.getServer().runCommand("ride @e[type=villager,tag=rider" + i + ",limit=1] mount @e[type=minecart,limit=1]");
			}
			sp.getServer().runCommand("tp @a 1.5 -58.6 3.2 160 28");
			context.getInput().pressKey(o -> o.keyToggleGui);
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			context.takeScreenshot("roadster_day");

			sp.getServer().runCommand("tp @a 3.6 -59.2 1.8 113 12");
			context.waitTicks(10);
			context.takeScreenshot("roadster_front");

			sp.getServer().runCommand("time set midnight");
			context.waitTicks(5);
			context.runOnClient(mc -> {
				for (Entity e : mc.level.entitiesForRendering()) {
					if (e instanceof Minecart) {
						HeadlightClientState.start(e.getId(), mc.level.getGameTime() - 7);
					}
				}
			});
			context.waitTick();
			context.takeScreenshot("roadster_night_flash");
		}
	}
}
