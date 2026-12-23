package org.remingtons.ligandlab.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import net.minecraft.server.level.ServerLevel;
import org.remingtons.ligandlab.poly.Poly;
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
public class CrystallizerBlock extends Block implements EntityBlock, PolymerTexturedBlock, BlockWithElementHolder {
	/** What plain games see: an empty cactus state (close to the jar's size); a display entity draws the jar and its tinted solution. */
	private static final BlockState CLIENT_STATE = PolymerBlockResourceUtils.requestEmpty(BlockModelType.CACTUS);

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

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATE;
	}

	@Override
	public ElementHolder createElementHolder(ServerLevel level, BlockPos pos, BlockState initial) {
		return new BlockModelHolder(level, pos, Poly.displayModel("crystallizer", "fill" + initial.getValue(FILL), 0x6A8FD8), l -> {
			BlockState state = l.getBlockState(pos);
			int fill = state.hasProperty(FILL) ? state.getValue(FILL) : initial.getValue(FILL);
			int color = l.getBlockEntity(pos) instanceof CrystallizerBlockEntity be ? be.color() : 0x6A8FD8;
			return Poly.displayModel("crystallizer", "fill" + fill, color);
		});
	}

	@Override
	public boolean tickElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return true;
	}
}
