package org.remingtons.midwaymisc.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/** Lays test track. Rails sit at y = 2 on a stone floor at y = 1. */
final class TrackBuilder {
	static final int Y = 2;

	private TrackBuilder() {
	}

	static void floor(GameTestHelper h, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				h.setBlock(x, Y - 1, z, Blocks.STONE);
			}
		}
	}

	static void rail(GameTestHelper h, int x, int z, RailShape shape) {
		setRail(h, new BlockPos(x, Y, z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape));
	}

	static void poweredRail(GameTestHelper h, int x, int z, RailShape shape) {
		h.setBlock(x, Y - 1, z, Blocks.REDSTONE_BLOCK);
		setRail(h, new BlockPos(x, Y, z),
				Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, shape).setValue(PoweredRailBlock.POWERED, true));
	}

	/** East-west straight from x0 to x1 at row z; every {@code poweredEvery}th block (0 = none) is a powered rail. */
	static void eastWest(GameTestHelper h, int x0, int x1, int z, int poweredEvery) {
		for (int x = x0; x <= x1; x++) {
			if (poweredEvery > 0 && (x - x0) % poweredEvery == 0) {
				poweredRail(h, x, z, RailShape.EAST_WEST);
			} else {
				rail(h, x, z, RailShape.EAST_WEST);
			}
		}
	}

	/**
	 * Rails reshape themselves (and their neighbours) when first placed. Placing twice makes the second call a
	 * same-block state change, which keeps exactly the shape we asked for.
	 */
	static void setRail(GameTestHelper h, BlockPos pos, BlockState state) {
		h.setBlock(pos, state, 2 | 16);
		h.setBlock(pos, state, 2 | 16);
	}

	/** Rail at any height (relative y). */
	static void railAt(GameTestHelper h, int x, int y, int z, RailShape shape) {
		setRail(h, new BlockPos(x, y, z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape));
	}

	static boolean isRail(BlockState s) {
		return s.getBlock() instanceof BaseRailBlock;
	}
}
