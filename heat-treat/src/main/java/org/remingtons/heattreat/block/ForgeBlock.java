package org.remingtons.heattreat.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import net.minecraft.resources.Identifier;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import net.minecraft.server.level.ServerLevel;
import java.util.HashMap;
import java.util.Map;
import org.remingtons.heattreat.poly.Models;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import org.remingtons.heattreat.HTContent;

/**
 * A coal-fired forge. Feed it coal or charcoal, put a steel tool in, and watch its glow. Take it out with an empty
 * hand. Let the fire go out with a hot tool inside and it cools slowly: that's annealing.
 */
public class ForgeBlock extends Block implements EntityBlock, PolymerTexturedBlock, BlockWithElementHolder {
	/** What plain games see: spare full-block states drawn with the forge models, one per facing, lit or not. */
	private static final Map<BlockState, BlockState> CLIENT_STATES = new HashMap<>();

	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public ForgeBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT, FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ForgeBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || type != HTContent.FORGE_BE ? null
				: (BlockEntityTicker<T>) (BlockEntityTicker<ForgeBlockEntity>) ForgeBlockEntity::serverTick;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ForgeBlockEntity be)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		return be.useItem(player, hand, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof ForgeBlockEntity be) {
			be.useEmptyHand(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(LIT)) {
			double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
			level.addParticle(ParticleTypes.SMOKE, x + random.nextGaussian() * 0.15, y, z + random.nextGaussian() * 0.15, 0, 0.03, 0);
			if (random.nextInt(3) == 0) {
				level.addParticle(ParticleTypes.FLAME, x + random.nextGaussian() * 0.15, y - 0.1, z + random.nextGaussian() * 0.15, 0, 0.01, 0);
			}
		}
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATES.computeIfAbsent(state, s -> PolymerBlockResourceUtils.requestBlock(BlockModelType.FULL_BLOCK, PolymerBlockModel.of(
				Identifier.fromNamespaceAndPath("heat_treat", s.getValue(LIT) ? "block/forge_on" : "block/forge"), 0, Models.yRot(s.getValue(FACING)))));
	}

	/** Reserve the states while mods load, before the server builds its resource pack. */
	public void requestClientStates() {
		for (BlockState s : getStateDefinition().getPossibleStates()) {
			getPolymerBlockState(s, null);
		}
	}

	@Override
	public ElementHolder createElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return new ForgeLook(level, pos);
	}

	@Override
	public boolean tickElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return true;
	}
}
