package org.remingtons.midwaymisc.race;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.block.GateBlock;
import org.remingtons.midwaymisc.block.JumpRampBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;

/**
 * Ready-made courses, built in code at a spot an operator picks (/race place). The origin is the north-west corner
 * at ground level: everything is built toward +X (east) and +Z (south), with the floor one block below the origin.
 */
public final class CourseBuilders {
	public static final int CIRCUIT_LENGTH = 40;
	public static final int CIRCUIT_WIDTH = 12;
	public static final int PARK_LENGTH = 48;
	public static final int PARK_WIDTH = 32;
	private static final int RAIL_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private CourseBuilders() {
	}

	/**
	 * The two corners of the box a ready-made course clears and builds in. Courses whose controllers are inside it are
	 * removed before building, since clearing the box doesn't run the controller's removal hook.
	 */
	public static BlockPos[] area(BlockPos origin, boolean bikePark) {
		return bikePark
				? new BlockPos[] {origin.offset(0, -1, 0), origin.offset(PARK_LENGTH - 1, 5, PARK_WIDTH - 1)}
				: new BlockPos[] {origin.offset(-2, -1, -2), origin.offset(CIRCUIT_LENGTH + 2, 4, CIRCUIT_WIDTH + 2)};
	}

	/** Where a ready-made course built at this origin puts its Race Controller. */
	public static BlockPos controller(BlockPos origin, boolean bikePark) {
		return bikePark ? origin.offset(20, 0, (PARK_WIDTH - 1) / 2) : origin.offset(18, 0, CIRCUIT_WIDTH / 2);
	}

	// ---- rail circuit ----

	/**
	 * A 41 x 13 loop of rail with powered rails, two single missing rails for the roadster to jump, a start gate
	 * and three checkpoints. Returns the new course (roadster only, 3 laps). Rebuilding a course of the same name with
	 * its controller in the same spot keeps its best times, board links and owner.
	 */
	public static RaceData.Course railCircuit(ServerLevel level, BlockPos origin, String name) {
		int len = CIRCUIT_LENGTH;
		int w = CIRCUIT_WIDTH;
		BlockPos[] area = area(origin, false);
		BlockPos controller = controller(origin, false);
		RaceManager.Kept kept = RaceManager.keepable(level, name, controller);
		RaceManager.removeCoursesIn(level, area[0], area[1]);
		fill(level, origin.offset(-2, 0, -2), origin.offset(len + 2, 4, w + 2), Blocks.AIR.defaultBlockState());
		fill(level, origin.offset(-2, -1, -2), origin.offset(len + 2, -1, w + 2), Blocks.STONE.defaultBlockState());
		for (int x = 1; x < len; x++) {
			for (int z : new int[] {0, w}) {
				boolean gap = (z == 0 && x == 14) || (z == w && x == 26);
				if (gap) {
					continue;
				}
				boolean powered = x % 4 == 2 && Math.abs(x - 14) > 2 && Math.abs(x - 26) > 2;
				rail(level, origin.offset(x, 0, z), RailShape.EAST_WEST, powered);
			}
		}
		for (int z = 1; z < w; z++) {
			rail(level, origin.offset(0, 0, z), RailShape.NORTH_SOUTH, z % 4 == 2);
			rail(level, origin.offset(len, 0, z), RailShape.NORTH_SOUTH, z % 4 == 2);
		}
		rail(level, origin.offset(len, 0, 0), RailShape.SOUTH_WEST, false);
		rail(level, origin.offset(len, 0, w), RailShape.NORTH_WEST, false);
		rail(level, origin.offset(0, 0, w), RailShape.NORTH_EAST, false);
		rail(level, origin.offset(0, 0, 0), RailShape.SOUTH_EAST, false);

		List<RaceData.Gate> gates = List.of(
				gate(level, origin.offset(6, 1, 0), Direction.EAST, true),
				gate(level, origin.offset(len, 1, w / 2), Direction.SOUTH, false),
				gate(level, origin.offset(20, 1, w), Direction.WEST, false),
				gate(level, origin.offset(0, 1, w / 2), Direction.NORTH, false));
		level.setBlock(controller, ModContent.RACE_CONTROLLER.defaultBlockState(), Block.UPDATE_ALL);
		RaceData.Course course = register(level, name, controller, gates, 3, RaceData.Vehicles.ROADSTER);
		board(level, origin.offset(22, 0, w / 2), course);
		RaceManager.restore(level.getServer(), course, kept);
		return course;
	}

	// ---- bike park ----

