package org.remingtons.ligandlab.chem;

/** A complex's formula, like [Co(NH3)6]3+, with real sub- and superscripts. Pure, so it's unit tested. */
public final class Formula {
	private static final String SUPERSCRIPT = "\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079";
	private static final String SUBSCRIPT = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089";

	private Formula() {
	}

	/** The ligand count comes from the geometry: [CoCl4]2- is tetrahedral, [CrCl6]3- octahedral, [Cr(ox)3]3- has three bidentate oxalates. */
	public static String of(Chemistry chem, String metal, String ligand) {
		metal = chem.metalKey(metal);
		ligand = chem.ligandKey(ligand);
		Chemistry.Metal m = chem.metals.get(metal);
		Chemistry.Ligand l = chem.ligands.get(ligand);
		int count = CrystalField.ligandCount(CrystalField.of(chem, metal, ligand).geometry(), l);
		int charge = m.charge + l.charge * count;
		// a lone element symbol like Cl needs no brackets; ligand formulas and abbreviations (H2O, en, ox, phen) do
		String lf = l.formula.matches("[A-Z][a-z]?") ? l.formula : "(" + sub(l.formula) + ")";
		String core = "[" + m.symbol + lf + sub(String.valueOf(count)) + "]";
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
}
