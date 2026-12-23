package org.remingtons.midwaymisc.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The silent flag, so the dirt bike's stand-in horse makes no hoof or neigh sounds on plain games. */
@Mixin(Entity.class)
public interface EntityAccessor {
	@Accessor("DATA_SILENT")
	static EntityDataAccessor<Boolean> midwayMisc$silent() {
		throw new AssertionError();
	}
}
