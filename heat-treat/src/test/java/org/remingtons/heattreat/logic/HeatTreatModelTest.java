package org.remingtons.heattreat.logic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.remingtons.heattreat.logic.HeatTreatModel.Carbon;
import org.remingtons.heattreat.logic.HeatTreatModel.Medium;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.HeatTreatModel.Temper;

class HeatTreatModelTest {
	final SteelData d = SteelData.get();

	@Test
	void quenchingHardensAndTemperingTradesHardnessForToughness() {
		var forged = HeatTreatModel.props(d, Carbon.HIGH, State.AS_FORGED, Temper.NONE);
		var quenched = HeatTreatModel.props(d, Carbon.HIGH, State.QUENCHED, Temper.NONE);
		assertTrue(quenched.hardness() > forged.hardness());
		assertTrue(quenched.toughness() < forged.toughness());
		int lastH = quenched.hardness(), lastT = quenched.toughness();
		for (Temper t : new Temper[] {Temper.STRAW, Temper.BRONZE, Temper.PURPLE, Temper.BLUE}) {
			var p = HeatTreatModel.props(d, Carbon.HIGH, State.TEMPERED, t);
			assertTrue(p.hardness() < lastH, t + " should be softer");
			assertTrue(p.toughness() > lastT, t + " should be tougher");
			lastH = p.hardness();
			lastT = p.toughness();
		}
		var annealed = HeatTreatModel.props(d, Carbon.HIGH, State.ANNEALED, Temper.NONE);
		assertTrue(annealed.hardness() < forged.hardness() && annealed.toughness() > forged.toughness());
	}

	@Test
	void moreCarbonHardensMore() {
		int low = HeatTreatModel.props(d, Carbon.LOW, State.QUENCHED, Temper.NONE).hardness();
		int med = HeatTreatModel.props(d, Carbon.MEDIUM, State.QUENCHED, Temper.NONE).hardness();
		int high = HeatTreatModel.props(d, Carbon.HIGH, State.QUENCHED, Temper.NONE).hardness();
		assertTrue(low < med && med < high);
	}

	@Test
	void temperColorsFollowPeakTemperature() {
		assertEquals(Temper.NONE, HeatTreatModel.temperFor(d, 150));
		assertEquals(Temper.STRAW, HeatTreatModel.temperFor(d, 220));
		assertEquals(Temper.BRONZE, HeatTreatModel.temperFor(d, 250));
		assertEquals(Temper.PURPLE, HeatTreatModel.temperFor(d, 280));
		assertEquals(Temper.BLUE, HeatTreatModel.temperFor(d, 320));
	}

	/** Heats a quenched tool tick by tick the way a lit forge does and counts the ticks it shows each colour. */
	@Test
	void everyTemperColourLastsAtLeastASecondInALitForge() {
		Map<Temper, Integer> ticks = new EnumMap<>(Temper.class);
		float t = 20F;
		for (int i = 0; i < 20_000 && t <= d.temperMax; i++) {
			int tau = HeatTreatModel.heatTau(d, State.QUENCHED, false, t);
			t = (float) HeatTreatModel.heat(t, 1, tau, d.forgeMax);
			if (t <= d.temperMax) {
				ticks.merge(HeatTreatModel.temperFor(d, t), 1, Integer::sum);
			}
		}
		assertTrue(t > d.temperMax, "it gets past the temper range: " + t);
		for (Temper c : new Temper[] {Temper.STRAW, Temper.BRONZE, Temper.PURPLE, Temper.BLUE}) {
			assertTrue(ticks.getOrDefault(c, 0) >= 20, c + " shows for " + ticks.get(c) + " ticks");
		}
	}

	@Test
	void onlyHardenedSteelHeatsSlowly() {
		assertEquals(d.temperHeatTicks, HeatTreatModel.heatTau(d, State.QUENCHED, false, 250));
		assertEquals(d.temperHeatTicks, HeatTreatModel.heatTau(d, State.TEMPERED, false, 250));
		assertEquals(d.forgeHeatTicks, HeatTreatModel.heatTau(d, State.QUENCHED, false, d.temperMax + 1));
		assertEquals(d.forgeHeatTicks, HeatTreatModel.heatTau(d, State.AS_FORGED, false, 250));
		assertEquals(d.forgeHeatTicks, HeatTreatModel.heatTau(d, State.ANNEALED, false, 250));
		assertEquals(d.forgeHeatTicks, HeatTreatModel.heatTau(d, State.QUENCHED, true, 250));
		assertTrue(d.temperHeatTicks > d.forgeHeatTicks);
		assertTrue(HeatTreatModel.temperWatch(d, State.QUENCHED, false, d.temperStraw));
		assertFalse(HeatTreatModel.temperWatch(d, State.AS_FORGED, false, d.temperStraw));
		assertFalse(HeatTreatModel.temperWatch(d, State.QUENCHED, false, 20));
	}

	@Test
	void pastTheTemperRangeIsOverTempered() {
		assertFalse(HeatTreatModel.overTempered(d, d.temperBlue + 10));
		assertFalse(HeatTreatModel.overTempered(d, d.temperMax));
		assertTrue(HeatTreatModel.overTempered(d, d.temperMax + 1));
		assertTrue(d.temperMax < d.hardenAbove, "over-tempering happens before the steel hardens again");
	}

