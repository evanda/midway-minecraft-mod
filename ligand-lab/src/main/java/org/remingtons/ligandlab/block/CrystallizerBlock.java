package org.remingtons.ligandlab.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.remingtons.ligandlab.LLContent;

/**
 * A glass vessel for growing crystals. Fill with water, add a metal salt and (optionally) a ligand, heat it from
 * below, then take the heat away and let it cool. Wool around it cools it slowly for bigger, flawless crystals.
 * Use it with an empty hand to see how it's doing, or to harvest.
 */
public class CrystallizerBlock extends Block implements EntityBlock {
	/** 0 empty, 1 solution, 2 crystals growing (seed to medium), 3 large or flawless. */
	public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 3);
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

	public CrystallizerBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FILL, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FILL);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CrystallizerBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || type != LLContent.CRYSTALLIZER_BE ? null
				: (BlockEntityTicker<T>) (BlockEntityTicker<CrystallizerBlockEntity>) CrystallizerBlockEntity::serverTick;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof CrystallizerBlockEntity be)) {
			return InteractionResult.PASS;
		}
		if (stack.isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		return be.useItem(player, hand, stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof CrystallizerBlockEntity be) {
			be.useEmptyHand(player);
		}
		return InteractionResult.SUCCESS;
	}
}
