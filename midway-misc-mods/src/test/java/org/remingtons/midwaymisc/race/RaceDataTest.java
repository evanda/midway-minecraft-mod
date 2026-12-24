package org.remingtons.midwaymisc.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RaceDataTest {
	private static RaceData.Course course(String name) {
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = "minecraft:overworld";
		c.cx = 1;
		c.cy = 64;
		c.cz = -3;
		c.laps = 3;
		c.vehicles = RaceData.Vehicles.BIKE;
		c.gates.add(new RaceData.Gate(5, 65, -3, "east"));
		c.gates.add(new RaceData.Gate(20, 65, 4, "south"));
		c.boards.add(new RaceData.Gate(2, 64, -1, "minecraft:overworld"));
		return c;
	}

	@Test
	void missingFileStartsEmpty(@TempDir Path dir) {
		RaceData d = RaceData.load(dir.resolve("data/midway_misc_races.json"));
		assertTrue(d.courses.isEmpty());
		assertTrue(d.times.isEmpty());
	}

	@Test
	void saveAndLoadRoundTrip(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("data/midway_misc_races.json");
		RaceData d = RaceData.load(f);
		d.courses.put("loop", course("loop"));
		d.record("loop", "bike", "uuid-a", "Ann", 400);
		d.record("loop", "roadster", "uuid-b", "Bo", 350);
		d.save();
		assertTrue(Files.exists(f));
		assertFalse(Files.exists(f.resolveSibling(f.getFileName() + ".tmp")), "the temporary file is moved into place");

		RaceData back = RaceData.load(f);
		RaceData.Course c = back.courses.get("loop");
		assertEquals("loop", c.name);
		assertEquals(3, c.laps);
		assertEquals(RaceData.Vehicles.BIKE, c.vehicles);
		assertEquals(2, c.gates.size());
		assertEquals("south", c.gates.get(1).facing);
		assertEquals(1, c.boards.size());
		assertTrue(back.courseAt("minecraft:overworld", 1, 64, -3).isPresent());
		List<RaceData.Row> top = back.top("loop", 10);
		assertEquals(2, top.size());
		assertEquals("Bo", top.get(0).name());
		assertEquals(350, top.get(0).ticks());
		assertEquals("Ann", top.get(1).name());
	}

	@Test
	void corruptFileIsKeptAsideAndDataStartsEmpty(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("midway_misc_races.json");
		Files.writeString(f, "{\"courses\": {not json");
		RaceData d = RaceData.load(f);
		assertTrue(d.courses.isEmpty());
		assertTrue(d.times.isEmpty());
		assertFalse(Files.exists(f), "the unreadable file is moved, not left to be overwritten");
		try (Stream<Path> files = Files.list(dir)) {
			List<Path> bad = files.filter(p -> p.getFileName().toString().startsWith("midway_misc_races.json.bad-")).toList();
			assertEquals(1, bad.size());
			assertEquals("{\"courses\": {not json", Files.readString(bad.get(0)));
		}
		// saving afterwards writes a fresh file next to the kept one
		d.courses.put("new", course("new"));
		d.save();
		assertTrue(RaceData.load(f).courses.containsKey("new"));
	}

	@Test
	void fileThatCantBeReadOrMovedIsNeverSavedOver(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("midway_misc_races.json");
		String original = "{\"courses\": {}, \"times\": {}}";
		Files.writeString(f, original);
		Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("---------"));
		Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("r-xr-xr-x"));
		RaceData d;
		try {
			// root reads and moves anything, so there is nothing to test there
			assumeFalse(Files.isReadable(f), "running as root: file permissions aren't enforced");
			d = RaceData.load(f);
		} finally {
			Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwxr-xr-x"));
		}
		assertTrue(d.courses.isEmpty());
		assertTrue(Files.exists(f), "the file couldn't be moved aside");
		d.courses.put("new", course("new"));
		d.save();
		Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-r--r--"));
		assertEquals(original, Files.readString(f), "a file that couldn't be read is never saved over");
		assertFalse(Files.exists(f.resolveSibling(f.getFileName() + ".tmp")), "nothing was even started");
	}

	@Test
	void recordKeepsOnlyEachPlayersBest() {
		RaceData d = new RaceData();
		assertTrue(d.record("c", "bike", "u", "Ann", 500));
		assertFalse(d.record("c", "bike", "u", "Ann", 600), "a slower run isn't a new best");
		assertTrue(d.record("c", "bike", "u", "Ann", 450));
		assertEquals(1, d.top("c", 10).size());
		assertEquals(450, d.top("c", 10).get(0).ticks());
		assertTrue(d.hasTime("c", "bike", "u"));
		assertFalse(d.hasTime("c", "roadster", "u"));
	}

	@Test
	void removingACourseDropsItsTimes() {
		RaceData d = new RaceData();
		d.courses.put("c", course("c"));
		d.record("c", "bike", "u", "Ann", 500);
		d.removeCourse("c");
		assertFalse(d.courses.containsKey("c"));
		assertTrue(d.top("c", 10).isEmpty());
		assertEquals("course1", d.freshName());
	}
}
