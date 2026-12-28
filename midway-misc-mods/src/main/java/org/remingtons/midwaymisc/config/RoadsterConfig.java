package org.remingtons.midwaymisc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;

/** config/midway_misc.json. Unknown or broken files fall back to defaults; out-of-range values are clamped. */
public final class RoadsterConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** Bumped when a default changes in a way that older files should pick up; see {@link #migrate(int)}. */
	public static final int CURRENT_VERSION = 2;

	/** Which version of these settings the file was written by. Not a setting. */
	public int configVersion = CURRENT_VERSION;

	// server
	public double speedMultiplier = 3.0;
	public double curveSpeedMultiplier = 2.0;
	public double poweredRailBoost = 2.0;
	public boolean forceNewPhysics = true;
	public boolean gapBridging = true;
	public int maxGapBlocks = 1;
	public double minBridgeSpeed = 2.0;
	public boolean twoSeats = false;
	public boolean headlightGreeting = true;
	public double greetRadius = 3.0;
	public int greetCooldownSeconds = 10;
	public boolean greetRequiresRider = false;
	public double bikeTopSpeed = 16.0;
	/** Degrees a tick that A and D turn a ridden bike (and its rider's view). */
	public double bikeTurnDegrees = 4.0;
	public boolean bikePassenger = false;
	public double bikeHopHeight = 2.25;
	public int raceIdleTimeoutMinutes = 10;
	/** Draw minecarts as the roadster; false leaves them looking like plain minecarts. */
	public boolean roadsterModel = true;
	/**
	 * Send players to the copy of the resource pack on this version's GitHub release, when it's the same pack the
	 * server built, instead of serving it from the Minecraft server. False always serves it from the server.
	 */
	public boolean packFromGitHub = true;
	/** Keep one Evanda living at a pleasant spot near spawn, and bring him back if he's removed. */
	public boolean evandaAutoSpawn = true;
	/** Where releases' files are downloaded from: the pack is at {@code <packBaseUrl>/v<version>/<file>}. */
	public String packBaseUrl = "https://github.com/evanda/midway-minecraft-mod/releases/download";

	/** The allowed range of a numeric setting. */
	public record Range(double min, double max) {
		/** "1.5 to 6.0", or "2 to 60" for a whole-number setting. */
		public String describe(boolean whole) {
			return whole ? (long) min + " to " + (long) max : min + " to " + max;
		}
	}

	/** Every numeric setting's allowed range. {@link #clamp()} keeps values inside it and /midwaymisc shows it. */
	private static final Map<String, Range> RANGES = Map.ofEntries(
			Map.entry("speedMultiplier", new Range(1.0, 5.0)),
			Map.entry("curveSpeedMultiplier", new Range(1.0, 5.0)),
			Map.entry("poweredRailBoost", new Range(1.0, 4.0)),
			Map.entry("maxGapBlocks", new Range(0, 1)),
			Map.entry("minBridgeSpeed", new Range(0.5, 10.0)),
			Map.entry("greetRadius", new Range(1.5, 6.0)),
			Map.entry("greetCooldownSeconds", new Range(2, 60)),
			Map.entry("bikeTopSpeed", new Range(6.0, 24.0)),
			Map.entry("bikeTurnDegrees", new Range(0.0, 15.0)),
			Map.entry("bikeHopHeight", new Range(0.0, 3.0)),
			Map.entry("raceIdleTimeoutMinutes", new Range(2, 60)));

	/** The allowed range of the named setting, or null for one without (a yes/no setting). */
	public static Range range(String name) {
		return RANGES.get(name);
	}

	/**
	 * What /midwaymisc set says after a change: "greetRadius is now 6.0", plus "(allowed range 1.5 to 6.0)" when the
	 * value asked for was outside the range and was pulled into it.
	 */
	public static String describeChange(String name, Object asked, Object stored) {
		String msg = name + " is now " + stored;
		Range r = RANGES.get(name);
		if (r != null && !stored.equals(asked)) {
			msg += " (allowed range " + r.describe(stored instanceof Integer) + ")";
		}
		return msg;
	}

