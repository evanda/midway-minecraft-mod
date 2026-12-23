package org.remingtons.midwaymisc.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The horse flags field, so the dirt bike can tell plain games its stand-in horse is tame. */
@Mixin(AbstractHorse.class)
public interface AbstractHorseAccessor {
	@Accessor("DATA_ID_FLAGS")
	static EntityDataAccessor<Byte> midwayMisc$flags() {
		throw new AssertionError();
	}
}
