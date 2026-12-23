package org.remingtons.ligandlab.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Paramagnetic charm: a crystal set in copper. Carried anywhere in your inventory, it pulls dropped items within
 * 1 + (unpaired electrons) blocks. A diamagnetic crystal (0 unpaired) does nothing, which is the point.
 */
public class CharmItem extends Item {
	public CharmItem(Properties properties) {
		super(properties);
	}

	public static int unpaired(ItemStack stack) {
		return CrystalItems.data(stack).getIntOr("unpaired", 0);
	}

	public static double radius(ItemStack stack) {
		int n = unpaired(stack);
		return n <= 0 ? 0 : 1 + n;
	}

	@Override
	public Component getName(ItemStack stack) {
		String metal = CrystalItems.data(stack).getStringOr("metal", "");
		if (metal.isEmpty()) {
			return super.getName(stack);
		}
		return Component.translatable("item.ligand_lab.paramagnetic_charm.of", CrystalItems.formula(metal, CrystalItems.ligand(stack)));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		int n = unpaired(stack);
		builder.accept(n > 0
				? Component.translatable("ligand_lab.tooltip.charm", n, (int) radius(stack)).withStyle(ChatFormatting.GRAY)
				: Component.translatable("ligand_lab.tooltip.charm_none").withStyle(ChatFormatting.GRAY));
	}
}
