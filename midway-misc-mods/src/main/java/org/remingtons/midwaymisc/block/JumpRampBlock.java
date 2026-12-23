package org.remingtons.midwaymisc.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.remingtons.midwaymisc.poly.Models;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;

/**
 * A ramp: riding up it at speed (the way it faces) kicks a dirt bike into the air. Extra upward speed is
 * 0.3 plus 0.01 times the speed in blocks/second, in blocks per tick.
 */
public class JumpRampBlock extends HorizontalDirectionalBlock implements PolymerTexturedBlock {
	/** What plain games see: a stairs state (close to the ramp's steps) drawn with the ramp model. */
	private static final Map<Direction, BlockState> CLIENT_STATES = Models.byFacing(
			d -> BlockModelType.getStairs(d, Half.BOTTOM, StairsShape.STRAIGHT, false),
			Identifier.fromNamespaceAndPath("midway_misc", "block/jump_ramp"));

	public static final double KICK = 0.3;
	public static final double KICK_PER_BPS = 0.01;
	/** Collision as three steps rising toward FACING, so bikes climb it smoothly. */
	private static final VoxelShape[] SHAPES = new VoxelShape[4];

	static {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			VoxelShape s = Shapes.empty();
			for (int i = 0; i < 3; i++) {
				double lo = i * 16.0 / 3, hi = (i + 1) * 16.0 / 3, h = (i + 1) * 4.0 + 2;
				VoxelShape step = switch (d) {
					case NORTH -> Block.box(0, 0, 16 - hi, 16, h, 16 - lo);
					case SOUTH -> Block.box(0, 0, lo, 16, h, hi);
					case WEST -> Block.box(16 - hi, 0, 0, 16 - lo, h, 16);
					default -> Block.box(lo, 0, 0, hi, h, 16);
				};
				s = Shapes.or(s, step);
			}
			SHAPES[d.get2DDataValue()] = s;
		}
	}

	public JumpRampBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		// the same steps a plain game sees (a stair), so a rider's game and the server agree where the bike can go
		return CLIENT_STATES.get(state.getValue(FACING)).getShape(level, pos, context);
	}

	/** Upward speed (blocks/tick) to add for a bike leaving the ramp at {@code bps} blocks/second. */
	public static double kick(double bps) {
		return KICK + KICK_PER_BPS * bps;
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (entity instanceof DirtBikeEntity bike && bike.canRampKick()) {
			Direction f = state.getValue(FACING);
			Vec3 v = bike.motionThisTick();
			double along = v.x * f.getStepX() + v.z * f.getStepZ();
			double bps = along * 20.0;
			// a ridden bike climbs the ramp's steps, so it is already rising: kick it once it reaches the top step, or the
			// rider's game spends the kick bumping into that step
			boolean ridden = bike.getControllingPassenger() != null;
			boolean onTop = bike.getY() - pos.getY() > 0.9;
			if (bps > 6.0 && (ridden ? onTop : v.y <= 0.05)) {
				bike.rampKick(v, kick(bps));
			}
		}
		super.stepOn(level, pos, state, entity);
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATES.get(state.getValue(FACING));
	}
}
