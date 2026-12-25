package org.remingtons.ligandlab.chem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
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

	/** The validator: every pair resolves to a real color, no two pairs share one, and table keys name real things. */
	@Test
	void everyPairHasItsOwnVisibleColor() {
		Map<Integer, String> seen = new HashMap<>();
		for (String metal : chem.metals.keySet()) {
			for (String ligand : chem.ligands.keySet()) {
				String key = Chemistry.key(metal, ligand);
				if (chem.fails.containsKey(key)) {
					continue;
				}
				int c = ComplexColor.of(chem, metal, ligand);
				assertNotEquals(ComplexColor.COLORLESS, c, key + " falls back to colorless");
				String other = seen.put(c, key);
				assertNull(other, key + " and " + other + " share " + Integer.toHexString(c));
			}
		}
		for (String key : chem.colors.keySet()) {
			String[] parts = key.split("\\+");
			assertEquals(2, parts.length, key);
			assertTrue(chem.metals.containsKey(parts[0]) && chem.ligands.containsKey(parts[1]), "color key " + key + " names a real pair");
			Integer.parseInt(chem.colors.get(key), 16);
		}
		for (String key : chem.fails.keySet()) {
			String[] parts = key.split("\\+");
			assertTrue(chem.metals.containsKey(parts[0]) && chem.ligands.containsKey(parts[1]), "fail key " + key + " names a real pair");
		}
	}

	@Test
	void nearInfraredAbsorptionGivesAPaleBlue() {
		int c = ComplexColor.complementOfAbsorbed(1.0e7 / 850);
		int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
		assertNotEquals(ComplexColor.COLORLESS, c);
		assertTrue(b > r && b > g && r > 100, "pale blue, got " + Integer.toHexString(c));
		int further = ComplexColor.complementOfAbsorbed(1.0e7 / 1200);
		assertTrue(((further >> 16) & 0xFF) > r, "further into the infrared is paler");
		assertEquals(ComplexColor.COLORLESS, ComplexColor.complementOfAbsorbed(1.0e7 / 3000));
		assertEquals(ComplexColor.COLORLESS, ComplexColor.complementOfAbsorbed(1.0e7 / 350));
	}

	@Test
	void formulasCountLigandsFromTheGeometry() {
		assertEquals("[CoCl\u2084]\u00b2\u207b", Formula.of(chem, "co_ii", "chloride"));
		assertEquals("[FeCl\u2084]\u207b", Formula.of(chem, "fe_iii", "chloride"));
		assertEquals("[CrCl\u2086]\u00b3\u207b", Formula.of(chem, "cr_iii", "chloride"));
		assertEquals("[FeCl\u2086]\u2074\u207b", Formula.of(chem, "fe_ii", "chloride"));
		assertEquals("[Cr(ox)\u2083]\u00b3\u207b", Formula.of(chem, "cr_iii", "oxalate"));
		assertEquals("[Co(NH\u2083)\u2086]\u00b3\u207a", Formula.of(chem, "co_iii", "ammonia"));
		assertEquals("[Fe(phen)\u2083]\u00b2\u207a", Formula.of(chem, "fe_ii", "phen"));
		String subs = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089";
		for (String metal : chem.metals.keySet()) {
			for (String ligand : chem.ligands.keySet()) {
				String f = Formula.of(chem, metal, ligand);
				CrystalField.Result r = CrystalField.of(chem, metal, ligand);
				int bonds = r.geometry() == CrystalField.Geometry.TETRAHEDRAL ? 4 : 6;
				int count = subs.indexOf(f.charAt(f.indexOf(']') - 1));
				assertEquals(bonds, count * chem.ligands.get(ligand).denticity, metal + "+" + ligand + ": " + f);
				int charge = chem.metals.get(metal).charge + chem.ligands.get(ligand).charge * count;
				assertEquals(charge == 0, f.endsWith("]"), f);
			}
		}
	}

	@Test
	void unknownNamesFallBackToDefaults() {
		assertEquals(Chemistry.DEFAULT_METAL, chem.metalKey("unobtainium"));
		assertEquals(Chemistry.DEFAULT_METAL, chem.metalKey(null));
		assertEquals(Chemistry.DEFAULT_LIGAND, chem.ligandKey("custard"));
		assertEquals("ni_ii", chem.metalKey("ni_ii"));
		assertEquals(ComplexColor.of(chem, "cu_ii", "water"), ComplexColor.of(chem, "unobtainium", "custard"));
		assertEquals(Formula.of(chem, "cu_ii", "water"), Formula.of(chem, "unobtainium", "custard"));
		assertEquals(CrystalField.of(chem, "cu_ii", "phen"), CrystalField.of(chem, "unobtainium", "phen"));
	}

	@Test
	void parseFillsMissingSectionsAndRejectsAnEmptyTable() {
		Chemistry c = Chemistry.parse(new java.io.StringReader(
				"{\"metals\": {\"cu_ii\": {\"symbol\": \"Cu\", \"charge\": 2, \"d\": 9, \"g\": 12500}},"
						+ " \"ligands\": {\"water\": {\"formula\": \"H2O\", \"f\": 1.0}}}"));
		assertTrue(c.colors.isEmpty() && c.fails.isEmpty() && c.tetrahedral_chlorides.isEmpty());
		assertEquals(1, c.ligands.get("water").denticity, "denticity defaults to 1");
		assertEquals("[Cu(H\u2082O)\u2086]\u00b2\u207a", Formula.of(c, "cu_ii", "water"));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> Chemistry.parse(new java.io.StringReader("{}")));
	}

	@Test
	void aLoadedTableIsUsedUntilReset() {
		Chemistry tuned = Chemistry.fromJar();
		tuned.colors = new HashMap<>(tuned.colors);
		tuned.colors.put("cu_ii+water", "123456");
		try {
			Chemistry.use(tuned);
			assertEquals(0x123456, ComplexColor.of(Chemistry.get(), "cu_ii", "water"));
		} finally {
			Chemistry.use(null);
		}
		assertEquals(0x7EC8E3, ComplexColor.of(Chemistry.get(), "cu_ii", "water"));
	}

	@Test
	void ironIiiAmmoniaAndEnFail() {
		// both ligands are bases: in water they precipitate iron(III) hydroxide instead of forming a complex
		assertTrue(chem.fails.containsKey(Chemistry.key("fe_iii", "ammonia")));
		assertTrue(chem.fails.containsKey(Chemistry.key("fe_iii", "en")));
		assertFalse(chem.colors.containsKey(Chemistry.key("fe_iii", "en")), "a failing pair needs no crystal colour");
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
