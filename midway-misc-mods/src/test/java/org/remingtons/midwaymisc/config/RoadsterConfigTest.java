package org.remingtons.midwaymisc.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RoadsterConfigTest {
	@Test
	void defaults() {
		RoadsterConfig c = new RoadsterConfig();
		assertEquals(3.0, c.speedMultiplier);
		assertEquals(1, c.maxGapBlocks);
		assertTrue(c.roadsterModel);
	}

	@Test
	void clampsOutOfRange() {
		RoadsterConfig c = RoadsterConfig.fromJson("{\"speedMultiplier\": 99, \"maxGapBlocks\": 7, \"greetRadius\": 0.1}");
		assertEquals(5.0, c.speedMultiplier);
		assertEquals(1, c.maxGapBlocks);
		assertEquals(1.5, c.greetRadius);
	}

	@Test
	void everyNumericSettingHasARangeHoldingItsDefault() throws Exception {
		RoadsterConfig c = new RoadsterConfig();
		java.util.Set<String> numeric = new java.util.HashSet<>();
		for (java.lang.reflect.Field f : RoadsterConfig.class.getFields()) {
			if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getName().equals("configVersion")) {
				continue;
			}
			if (f.getType() == int.class || f.getType() == double.class) {
				numeric.add(f.getName());
				RoadsterConfig.Range r = RoadsterConfig.range(f.getName());
				double v = ((Number) f.get(c)).doubleValue();
				assertTrue(r != null && v >= r.min() && v <= r.max(), f.getName() + "'s default should be inside its range");
			}
		}
		assertEquals(numeric, RoadsterConfig.rangedSettings(), "the range table should name exactly the numeric settings");
	}

	@Test
	void describesRangesAndClampedChanges() {
		assertEquals("1.5 to 6.0", RoadsterConfig.range("greetRadius").describe(false));
		assertEquals("2 to 60", RoadsterConfig.range("greetCooldownSeconds").describe(true));
		assertEquals("greetRadius is now 6.0 (allowed range 1.5 to 6.0)", RoadsterConfig.describeChange("greetRadius", 20.0, 6.0));
		assertEquals("greetCooldownSeconds is now 2 (allowed range 2 to 60)", RoadsterConfig.describeChange("greetCooldownSeconds", 0, 2));
		assertEquals("greetRadius is now 4.0", RoadsterConfig.describeChange("greetRadius", 4.0, 4.0));
		assertEquals("twoSeats is now true", RoadsterConfig.describeChange("twoSeats", true, true));
	}

	@Test
	void brokenJsonFallsBackToDefaults() {
		RoadsterConfig c = RoadsterConfig.fromJson("{not json");
		assertEquals(3.0, c.speedMultiplier);
	}

	@Test
	void loadWritesDefaultsAndFixesBadFiles(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("config/midway_misc.json");
		RoadsterConfig c = RoadsterConfig.load(f);
		assertTrue(Files.exists(f));
		assertEquals(3.0, c.speedMultiplier);
		Files.writeString(f, "{\"speedMultiplier\": 0}");
		RoadsterConfig fixed = RoadsterConfig.load(f);
		assertEquals(1.0, fixed.speedMultiplier);
		assertTrue(Files.readString(f).contains("\"speedMultiplier\": 1.0"));
	}

	@Test
	void migrateFromVersionOne() {
		RoadsterConfig c = new RoadsterConfig();
		c.configVersion = 1;
		c.bikeHopHeight = 1.0;
		c.twoSeats = true;
		c.bikePassenger = true;
		c.speedMultiplier = 4.0;
		assertTrue(c.migrate(1));
		assertEquals(2.25, c.bikeHopHeight, "bikes hop at least two blocks");
		assertFalse(c.twoSeats, "second seats go off for plain games");
		assertFalse(c.bikePassenger);
		assertEquals(4.0, c.speedMultiplier, "other settings are kept");
		assertEquals(RoadsterConfig.CURRENT_VERSION, c.configVersion);
		assertFalse(c.migrate(RoadsterConfig.CURRENT_VERSION), "nothing to do on a current file");
	}

	@Test
	void migrateKeepsAHigherHop() {
		RoadsterConfig c = new RoadsterConfig();
		c.bikeHopHeight = 3.0;
		c.migrate(1);
		assertEquals(3.0, c.bikeHopHeight);
	}

	@Test
	void loadMigratesAFileWithoutAVersion(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("midway_misc.json");
		Files.writeString(f, "{\"twoSeats\": true, \"bikeHopHeight\": 1.5, \"greetRadius\": 4.0}");
		RoadsterConfig c = RoadsterConfig.load(f);
		assertFalse(c.twoSeats);
		assertEquals(2.25, c.bikeHopHeight);
		assertEquals(4.0, c.greetRadius);
		assertTrue(Files.readString(f).contains("\"configVersion\": " + RoadsterConfig.CURRENT_VERSION), "the file is rewritten as current");
	}

	@Test
	void aBadVersionFallsBackToDefaultsInsteadOfThrowing(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("midway_misc.json");
		for (String bad : new String[] {"{\"configVersion\": \"two\"}", "{\"configVersion\": null}", "{\"configVersion\": {}}", "[1, 2]", ""}) {
			Files.writeString(f, bad);
			RoadsterConfig c = RoadsterConfig.load(f);
			assertEquals(3.0, c.speedMultiplier, "defaults for " + bad);
			assertTrue(Files.readString(f).contains("\"configVersion\": " + RoadsterConfig.CURRENT_VERSION), "rewritten for " + bad);
		}
	}

	@Test
	void anUnreadableFileIsKeptBeforeItIsReset(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("midway_misc.json");
		Files.writeString(f, "{\"speedMultiplier\": 4.5,");
		RoadsterConfig.load(f);
		try (var files = Files.list(dir)) {
			Path bad = files.filter(p -> p.getFileName().toString().startsWith("midway_misc.json.bad-")).findFirst().orElseThrow();
			assertEquals("{\"speedMultiplier\": 4.5,", Files.readString(bad), "the operator's broken file is kept as it was");
		}
		assertFalse(Files.exists(dir.resolve("midway_misc.json.tmp")), "no temporary file is left behind");
	}
}
