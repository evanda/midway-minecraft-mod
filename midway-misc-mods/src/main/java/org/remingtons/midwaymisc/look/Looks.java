package org.remingtons.midwaymisc.look;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;

/** Gives minecarts and dirt bikes their looks for plain games as they load on the server. */
public final class Looks {
	private Looks() {
	}

	public static void onLoad(Entity entity, ServerLevel level) {
		if (entity instanceof DirtBikeEntity bike) {
			BikeLook.attach(bike);
		} else {
			CartLook.attach(entity, level);
		}
	}
}
