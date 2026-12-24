package org.remingtons.ligandlab.chem;

/**
 * Crystal field rules, pure. Splitting = f(ligand) x g(metal) (Jorgensen). Chloride complexes of some ions are
 * tetrahedral: splitting x 4/9, always high spin. Otherwise octahedral: low spin when the splitting beats the
 * pairing energy and the d count allows a choice (d4 to d7).
 */
public final class CrystalField {
	public enum Geometry { OCTAHEDRAL, TETRAHEDRAL }

	public record Result(Geometry geometry, double splitting, boolean lowSpin, int unpaired) {
		public boolean paramagnetic() {
			return unpaired > 0;
		}
	}

	private CrystalField() {
	}

	public static Result of(int d, double g, double pairing, double f, boolean tetrahedral) {
		double octSplitting = f * g;
		if (tetrahedral) {
			return new Result(Geometry.TETRAHEDRAL, octSplitting * 4.0 / 9.0, false, highSpinUnpaired(d));
		}
		boolean choice = d >= 4 && d <= 7;
		boolean low = choice && octSplitting > pairing;
		return new Result(Geometry.OCTAHEDRAL, octSplitting, low, low ? lowSpinUnpaired(d) : highSpinUnpaired(d));
	}

	public static Result of(Chemistry chem, String metal, String ligand) {
		metal = chem.metalKey(metal);
		ligand = chem.ligandKey(ligand);
		Chemistry.Metal m = chem.metals.get(metal);
		Chemistry.Ligand l = chem.ligands.get(ligand);
		boolean tet = ligand.equals("chloride") && chem.tetrahedral_chlorides.contains(metal);
		return of(m.d, m.g, m.pairing, l.f, tet);
	}

	/** Ligands per metal: 4 bonds when tetrahedral, 6 when octahedral, divided by the bonds each ligand makes. */
	public static int ligandCount(Geometry geometry, Chemistry.Ligand ligand) {
		int bonds = geometry == Geometry.TETRAHEDRAL ? 4 : 6;
		return bonds / Math.max(1, ligand.denticity);
	}

	static int highSpinUnpaired(int d) {
		return d <= 5 ? d : 10 - d;
	}

	static int lowSpinUnpaired(int d) {
		return switch (d) {
			case 4 -> 2;
			case 5 -> 1;
			case 6 -> 0;
			case 7 -> 1;
			default -> highSpinUnpaired(d);
		};
	}
}
