package org.remingtons.midwaymisc.race;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.remingtons.midwaymisc.MidwayMisc;

/** Courses and best times, saved as JSON in the world folder (data/midway_misc_races.json). */
public final class RaceData {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public enum Vehicles {
		ROADSTER, BIKE, BOTH;

		public boolean allows(String vehicle) {
			return this == BOTH || name().equalsIgnoreCase(vehicle);
		}
	}

	public static final class Gate {
		public int x, y, z;
		/** Horizontal direction riders travel through the gate: north, south, east or west. */
		public String facing;

		public Gate() {
		}

		public Gate(int x, int y, int z, String facing) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.facing = facing;
		}
	}

	public static final class Course {
		public String name;
		public String dimension;
		public int cx, cy, cz;
		public List<Gate> gates = new ArrayList<>();
		public int laps = 1;
		public Vehicles vehicles = Vehicles.BOTH;
		/**
		 * UUID of the player who placed the controller. Courses saved before owners were kept have none: only operators
		 * may change those.
		 */
		public String owner;
		/** The owner's name when they placed it, for messages. */
		public String ownerName;
		/** Leaderboards showing this course. Each one's {@code facing} holds its dimension instead. */
		public List<Gate> boards = new ArrayList<>();

		/** True if the player with this UUID placed the course's controller. */
		public boolean ownedBy(String uuid) {
			return owner != null && owner.equals(uuid);
		}
	}

	public static final class Time {
		public String player;
		public String name;
		public long ticks;

		public Time() {
		}

		public Time(String player, String name, long ticks) {
			this.player = player;
			this.name = name;
			this.ticks = ticks;
		}
	}

	public Map<String, Course> courses = new LinkedHashMap<>();
	/** course name -> vehicle ("roadster"/"bike") -> player uuid -> best time */
	public Map<String, Map<String, Map<String, Time>>> times = new LinkedHashMap<>();

	private transient Path file;
	/** True when the file couldn't be read or moved aside: saving would overwrite it, so save() refuses. */
	private transient boolean saveRefused;

	private static RaceData current;
	private static MinecraftServer currentServer;

	public static synchronized RaceData get(MinecraftServer server) {
		if (current == null || currentServer != server) {
			current = load(server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("midway_misc_races.json"));
			currentServer = server;
		}
		return current;
	}

	/**
	 * Reads courses and times from a file, or starts empty when it is missing. An unreadable file is moved aside to
	 * {@code <name>.bad-<time>} rather than left for the next save to overwrite. If it can't be moved either, nothing
	 * is ever saved over it.
	 */
	static RaceData load(Path f) {
		RaceData d = null;
		boolean stuck = false;
		if (Files.isRegularFile(f)) {
			try {
				d = GSON.fromJson(Files.readString(f), RaceData.class);
			} catch (IOException | RuntimeException e) {
				// keep the unreadable file, so the next save can't overwrite every course and time in it
				Path bad = f.resolveSibling(f.getFileName() + ".bad-" + System.currentTimeMillis());
				try {
					Files.move(f, bad);
					MidwayMisc.LOG.error("Could not read {}; moved it to {} and starting with no courses", f, bad, e);
				} catch (IOException moveFailed) {
					stuck = true;
					MidwayMisc.LOG.error("Could not read {} or move it aside; starting with no courses and saving nothing until it is fixed",
							f, e);
				}
			}
		}
		if (d == null) {
			d = new RaceData();
		}
		if (d.courses == null) {
			d.courses = new LinkedHashMap<>();
		}
		if (d.times == null) {
			d.times = new LinkedHashMap<>();
		}
		d.file = f;
		d.saveRefused = stuck;
		return d;
	}

	public static synchronized void forget() {
		current = null;
		currentServer = null;
	}

	public void save() {
		if (file == null) {
			return;
		}
		if (saveRefused) {
			MidwayMisc.LOG.error("Not saving {}: it couldn't be read, and saving would overwrite it. Fix or remove it, then restart.", file);
			return;
		}
		try {
			Files.createDirectories(file.getParent());
			// write a temporary file first, so a crash mid-save never leaves a half-written file behind
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(this));
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			MidwayMisc.LOG.error("Could not save {}", file, e);
		}
	}

	public Optional<Course> courseAt(String dimension, int x, int y, int z) {
		return courses.values().stream().filter(c -> c.dimension.equals(dimension) && c.cx == x && c.cy == y && c.cz == z).findFirst();
	}

	/** Forgets a course and every time set on it, so a new course that reuses the name starts with an empty board. */
	public void removeCourse(String name) {
		courses.remove(name);
		times.remove(name);
	}

	public String freshName() {
		for (int i = 1; ; i++) {
			String n = "course" + i;
			if (!courses.containsKey(n)) {
				return n;
			}
		}
	}

	/** True if this player already has a time on the course in this vehicle. */
	public boolean hasTime(String course, String vehicle, String uuid) {
		return times.getOrDefault(course, Map.of()).getOrDefault(vehicle, Map.of()).containsKey(uuid);
	}

	/** Records a finished run. Returns true if it is the player's new best for that course and vehicle. */
	public boolean record(String course, String vehicle, String uuid, String name, long ticks) {
		Map<String, Time> byPlayer = times.computeIfAbsent(course, k -> new LinkedHashMap<>()).computeIfAbsent(vehicle, k -> new LinkedHashMap<>());
		Time old = byPlayer.get(uuid);
		if (old != null && old.ticks <= ticks) {
			if (!old.name.equals(name)) {
				old.name = name;
			}
			return false;
		}
		byPlayer.put(uuid, new Time(uuid, name, ticks));
		save();
		return true;
	}

	public record Row(String name, String vehicle, long ticks) {
	}

	/** Best times on a course across vehicles, fastest first. */
	public List<Row> top(String course, int limit) {
		List<Row> rows = new ArrayList<>();
		Map<String, Map<String, Time>> byVehicle = times.getOrDefault(course, Map.of());
		byVehicle.forEach((vehicle, players) -> players.values().forEach(t -> rows.add(new Row(t.name, vehicle, t.ticks))));
		rows.sort(Comparator.comparingLong(Row::ticks));
		return rows.size() > limit ? rows.subList(0, limit) : rows;
	}
}
