package org.remingtons.midwaymisc.test;

import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.race.CourseBuilders;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

public class CourseBuilderGameTests {
	@SuppressWarnings("removal")
	@GameTest(maxTicks = 600, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void roadsterLapsTheRailCircuitOverBothGaps(GameTestHelper h) {
		BlockPos origin = h.absolutePos(new BlockPos(4, TrackBuilder.Y, 4));
		String name = "circuit_" + origin.getX();
		RaceData.Course course = CourseBuilders.railCircuit(h.getLevel(), origin, name);
		h.assertTrue(course.gates.size() == 4, "start gate and three checkpoints");
		course.laps = 1;
		Minecart m = EntityTypes.MINECART.create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		m.snapTo(origin.getX() + 2.5, origin.getY() + 0.1, origin.getZ() + 0.5, 0, 0);
		m.setDeltaMovement(0.5, 0, 0);
		h.getLevel().addFreshEntity(m);
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.startRiding(m);
		AtomicLong time = new AtomicLong(-1);
		RaceManager.LISTENERS.add((player, c, vehicle, ticks) -> {
			if (player == p && c.equals(name)) {
				time.set(ticks);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(time.get() > 0, "the roadster should finish a lap, jumping both missing rails");
			p.stopRiding();
			h.getLevel().getServer().getPlayerList().remove(p);
		});
	}

	@GameTest(maxTicks = 40, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void bikeParkIsBuiltAndLinked(GameTestHelper h) {
		BlockPos origin = h.absolutePos(new BlockPos(0, TrackBuilder.Y, 0));
		String name = "park_" + origin.getX();
		RaceData.Course course = CourseBuilders.bikePark(h.getLevel(), origin, name);
		h.assertTrue(course.gates.size() == 4, "start gate and three checkpoints");
		h.assertTrue(course.vehicles == RaceData.Vehicles.BIKE, "bike only");
		int ramps = 0;
		for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(CourseBuilders.PARK_LENGTH, 1, CourseBuilders.PARK_WIDTH))) {
			if (h.getLevel().getBlockState(pos).is(ModContent.JUMP_RAMP)) {
				ramps++;
			}
		}
		h.assertTrue(ramps == 9, "three jump ramps, three wide, found " + ramps);
		BlockPos board = origin.offset(24, 0, (CourseBuilders.PARK_WIDTH - 1) / 2);
		h.assertTrue(h.getLevel().getBlockEntity(board) instanceof LeaderboardBlockEntity be && be.course().equals(name),
				"the board shows the park");
		h.assertTrue(h.getLevel().getBlockState(BlockPos.containing(new Vec3(course.cx, course.cy, course.cz))).is(ModContent.RACE_CONTROLLER),
				"controller placed");
		h.succeed();
	}
}
