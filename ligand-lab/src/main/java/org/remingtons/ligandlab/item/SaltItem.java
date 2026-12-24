package org.remingtons.ligandlab.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.remingtons.ligandlab.chem.Chemistry;

/** A metal salt: the metal ion that goes into the Crystallizer. */
public class SaltItem extends Item {
	public final String metal;

	public SaltItem(String metal, Properties properties) {
		super(properties);
		this.metal = metal;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		Chemistry chem = Chemistry.get();
		Chemistry.Metal m = chem.metals.get(chem.metalKey(metal));
		builder.accept(Component.translatable("ligand_lab.tooltip.salt", m.name, "d" + m.d).withStyle(ChatFormatting.GRAY));
	}
}
