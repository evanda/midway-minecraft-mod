package org.remingtons.ligandlab.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.remingtons.ligandlab.chem.Chemistry;

/** A ligand for the Crystallizer. The tooltip gives its place in the spectrochemical series. */
public class LigandItem extends Item {
	public final String ligand;

	public LigandItem(String ligand, Properties properties) {
		super(properties);
		this.ligand = ligand;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		Chemistry chem = Chemistry.get();
		Chemistry.Ligand l = chem.ligands.get(chem.ligandKey(ligand));
		builder.accept(Component.translatable("ligand_lab.tooltip.ligand", l.formula, String.format("%.2f", l.f)).withStyle(ChatFormatting.GRAY));
	}
}
