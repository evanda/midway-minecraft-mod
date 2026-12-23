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

	private static final String SUPERSCRIPT = "\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079";
	private static final String SUBSCRIPT = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089";

	/** Like [Co(NH3)6]3+ with real sub- and superscripts. */
	public static String formula(String metal, String ligand) {
		Chemistry chem = Chemistry.get();
		Chemistry.Metal m = chem.metals.get(metal);
		Chemistry.Ligand l = chem.ligands.get(ligand);
		int ligandCharge = switch (ligand) {
			case "chloride" -> -1;
			case "oxalate" -> -2;
			default -> 0;
		};
		int charge = m.charge + ligandCharge * l.count;
		// a lone element symbol like Cl needs no brackets; ligand formulas and abbreviations (H2O, en, ox, phen) do
		String lf = l.formula.matches("[A-Z][a-z]?") ? l.formula : "(" + sub(l.formula) + ")";
		String core = "[" + m.symbol + lf + sub(String.valueOf(l.count)) + "]";
		if (charge == 0) {
			return core;
		}
		String digits = Math.abs(charge) == 1 ? "" : String.valueOf(Math.abs(charge));
		StringBuilder sup = new StringBuilder();
		for (char c : digits.toCharArray()) {
			sup.append(SUPERSCRIPT.charAt(c - '0'));
		}
		sup.append(charge > 0 ? '\u207a' : '\u207b');
		return core + sup;
	}

	private static String sub(String s) {
		StringBuilder b = new StringBuilder();
		for (char c : s.toCharArray()) {
			b.append(Character.isDigit(c) ? SUBSCRIPT.charAt(c - '0') : c);
		}
		return b.toString();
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
