package org.remingtons.ligandlab.chem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChemistryTest {
	final Chemistry chem = Chemistry.get();

	@Test
	void hexaaquaIronIiiIsHighSpinWithFiveUnpaired() {
		CrystalField.Result r = CrystalField.of(chem, "fe_iii", "water");
		assertFalse(r.lowSpin());
		assertEquals(5, r.unpaired());
	}

	@Test
	void hexaammineCobaltIiiIsLowSpinAndDiamagnetic() {
		CrystalField.Result r = CrystalField.of(chem, "co_iii", "ammonia");
		assertTrue(r.lowSpin());
		assertEquals(0, r.unpaired());
		assertFalse(r.paramagnetic());
	}

	@Test
	void hexaaquaCobaltIiiIsLowSpinToo() {
		assertTrue(CrystalField.of(chem, "co_iii", "water").lowSpin());
	}

	@Test
	void ironIiPhenIsLowSpinButAquaIsHighSpin() {
		assertTrue(CrystalField.of(chem, "fe_ii", "phen").lowSpin());
		CrystalField.Result aqua = CrystalField.of(chem, "fe_ii", "water");
		assertFalse(aqua.lowSpin());
		assertEquals(4, aqua.unpaired());
	}

	@Test
	void tetrachlorocobaltateIsTetrahedralWithThreeUnpaired() {
		CrystalField.Result r = CrystalField.of(chem, "co_ii", "chloride");
		assertEquals(CrystalField.Geometry.TETRAHEDRAL, r.geometry());
		assertEquals(3, r.unpaired());
		assertEquals(0.80 * 9300 * 4 / 9, r.splitting(), 1e-6);
	}

	@Test
	void copperIiAlwaysHasOneUnpairedNickelIiTwoChromiumIiiThree() {
		assertEquals(1, CrystalField.of(chem, "cu_ii", "ammonia").unpaired());
		assertEquals(2, CrystalField.of(chem, "ni_ii", "en").unpaired());
		assertEquals(3, CrystalField.of(chem, "cr_iii", "oxalate").unpaired());
	}

	@Test
	void listedColorsComeFromTheTable() {
		assertEquals(0x2348C8, ComplexColor.of(chem, "co_ii", "chloride"));
		assertEquals(0xE88AA8, ComplexColor.of(chem, "co_ii", "water"));
	}

	@Test
	void unlistedColorIsTheComplementOfTheAbsorbedLight() {
		// cr(III) ammine: splitting 1.25 x 17400 = 21750 cm-1, absorbs at about 460 nm (blue), so looks yellowish
		int c = ComplexColor.of(chem, "cr_iii", "ammonia");
		int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
		assertTrue(r > b && g > b, "expected a yellow-orange tone, got " + Integer.toHexString(c));
		assertEquals(460, ComplexColor.absorbedNm(21750), 1.0);
	}

	@Test
	void ironIiiAmmoniaFails() {
		assertTrue(chem.fails.containsKey(Chemistry.key("fe_iii", "ammonia")));
	}

	@Test
	void growthStages() {
		assertEquals(CrystalGrowth.FLAWLESS, CrystalGrowth.maxStage(true, false));
		assertEquals(CrystalGrowth.MEDIUM, CrystalGrowth.maxStage(false, false));
		assertEquals(CrystalGrowth.SMALL, CrystalGrowth.maxStage(true, true));
		assertEquals(2, CrystalGrowth.stageAfter(12_500, 6000, 4));
		assertEquals(4, CrystalGrowth.stageAfter(99_999, 6000, 4));
		assertEquals(2, CrystalGrowth.stageAfter(99_999, 6000, 2));
	}
}
