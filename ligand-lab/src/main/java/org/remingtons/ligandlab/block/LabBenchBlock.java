package org.remingtons.ligandlab.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.resources.Identifier;
import org.remingtons.ligandlab.poly.Models;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.chem.ComplexColor;
import org.remingtons.ligandlab.chem.CrystalField;
import org.remingtons.ligandlab.item.CrystalClusterItem;
import org.remingtons.ligandlab.item.CrystalItems;

/**
 * The Lab Bench. Use it holding a metal ingot to dissolve it into two portions of salt. Hold a cobalt(II) or
 * iron(II) salt (with redstone in your inventory as the oxidizer) to make the (III) salt. Hold a crystal (small or
 * bigger, with four copper ingots in your inventory) to set it in a paramagnetic charm.
 */
public class LabBenchBlock extends Block implements PolymerTexturedBlock {
	private static final BlockState CLIENT_STATE = Models.fullBlock(Identifier.fromNamespaceAndPath("ligand_lab", "block/lab_bench"));

	public LabBenchBlock(Properties properties) {
		super(properties);
	}

	private static Map<Item, Item> ingotToSalt() {
		return Map.of(
				Items.COPPER_INGOT, LLContent.SALTS.get("cu_ii"),
				Items.IRON_INGOT, LLContent.SALTS.get("fe_ii"),
				LLContent.NICKEL_INGOT, LLContent.SALTS.get("ni_ii"),
				LLContent.COBALT_INGOT, LLContent.SALTS.get("co_ii"),
				LLContent.CHROMIUM_INGOT, LLContent.SALTS.get("cr_iii"));
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (stack.isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		Item salt = ingotToSalt().get(stack.getItem());
		if (salt != null) {
			stack.consume(1, player);
			give(player, new ItemStack(salt, 2));
			level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.3F);
			return InteractionResult.SUCCESS;
		}
		Item oxidized = stack.is(LLContent.SALTS.get("co_ii")) ? LLContent.SALTS.get("co_iii")
				: stack.is(LLContent.SALTS.get("fe_ii")) ? LLContent.SALTS.get("fe_iii") : null;
		if (oxidized != null) {
			if (!take(player, Items.REDSTONE, 1)) {
				player.sendOverlayMessage(Component.translatable("ligand_lab.bench.need_redstone"));
				return InteractionResult.SUCCESS;
			}
			stack.consume(1, player);
			give(player, new ItemStack(oxidized));
			level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 0.9F);
			return InteractionResult.SUCCESS;
		}
		if (stack.getItem() instanceof CrystalClusterItem) {
			if (CrystalItems.stage(stack) < 1) {
				player.sendOverlayMessage(Component.translatable("ligand_lab.bench.crystal_too_small"));
				return InteractionResult.SUCCESS;
			}
			if (!take(player, Items.COPPER_INGOT, 4)) {
				player.sendOverlayMessage(Component.translatable("ligand_lab.bench.need_copper"));
				return InteractionResult.SUCCESS;
			}
			String metal = CrystalItems.metal(stack);
			String ligand = CrystalItems.ligand(stack);
			int unpaired = CrystalField.of(Chemistry.get(), metal, ligand).unpaired();
			ItemStack charm = new ItemStack(LLContent.CHARM);
			CompoundTag tag = new CompoundTag();
			tag.putString("metal", metal);
			tag.putString("ligand", ligand);
			tag.putInt("unpaired", unpaired);
			charm.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			charm.set(DataComponents.DYED_COLOR, new DyedItemColor(ComplexColor.of(Chemistry.get(), metal, ligand)));
			stack.consume(1, player);
			give(player, charm);
			level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			player.sendSystemMessage(Component.translatable("ligand_lab.bench.help"));
		}
		return InteractionResult.SUCCESS;
	}

	private static void give(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.spawnAtLocation((net.minecraft.server.level.ServerLevel) player.level(), stack);
		}
	}

	/** Takes {@code count} of an item from the inventory if it's all there. Creative players always have it. */
	static boolean take(Player player, Item item, int count) {
		if (player.getAbilities().instabuild) {
			return true;
		}
		Inventory inv = player.getInventory();
		int have = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).is(item)) {
				have += inv.getItem(i).getCount();
			}
		}
		if (have < count) {
			return false;
		}
		int left = count;
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(item)) {
				int n = Math.min(left, s.getCount());
				s.shrink(n);
				left -= n;
			}
		}
		return true;
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATE;
	}
}
