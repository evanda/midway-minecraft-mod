package org.remingtons.ligandlab.chem;

/**
 * A complex's color: from the table when the pair is listed; otherwise the complement of the light it absorbs,
 * at 10,000,000 / splitting (cm-1) nanometres.
 */
public final class ComplexColor {
	private ComplexColor() {
	}

	public static int of(Chemistry chem, String metal, String ligand) {
		String listed = chem.colors.get(Chemistry.key(metal, ligand));
		if (listed != null) {
			return Integer.parseInt(listed, 16);
		}
		return complementOfAbsorbed(CrystalField.of(chem, metal, ligand).splitting());
	}

	public static double absorbedNm(double splittingCm) {
		return 1.0e7 / splittingCm;
	}

	/** Light absorbed outside the visible range leaves the crystal nearly colorless. */
	public static int complementOfAbsorbed(double splittingCm) {
		double nm = absorbedNm(splittingCm);
		if (nm < 380 || nm > 750) {
			return 0xE8E8F0;
		}
		int rgb = wavelengthToRgb(nm);
		int r = 255 - ((rgb >> 16) & 0xFF);
		int g = 255 - ((rgb >> 8) & 0xFF);
		int b = 255 - (rgb & 0xFF);
		return (r << 16) | (g << 8) | b;
	}

	/** Approximate RGB of a visible wavelength (Bruton's piecewise fit). */
	public static int wavelengthToRgb(double nm) {
		double r, g, b;
		if (nm < 440) {
			r = -(nm - 440) / 60; g = 0; b = 1;
		} else if (nm < 490) {
			r = 0; g = (nm - 440) / 50; b = 1;
		} else if (nm < 510) {
			r = 0; g = 1; b = -(nm - 510) / 20;
		} else if (nm < 580) {
			r = (nm - 510) / 70; g = 1; b = 0;
		} else if (nm < 645) {
			r = 1; g = -(nm - 645) / 65; b = 0;
		} else {
			r = 1; g = 0; b = 0;
		}
		return ((int) Math.round(r * 255) << 16) | ((int) Math.round(g * 255) << 8) | (int) Math.round(b * 255);
	}
}
