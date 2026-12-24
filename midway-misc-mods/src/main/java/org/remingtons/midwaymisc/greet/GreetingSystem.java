package org.remingtons.midwaymisc.greet;

import org.remingtons.midwaymisc.look.CartLook;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.config.RoadsterConfig;
import org.remingtons.midwaymisc.logic.PassDetector;

/** The headlight greeting: spots roadsters passing each other and flashes both sets of headlights (CartLook). */
public final class GreetingSystem {
	/** Called on every greeting, after both carts flash. For tests. */
	public interface Listener {
		void greeted(ServerLevel level, Minecart a, Minecart b);
	}

	public static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
	private static final Map<ServerLevel, PassDetector> DETECTORS = new WeakHashMap<>();

	private GreetingSystem() {
	}

	static PassDetector.Params paramsFrom(RoadsterConfig cfg) {
		PassDetector.Params d = PassDetector.Params.defaults();
		return new PassDetector.Params(cfg.greetRadius, d.maxDy(), d.minSpeedBps(), cfg.greetCooldownSeconds * 20L,
				d.cartCooldownTicks());
	}

	/** Riders holding Space last tick, and when each may flash again. */
	private static final Set<java.util.UUID> JUMP_HELD = new java.util.HashSet<>();
	private static final Map<java.util.UUID, Long> FLASH_READY = new HashMap<>();
	private static final long FLASH_COOLDOWN_TICKS = 30;

	/**
	 * A roadster's driver flashes the headlights by pressing Space (jump), which a plain game still sends to the server
	 * while riding a minecart, where it otherwise does nothing. Passengers can't, and nobody can while the greeting is
	 * switched off.
	 */
	static void flashOnSpace(ServerLevel level, boolean enabled) {
		long tick = level.getGameTime();
		for (ServerPlayer p : level.players()) {
			java.util.UUID id = p.getUUID();
			boolean jump = p.getLastClientInput().jump();
			boolean pressed = jump && !JUMP_HELD.contains(id);
			if (jump) {
				JUMP_HELD.add(id);
			} else {
				JUMP_HELD.remove(id);
			}
			if (enabled && pressed && p.getVehicle() instanceof Minecart cart && cart.getFirstPassenger() == p
					&& FLASH_READY.getOrDefault(id, Long.MIN_VALUE) <= tick) {
				FLASH_READY.put(id, tick + FLASH_COOLDOWN_TICKS);
				CartLook.greet(cart);
			}
		}
		if (tick % 20 == 0) {
			// players who left (or whose cooldown is over) need no entry
			var players = level.getServer().getPlayerList();
			JUMP_HELD.removeIf(id -> players.getPlayer(id) == null);
			FLASH_READY.entrySet().removeIf(e -> e.getValue() <= tick || players.getPlayer(e.getKey()) == null);
		}
	}

	public static void tick(ServerLevel level) {
		RoadsterConfig cfg = Configs.get();
		flashOnSpace(level, cfg.headlightGreeting);
		if (!cfg.headlightGreeting) {
			return;
		}
		PassDetector.Params params = paramsFrom(cfg);
		PassDetector detector = DETECTORS.get(level);
		if (detector == null || !detector.params().equals(params)) {
			detector = new PassDetector(params);
			DETECTORS.put(level, detector);
		}
		long tick = level.getGameTime();
		List<? extends Minecart> carts = level.getEntities(EntityTypeTest.forClass(Minecart.class),
				c -> c.isAlive() && CartLook.isRoadster(c) && (!cfg.greetRequiresRider || !c.getPassengers().isEmpty()));
		if (carts.size() >= 2) {
			// bucket by cell so a busy server doesn't compare every pair
			double cell = Math.max(1.0, params.radius());
			Map<Long, List<Minecart>> grid = new HashMap<>();
			for (Minecart c : carts) {
				grid.computeIfAbsent(cellKey((int) Math.floor(c.getX() / cell), (int) Math.floor(c.getZ() / cell)),
						k -> new ArrayList<>()).add(c);
			}
			for (Minecart a : carts) {
				int cx = (int) Math.floor(a.getX() / cell);
				int cz = (int) Math.floor(a.getZ() / cell);
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						List<Minecart> near = grid.get(cellKey(cx + dx, cz + dz));
						if (near == null) {
							continue;
						}
						for (Minecart b : near) {
							if (b.getId() <= a.getId()) {
								continue;
							}
							if (detector.observe(sample(a), sample(b), tick)) {
								greet(level, a, b);
							}
						}
					}
				}
			}
		}
		detector.prune(tick);
	}

	private static long cellKey(int x, int z) {
		return ((long) x << 32) | (z & 0xffffffffL);
	}

	private static PassDetector.Sample sample(Minecart c) {
		Vec3 v = c.getDeltaMovement();
		return new PassDetector.Sample(c.getId(), c.getX(), c.getY(), c.getZ(), v.x, v.z);
	}

	private static void greet(ServerLevel level, Minecart a, Minecart b) {
		CartLook.greet(a);
		CartLook.greet(b);
		for (Listener l : LISTENERS) {
			l.greeted(level, a, b);
		}
	}
}
