package org.remingtons.midwaymisc.client.greet;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.world.entity.Entity;
import org.remingtons.midwaymisc.logic.HeadlightAnimation;

/** Client side: which carts are flashing their headlights, by entity id, and since when (game time). */
public final class HeadlightClientState {
	private static final Int2LongMap STARTS = new Int2LongOpenHashMap();
	private static final HeadlightAnimation.Frame CLOSED = HeadlightAnimation.at(-1);

	private HeadlightClientState() {
	}

	public static void start(int entityId, long gameTime) {
		synchronized (STARTS) {
			STARTS.put(entityId, gameTime);
		}
	}

	public static void clear() {
		synchronized (STARTS) {
			STARTS.clear();
		}
	}

	public static HeadlightAnimation.Frame frame(Entity entity, float partialTicks) {
		long start;
		synchronized (STARTS) {
			if (!STARTS.containsKey(entity.getId())) {
				return CLOSED;
			}
			start = STARTS.get(entity.getId());
		}
		double t = entity.level().getGameTime() - start + partialTicks;
		HeadlightAnimation.Frame f = HeadlightAnimation.at(t);
		if (f.done()) {
			synchronized (STARTS) {
				STARTS.remove(entity.getId());
			}
		}
		return f;
	}
}
