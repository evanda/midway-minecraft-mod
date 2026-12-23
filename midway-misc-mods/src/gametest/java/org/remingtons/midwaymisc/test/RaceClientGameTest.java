package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/** Screenshot of the race blocks: gates, controller, jump ramps and a leaderboard showing times. */
public class RaceClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("setblock 0 -60 0 midway_misc:start_finish_gate[facing=east]");
			sp.getServer().runCommand("setblock 8 -60 0 midway_misc:checkpoint_gate[facing=east]");
			sp.getServer().runCommand("setblock 4 -60 -3 midway_misc:race_controller");
			sp.getServer().runCommand("setblock 4 -60 2 midway_misc:jump_ramp[facing=east]");
			sp.getServer().runCommand("setblock 5 -60 2 midway_misc:jump_ramp[facing=east]");
			sp.getServer().runCommand("fill -2 -60 -6 6 -57 -6 minecraft:stone_bricks");
			sp.getServer().runCommand("setblock 2 -59 -5 midway_misc:leaderboard[facing=south]");
			sp.getServer().runCommand("summon midway_misc:dirt_bike -3.5 -60 0.5 {Rotation:[-90f,0f],Color:3949738}");
			sp.getServer().runOnServer(server -> {
				RaceData data = RaceData.get(server);
				RaceData.Course c = new RaceData.Course();
				c.name = "back_forty";
				c.dimension = server.overworld().dimension().identifier().toString();
				c.cx = 4;
				c.cy = -60;
				c.cz = -3;
				c.gates.add(new RaceData.Gate(0, -60, 0, "east"));
				c.gates.add(new RaceData.Gate(8, -60, 0, "east"));
				data.courses.put(c.name, c);
				data.record(c.name, "bike", "a", "Rider_One", 1234);
				data.record(c.name, "roadster", "b", "Rider_Two", 1388);
				data.record(c.name, "bike", "c", "Rider_Three", 1502);
				if (server.overworld().getBlockEntity(new BlockPos(2, -59, -5)) instanceof LeaderboardBlockEntity board) {
					RaceManager.linkBoard(server.overworld(), board, c);
				}
			});
			sp.getServer().runCommand("tp @a 4.5 -58.3 6.5 180 14");
			sp.getConnection().waitForChunksRender();
			if (!context.computeOnClient(mc -> mc.gui.hud.isHidden())) {
				context.getInput().pressKey(o -> o.keyToggleGui);
			}
			context.waitTicks(20);
			context.takeScreenshot("race_blocks");
			sp.getServer().runCommand("tp @a 2.5 -58.4 -1.2 180 0");
			context.waitTicks(5);
			context.takeScreenshot("leaderboard");

			sp.getServer().runOnServer(server -> {
				org.remingtons.midwaymisc.race.CourseBuilders.bikePark(server.overworld(), new BlockPos(20, -60, 20), "bike_park");
				org.remingtons.midwaymisc.race.CourseBuilders.railCircuit(server.overworld(), new BlockPos(20, -60, 60), "rail_circuit");
			});
			sp.getServer().runCommand("tp @a 44 -30 6 0 50");
			sp.getConnection().waitForChunksRender();
			context.waitTicks(10);
			context.takeScreenshot("bike_park");
			sp.getServer().runCommand("tp @a 40 -40 50 0 55");
			context.waitTicks(10);
			context.takeScreenshot("rail_circuit");
		}
	}
}