	/**
	 * A 48 x 32 dirt trail loop with rollers, berms and a jump line of three Jump Ramps, a start gate and three
	 * checkpoints. Returns the new course (dirt bike only, 2 laps). Rebuilding a course of the same name with its
	 * controller in the same spot keeps its best times, board links and owner.
	 */
	public static RaceData.Course bikePark(ServerLevel level, BlockPos origin, String name) {
		int len = PARK_LENGTH - 1;
		int w = PARK_WIDTH - 1;
		BlockPos[] area = area(origin, true);
		BlockPos controller = controller(origin, true);
		RaceManager.Kept kept = RaceManager.keepable(level, name, controller);
		RaceManager.removeCoursesIn(level, area[0], area[1]);
		fill(level, origin, origin.offset(len, 5, w), Blocks.AIR.defaultBlockState());
		fill(level, origin.offset(0, -1, 0), origin.offset(len, -1, w), Blocks.GRASS_BLOCK.defaultBlockState());
		BlockState trail = Blocks.DIRT_PATH.defaultBlockState();
		// the loop: north and south straights, east and west sides, 3 wide
		fill(level, origin.offset(2, -1, 2), origin.offset(len - 2, -1, 4), trail);
		fill(level, origin.offset(2, -1, w - 4), origin.offset(len - 2, -1, w - 2), trail);
		fill(level, origin.offset(2, -1, 2), origin.offset(4, -1, w - 2), trail);
		fill(level, origin.offset(len - 4, -1, 2), origin.offset(len - 2, -1, w - 2), trail);

		// rollers on the north straight: slab, block, slab, across the trail
		BlockState slab = Blocks.MUD_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
		BlockState bump = Blocks.PACKED_MUD.defaultBlockState();
		for (int x : new int[] {14, 20, 26}) {
			for (int z = 2; z <= 4; z++) {
				level.setBlock(origin.offset(x - 1, 0, z), slab, Block.UPDATE_ALL);
				level.setBlock(origin.offset(x, 0, z), bump, Block.UPDATE_ALL);
				level.setBlock(origin.offset(x + 1, 0, z), slab, Block.UPDATE_ALL);
			}
		}
		// berms: a raised outside edge at each corner
		BlockState berm = Blocks.COARSE_DIRT.defaultBlockState();
		int[][] corners = {{1, 1, 1, 1}, {len - 1, 1, -1, 1}, {len - 1, w - 1, -1, -1}, {1, w - 1, 1, -1}};
		for (int[] c : corners) {
			for (int i = 0; i < 5; i++) {
				level.setBlock(origin.offset(c[0] + c[2] * i, 0, c[1]), berm, Block.UPDATE_ALL);
				level.setBlock(origin.offset(c[0], 0, c[1] + c[3] * i), berm, Block.UPDATE_ALL);
			}
			level.setBlock(origin.offset(c[0], 1, c[1]), berm, Block.UPDATE_ALL);
		}
		// jump line on the south straight (riders go west): ramp, then a landing slab a few blocks on
		BlockState ramp = ModContent.JUMP_RAMP.defaultBlockState().setValue(JumpRampBlock.FACING, Direction.WEST);
		for (int x : new int[] {36, 26, 16}) {
			for (int z = w - 4; z <= w - 2; z++) {
				level.setBlock(origin.offset(x, 0, z), ramp, Block.UPDATE_ALL);
				level.setBlock(origin.offset(x - 6, 0, z), slab, Block.UPDATE_ALL);
			}
		}

		List<RaceData.Gate> gates = List.of(
				gate(level, origin.offset(8, 0, 3), Direction.EAST, true),
				gate(level, origin.offset(len - 3, 0, w / 2), Direction.SOUTH, false),
				gate(level, origin.offset(32, 0, w - 3), Direction.WEST, false),
				gate(level, origin.offset(3, 0, w / 2), Direction.NORTH, false));
		level.setBlock(controller, ModContent.RACE_CONTROLLER.defaultBlockState(), Block.UPDATE_ALL);
		RaceData.Course course = register(level, name, controller, gates, 2, RaceData.Vehicles.BIKE);
		board(level, origin.offset(24, 0, w / 2), course);
		RaceManager.restore(level.getServer(), course, kept);
		return course;
	}

	// ---- helpers ----

	private static void fill(ServerLevel level, BlockPos a, BlockPos b, BlockState state) {
		for (BlockPos p : BlockPos.betweenClosed(a, b)) {
			level.setBlock(p, state, Block.UPDATE_CLIENTS);
		}
	}

	private static void rail(ServerLevel level, BlockPos pos, RailShape shape, boolean powered) {
		BlockState state;
		if (powered) {
			level.setBlock(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			state = Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, shape).setValue(PoweredRailBlock.POWERED, true);
		} else {
			Block rail = Blocks.RAIL;
			state = rail.defaultBlockState().setValue(((BaseRailBlock) rail).getShapeProperty(), shape);
		}
		// set twice: the first placement can reshape itself from its neighbours
		level.setBlock(pos, state, RAIL_FLAGS);
		level.setBlock(pos, state, RAIL_FLAGS);
	}

	private static RaceData.Gate gate(ServerLevel level, BlockPos pos, Direction facing, boolean start) {
		Block block = start ? ModContent.START_FINISH_GATE : ModContent.CHECKPOINT_GATE;
		level.setBlock(pos, block.defaultBlockState().setValue(GateBlock.FACING, facing), Block.UPDATE_ALL);
		return new RaceData.Gate(pos.getX(), pos.getY(), pos.getZ(), facing.getSerializedName());
	}

	private static RaceData.Course register(ServerLevel level, String name, BlockPos controller, List<RaceData.Gate> gates, int laps,
			RaceData.Vehicles vehicles) {
		RaceData data = RaceData.get(level.getServer());
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = level.dimension().identifier().toString();
		c.cx = controller.getX();
		c.cy = controller.getY();
		c.cz = controller.getZ();
		c.gates.addAll(gates);
		c.laps = laps;
		c.vehicles = vehicles;
		data.courses.put(name, c);
		data.save();
		return c;
	}

	/** A small wall with the course's leaderboard on its north side. */
	private static void board(ServerLevel level, BlockPos pos, RaceData.Course course) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, 1), pos.offset(1, 2, 1))) {
			level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		}
		level.setBlock(pos, ModContent.LEADERBOARD.defaultBlockState().setValue(LeaderboardBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof LeaderboardBlockEntity be) {
			RaceManager.linkBoard(level, be, course);
		}
	}
}
