package org.remingtons.ligandlab.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A crystal of one complex. Its name is the complex's formula; the tooltip has the crystal field facts. */
public class CrystalClusterItem extends BlockItem {
	public CrystalClusterItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable("ligand_lab.crystal.name", CrystalItems.formula(CrystalItems.metal(stack), CrystalItems.ligand(stack)));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		builder.accept(Component.translatable("ligand_lab.tooltip.stage", CrystalItems.stageName(CrystalItems.stage(stack))).withStyle(ChatFormatting.GRAY));
		builder.accept(CrystalItems.describe(CrystalItems.metal(stack), CrystalItems.ligand(stack)).copy().withStyle(ChatFormatting.DARK_AQUA));
	}
}