	@Test
	void loadedDataReplacesTheJarCopyUntilReset() {
		SteelData tuned = SteelData.fromJar();
		tuned.temperMax = 555;
		var oneAlloy = java.util.List.of(new AlloyLogic.Alloy("bronze", Map.of("copper", 1, "tin", 1), "heat_treat:bronze_ingot", 2));
		try {
			SteelData.use(tuned);
			AlloyLogic.use(oneAlloy);
			assertEquals(555, SteelData.get().temperMax);
			assertEquals(1, AlloyLogic.get().size());
		} finally {
			SteelData.use(null);
			AlloyLogic.use(null);
		}
		assertEquals(SteelData.fromJar().temperMax, SteelData.get().temperMax);
		assertEquals(AlloyLogic.fromJar().size(), AlloyLogic.get().size());
	}

	/** The hot tool models (from GLOWS in tools/gen_heat_treat.py) switch exactly where the forge's glow names change. */
	@Test
	void glowThresholdsMatchTheItemModels() throws Exception {
		try (var in = getClass().getResourceAsStream("/assets/heat_treat/items/steel_pickaxe.json")) {
			assertNotNull(in, "steel pickaxe item model on the classpath");
			var root = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
					.getAsJsonObject().getAsJsonObject("model");
			var entries = root.getAsJsonArray("entries");
			assertEquals(HeatTreatModel.GLOW_STARTS.length, entries.size());
			for (int i = 0; i < entries.size(); i++) {
				var e = entries.get(i).getAsJsonObject();
				int threshold = e.get("threshold").getAsInt();
				assertEquals(HeatTreatModel.GLOW_STARTS[i], threshold);
				String glow = HeatTreatModel.glow(threshold);
				assertNotEquals(glow, HeatTreatModel.glow(threshold - 1), "glow changes at " + threshold);
				assertTrue(e.getAsJsonObject("model").get("model").getAsString().endsWith("_" + glow), glow + " model at " + threshold);
				assertEquals(threshold, HeatTreatModel.glowStart(threshold + 10));
			}
		}
		assertEquals(0, HeatTreatModel.glowStart(HeatTreatModel.GLOW_STARTS[0] - 1));
		assertEquals("none", HeatTreatModel.glow(HeatTreatModel.GLOW_STARTS[0] - 1));
	}

	@Test
	void effectsStayInTheirRanges() {
		assertEquals(0.7, HeatTreatModel.speedMultiplier(0), 1e-9);
		assertEquals(1.3, HeatTreatModel.speedMultiplier(100), 1e-9);
		assertEquals(1.0, HeatTreatModel.speedMultiplier(50), 1e-9);
		assertEquals(0.6, HeatTreatModel.durabilityMultiplier(0), 1e-9);
		assertEquals(1.5, HeatTreatModel.durabilityMultiplier(100), 1e-9);
		assertEquals(1.0, HeatTreatModel.attackBonus(85), 1e-9);
		assertEquals(0.0, HeatTreatModel.attackBonus(40), 1e-9);
	}

	@Test
	void waterCracksHighCarbonMoreThanOil() {
		assertEquals(0.20, HeatTreatModel.crackChance(d, Carbon.HIGH, Medium.WATER), 1e-9);
		assertEquals(0.05, HeatTreatModel.crackChance(d, Carbon.HIGH, Medium.OIL), 1e-9);
		assertEquals(0.0, HeatTreatModel.crackChance(d, Carbon.LOW, Medium.WATER), 1e-9);
		assertTrue(HeatTreatModel.chipChance(d, Carbon.HIGH, State.QUENCHED, Temper.NONE)
				> HeatTreatModel.chipChance(d, Carbon.HIGH, State.TEMPERED, Temper.BLUE));
	}

	@Test
	void coolingCurves() {
		// about 9 seconds in air from 900 C before it's too cool to harden
		double t = HeatTreatModel.cool(900, 170, d.airTicks);
		assertTrue(t > d.critical && HeatTreatModel.cool(900, 190, d.airTicks) < d.critical);
		assertEquals("cherry_red", HeatTreatModel.glow(760));
		assertEquals("yellow", HeatTreatModel.glow(950));
		assertTrue(HeatTreatModel.heat(20, 600, d.forgeHeatTicks, d.forgeMax) > d.hardenAbove);
	}

	@Test
	void alloyRatios() {
		var list = AlloyLogic.get();
		var m = AlloyLogic.match(Map.of("copper", 6, "tin", 2), list).orElseThrow();
		assertEquals("bronze", m.alloy().name());
		assertEquals(8, m.ingots());
		assertTrue(AlloyLogic.match(Map.of("copper", 5, "tin", 2), list).isEmpty());
		assertEquals("high_carbon_steel", AlloyLogic.match(Map.of("iron", 16, "coal", 6), list).orElseThrow().alloy().name());
		assertEquals("mild_steel", AlloyLogic.match(Map.of("iron", 8, "coal", 1), list).orElseThrow().alloy().name());
		assertEquals("stainless_steel", AlloyLogic.match(Map.of("steel", 7, "chromium", 2, "nickel", 1), list).orElseThrow().alloy().name());
		assertEquals("bronze", AlloyLogic.closest(Map.of("copper", 5, "tin", 2), list).orElseThrow().name());
		assertTrue(AlloyLogic.match(Map.of(), list).isEmpty());
	}
}
