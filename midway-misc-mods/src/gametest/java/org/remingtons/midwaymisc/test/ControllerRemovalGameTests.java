package org.remingtons.midwaymisc.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.race.CourseBuilders;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/** A course goes with its controller, however the controller is removed, and takes its times and board links along. */
public class ControllerRemovalGameTests {
	private static final String AREA = "midway_misc_test:track_area";

	/** A controller with a course on it, one saved time, and a linked leaderboard {@code boardEast} blocks east. */
	private static RaceData.Course timedCourse(GameTestHelper h, String name, BlockPos rel, int boardEast) {
		BlockPos ctl = h.absolutePos(rel);
		h.getLevel().setBlock(ctl, ModContent.RACE_CONTROLLER.defaultBlockState(), Block.UPDATE_ALL);
		RaceData data = RaceData.get(h.getLevel().getServer());
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = h.getLevel().dimension().identifier().toString();
		c.cx = ctl.getX();
		c.cy = ctl.getY();
		c.cz = ctl.getZ();
		data.courses.put(name, c);
		data.record(name, RaceManager.ROADSTER, "00000000-0000-0000-0000-000000000001", "Racer", 400);
		BlockPos boardPos = ctl.east(boardEast);
		h.getLevel().setBlock(boardPos, ModContent.LEADERBOARD.defaultBlockState().setValue(LeaderboardBlock.FACING, Direction.NORTH),
				Block.UPDATE_ALL);
		if (h.getLevel().getBlockEntity(boardPos) instanceof LeaderboardBlockEntity board) {
			RaceManager.linkBoard(h.getLevel(), board, c);
		}
		h.assertTrue(data.top(name, 10).size() == 1, "the time was saved");
		return c;
	}

	private static void assertGone(GameTestHelper h, String name, BlockPos rel, int boardEast) {
		RaceData data = RaceData.get(h.getLevel().getServer());
		h.assertFalse(data.courses.containsKey(name), "the course should go with its controller");
		h.assertTrue(data.top(name, 10).isEmpty(), "the course's times should go too");
		BlockPos boardPos = h.absolutePos(rel).east(boardEast);
		h.assertTrue(h.getLevel().getBlockEntity(boardPos) instanceof LeaderboardBlockEntity board
				&& board.course().isEmpty() && board.lines().isEmpty(), "the linked board should go blank");
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void setblockRemovesTheCourse(GameTestHelper h) {
		BlockPos rel = new BlockPos(10, TrackBuilder.Y, 10);
		String name = "setblock_" + h.absolutePos(BlockPos.ZERO).getX();
		timedCourse(h, name, rel, 2);
		BlockPos ctl = h.absolutePos(rel);
		h.getLevel().getServer().getCommands().performPrefixedCommand(
				h.getLevel().getServer().createCommandSourceStack(h.getLevel()).withSuppressedOutput(),
				"setblock " + ctl.getX() + " " + ctl.getY() + " " + ctl.getZ() + " minecraft:air");
		h.assertTrue(h.getLevel().getBlockState(ctl).isAir(), "/setblock should have removed the controller");
		assertGone(h, name, rel, 2);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void explosionRemovesTheCourse(GameTestHelper h) {
		BlockPos rel = new BlockPos(30, TrackBuilder.Y, 10);
		String name = "boom_" + h.absolutePos(BlockPos.ZERO).getX();
		// the board stands beyond a TNT blast's reach (about 7 blocks), so it is still there to check
		timedCourse(h, name, rel, 12);
		BlockPos ctl = h.absolutePos(rel);
		// power 4, like TNT: even the weakest ray clears the controller's blast resistance of 6 at the center
		h.getLevel().explode(null, ctl.getX() + 0.5, ctl.getY() + 0.5, ctl.getZ() + 0.5, 4.0F, Level.ExplosionInteraction.TNT);
		h.assertFalse(h.getLevel().getBlockState(ctl).is(ModContent.RACE_CONTROLLER), "the blast should have destroyed the controller");
		assertGone(h, name, rel, 12);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void reusedNameStartsWithAnEmptyBoard(GameTestHelper h) {
		BlockPos rel = new BlockPos(50, TrackBuilder.Y, 10);
		String name = "reuse_" + h.absolutePos(BlockPos.ZERO).getX();
		timedCourse(h, name, rel, 2);
		h.getLevel().destroyBlock(h.absolutePos(rel), false);
		RaceData data = RaceData.get(h.getLevel().getServer());
		h.assertFalse(data.courses.containsKey(name), "breaking the controller removes the course");
		RaceData.Course again = new RaceData.Course();
		again.name = name;
		again.dimension = h.getLevel().dimension().identifier().toString();
		data.courses.put(name, again);
		h.assertTrue(data.top(name, 10).isEmpty(), "a new course with the old name starts with an empty leaderboard");
		h.assertTrue(RaceManager.boardLines(data, name).equals(List.of(name)), "its board shows only the name");
		data.courses.remove(name);
		h.succeed();
	}

	@GameTest(maxTicks = 40, structure = AREA, padding = 8, skyAccess = true)
	public void placingOverACourseReplacesIt(GameTestHelper h) {
		BlockPos origin = h.absolutePos(new BlockPos(2, TrackBuilder.Y, 2));
		String name = "replace_" + origin.getX();
		RaceData.Course first = CourseBuilders.railCircuit(h.getLevel(), origin, name);
		RaceData data = RaceData.get(h.getLevel().getServer());
		data.record(name, RaceManager.ROADSTER, "00000000-0000-0000-0000-000000000002", "Racer", 500);
		RaceData.Course second = CourseBuilders.railCircuit(h.getLevel(), origin, name);
		h.assertTrue(second != first && data.courses.get(name) == second, "the rebuilt course replaces the old one");
		h.assertTrue(data.courses.values().stream().filter(c -> c.cx == second.cx && c.cy == second.cy && c.cz == second.cz).count() == 1,
				"only one course is left on the controller");
		h.assertTrue(data.top(name, 10).isEmpty(), "the rebuilt course starts with an empty leaderboard");
		h.succeed();
	}
}
