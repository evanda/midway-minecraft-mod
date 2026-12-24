package org.remingtons.ligandlab.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.chem.ComplexColor;
import org.remingtons.ligandlab.chem.CrystalField;
import org.remingtons.ligandlab.chem.CrystalGrowth;
import org.remingtons.ligandlab.chem.Formula;

/** Crystal and charm item data: metal, ligand and stage in custom data, the color as a dye color (for the tint). */
public final class CrystalItems {
	private CrystalItems() {
	}

	public static ItemStack crystal(String metal, String ligand, int stage, int count) {
		ItemStack stack = new ItemStack(LLContent.CRYSTAL_CLUSTER.asItem(), count);
		CompoundTag tag = new CompoundTag();
		tag.putString("metal", metal);
		tag.putString("ligand", ligand);
		tag.putInt("stage", stage);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		stack.set(DataComponents.DYED_COLOR, new DyedItemColor(ComplexColor.of(Chemistry.get(), metal, ligand)));
		return stack;
	}

	public static CompoundTag data(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static String metal(ItemStack s) {
		return data(s).getStringOr("metal", "cu_ii");
	}

	public static String ligand(ItemStack s) {
		return data(s).getStringOr("ligand", "water");
	}

	public static int stage(ItemStack s) {
		return data(s).getIntOr("stage", 0);
	}

	/** Like [Co(NH3)6]3+ with real sub- and superscripts. */
	public static String formula(String metal, String ligand) {
		return Formula.of(Chemistry.get(), metal, ligand);
	}

	public static Component describe(String metal, String ligand) {
		CrystalField.Result r = CrystalField.of(Chemistry.get(), metal, ligand);
		String geometry = r.geometry() == CrystalField.Geometry.TETRAHEDRAL ? "tetrahedral" : "octahedral";
		String spin = r.lowSpin() ? "low spin" : "high spin";
		return Component.translatable("ligand_lab.tooltip.crystal", geometry, spin, r.unpaired(), Math.round(r.splitting()));
	}

	public static String stageName(int stage) {
		return CrystalGrowth.STAGES[Math.max(0, Math.min(stage, CrystalGrowth.STAGES.length - 1))];
	}
}
