package org.remingtons.ligandlab.chem;

/**
 * A complex's color: from the table when the pair is listed (the shipped table lists every pair the estimate gets
 * wrong); otherwise the complement of the light it absorbs, at 10,000,000 / splitting (cm-1) nanometres.
 */
public final class ComplexColor {
	private ComplexColor() {
	}

	public static int of(Chemistry chem, String metal, String ligand) {
		metal = chem.metalKey(metal);
		ligand = chem.ligandKey(ligand);
		String listed = chem.colors.get(Chemistry.key(metal, ligand));
		if (listed != null) {
			return Integer.parseInt(listed, 16);
		}
		return complementOfAbsorbed(CrystalField.of(chem, metal, ligand).splitting());
	}

	public static double absorbedNm(double splittingCm) {
		return 1.0e7 / splittingCm;
	}

	/** Nearly colorless: what a crystal looks like when it absorbs only ultraviolet or far infrared light. */
	public static final int COLORLESS = 0xE8E8F0;
	/** Absorption past this wavelength no longer reaches the red end of the visible range. */
	static final double NEAR_IR_END = 1400;
	private static final int PALE_BLUE = 0x5A8CF0;

	/**
	 * The complement of the absorbed light. Near-infrared absorption (750 to 1400 nm) has a tail in the red, so it
	 * gives a pale blue that fades toward colorless the further out it is; ultraviolet or far infrared absorption
	 * leaves the crystal nearly colorless.
	 */
	public static int complementOfAbsorbed(double splittingCm) {
		double nm = absorbedNm(splittingCm);
		if (nm < 380 || nm >= NEAR_IR_END) {
			return COLORLESS;
		}
		if (nm > 750) {
			return blend(COLORLESS, PALE_BLUE, 0.6 * (NEAR_IR_END - nm) / (NEAR_IR_END - 750));
		}
		int rgb = wavelengthToRgb(nm);
		int r = 255 - ((rgb >> 16) & 0xFF);
		int g = 255 - ((rgb >> 8) & 0xFF);
		int b = 255 - (rgb & 0xFF);
		return (r << 16) | (g << 8) | b;
	}

	static int blend(int from, int to, double w) {
		int r = (int) Math.round(((from >> 16) & 0xFF) * (1 - w) + ((to >> 16) & 0xFF) * w);
		int g = (int) Math.round(((from >> 8) & 0xFF) * (1 - w) + ((to >> 8) & 0xFF) * w);
		int b = (int) Math.round((from & 0xFF) * (1 - w) + (to & 0xFF) * w);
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
