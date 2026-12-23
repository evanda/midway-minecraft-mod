package org.remingtons.midwaymisc.client.greet;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.world.entity.Entity;
import org.remingtons.midwaymisc.logic.HeadlightAnimation;

/** Client side: which carts are flashing their headlights, by entity id, and since when (game time). */
public final class HeadlightClientState {
	/** Starts older than this many ticks are forgotten (the whole flash takes under 30). */
	private static final long FORGET_AFTER = 200;
	private static final Int2LongMap STARTS = new Int2LongOpenHashMap();
	private static final HeadlightAnimation.Frame CLOSED = HeadlightAnimation.at(-1);

	private HeadlightClientState() {
	}

	public static void start(int entityId, long gameTime) {
		synchronized (STARTS) {
			STARTS.int2LongEntrySet().removeIf(e -> e.getLongValue() < gameTime - FORGET_AFTER);
			STARTS.put(entityId, gameTime);
		}
	}

	public static void clear() {
		synchronized (STARTS) {
			STARTS.clear();
		}
	}

	/** Game time of this cart's latest flash, or -1 if none recently. */
	public static long lastStart(int entityId) {
		synchronized (STARTS) {
			return STARTS.getOrDefault(entityId, -1L);
		}
	}

	public static HeadlightAnimation.Frame frame(Entity entity, float partialTicks) {
		long start = lastStart(entity.getId());
		if (start < 0) {
			return CLOSED;
		}
		HeadlightAnimation.Frame f = HeadlightAnimation.at(entity.level().getGameTime() - start + partialTicks);
		return f.done() ? CLOSED : f;
	}
}
