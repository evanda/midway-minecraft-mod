package org.remingtons.midwaymisc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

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

	/** Clamp every value into its allowed range. Returns true if anything changed. */
	public boolean clamp() {
		RoadsterConfig before = copy();
		speedMultiplier = clamp(speedMultiplier, 1.0, 5.0);
		curveSpeedMultiplier = clamp(curveSpeedMultiplier, 1.0, 5.0);
		poweredRailBoost = clamp(poweredRailBoost, 1.0, 4.0);
		maxGapBlocks = (int) clamp(maxGapBlocks, 0, 1);
		minBridgeSpeed = clamp(minBridgeSpeed, 0.5, 10.0);
		greetRadius = clamp(greetRadius, 1.5, 6.0);
		greetCooldownSeconds = (int) clamp(greetCooldownSeconds, 2, 60);
		bikeTopSpeed = clamp(bikeTopSpeed, 6.0, 24.0);
		bikeTurnDegrees = clamp(bikeTurnDegrees, 0.0, 15.0);
		bikeHopHeight = clamp(bikeHopHeight, 0.0, 3.0);
		raceIdleTimeoutMinutes = (int) clamp(raceIdleTimeoutMinutes, 2, 60);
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

	/** Load from disk, writing the file back when it was missing, broken or out of range. */
	public static RoadsterConfig load(Path file) {
		RoadsterConfig cfg = null;
		boolean rewrite = true;
		if (Files.exists(file)) {
			try (Reader r = Files.newBufferedReader(file)) {
				com.google.gson.JsonObject json = com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
				cfg = GSON.fromJson(json, RoadsterConfig.class);
				int version = json.has("configVersion") ? json.get("configVersion").getAsInt() : 1;
				rewrite = cfg.migrate(version);
			} catch (IOException | JsonParseException | IllegalStateException e) {
				cfg = null;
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

	public void save(Path file) {
		try {
			Files.createDirectories(file.getParent());
			try (Writer w = Files.newBufferedWriter(file)) {
				GSON.toJson(this, w);
			}
		} catch (IOException ignored) {
			// config is best effort; defaults still apply in memory
		}
	}
}
