package org.remingtons.heattreat.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An ingot with a one-line tooltip: how it's made, or its carbon content. */
public class AlloyIngotItem extends Item {
	private final String tooltipKey;

	public AlloyIngotItem(String tooltipKey, Properties properties) {
		super(properties);
		this.tooltipKey = tooltipKey;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		out.accept(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
	}
}
