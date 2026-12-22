package org.remingtons.midwaymisc.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