	/** The names of every setting with a range. For tests. */
	public static Set<String> rangedSettings() {
		return RANGES.keySet();
	}

	/** Clamp every value into its allowed range. Returns true if anything changed. */
	public boolean clamp() {
		RoadsterConfig before = copy();
		if (packBaseUrl == null || !(packBaseUrl.startsWith("https://") || packBaseUrl.startsWith("http://"))) {
			packBaseUrl = new RoadsterConfig().packBaseUrl;
		}
		for (Map.Entry<String, Range> e : RANGES.entrySet()) {
			Range r = e.getValue();
			try {
				Field f = RoadsterConfig.class.getField(e.getKey());
				if (f.getType() == int.class) {
					f.setInt(this, (int) clamp(f.getInt(this), r.min(), r.max()));
				} else {
					f.setDouble(this, clamp(f.getDouble(this), r.min(), r.max()));
				}
			} catch (ReflectiveOperationException ex) {
				throw new IllegalStateException("RANGES names a setting that doesn't exist: " + e.getKey(), ex);
			}
		}
		return !GSON.toJson(before).equals(GSON.toJson(this));
	}

	private static double clamp(double v, double lo, double hi) {
		if (Double.isNaN(v)) {
			return lo;
		}
		return Math.max(lo, Math.min(hi, v));
	}

	public RoadsterConfig copy() {
		return GSON.fromJson(GSON.toJson(this), RoadsterConfig.class);
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	public static RoadsterConfig fromJson(String json) {
		RoadsterConfig cfg;
		try {
			cfg = GSON.fromJson(json, RoadsterConfig.class);
		} catch (JsonParseException | IllegalStateException e) {
			cfg = null;
		}
		if (cfg == null) {
			cfg = new RoadsterConfig();
		}
		cfg.clamp();
		return cfg;
	}

	/**
	 * Load from disk, writing the file back when it was missing, broken or out of range. A file that can't be read is
	 * copied to {@code <name>.bad-<time>} first, so the operator's settings aren't lost when it is rewritten.
	 */
	public static RoadsterConfig load(Path file) {
		RoadsterConfig cfg = null;
		boolean rewrite = true;
		if (Files.exists(file)) {
			try (Reader r = Files.newBufferedReader(file)) {
				com.google.gson.JsonObject json = com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
				cfg = GSON.fromJson(json, RoadsterConfig.class);
				int version = json.has("configVersion") ? json.get("configVersion").getAsInt() : 1;
				rewrite = cfg.migrate(version);
			} catch (IOException | RuntimeException e) {
				// any bad value (a wrong type, "configVersion": "two") falls back to defaults rather than stopping the server
				cfg = null;
				keepBadCopy(file);
			}
		}
		if (cfg == null) {
			cfg = new RoadsterConfig();
			rewrite = true;
		}
		if (cfg.clamp()) {
			rewrite = true;
		}
		if (rewrite) {
			cfg.save(file);
		}
		return cfg;
	}

	/** Brings settings written by an older version up to date. Returns true if anything changed. */
	boolean migrate(int fromVersion) {
		if (fromVersion >= CURRENT_VERSION) {
			return false;
		}
		if (fromVersion < 2) {
			// 2.0.2: bikes hop at least two blocks, and second seats are off on servers for plain games (riders overlap)
			bikeHopHeight = Math.max(bikeHopHeight, 2.25);
			twoSeats = false;
			bikePassenger = false;
		}
		configVersion = CURRENT_VERSION;
		return true;
	}

	/** Copies an unreadable settings file aside before it is replaced with defaults. Best effort. */
	private static void keepBadCopy(Path file) {
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".bad-" + System.currentTimeMillis()));
		} catch (IOException | RuntimeException ignored) {
			// nothing more to do; defaults still apply
		}
	}

	public void save(Path file) {
		try {
			Files.createDirectories(file.getParent());
			// write a temporary file first, so a crash mid-save never leaves a half-written (and then reset) file
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			try (Writer w = Files.newBufferedWriter(tmp)) {
				GSON.toJson(this, w);
			}
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException ignored) {
			// config is best effort; defaults still apply in memory
		}
	}
}
