package org.remingtons.midwaymisc.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A mob's own flags, which mean something else to a mannequin and so are kept from plain games. */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("DATA_MOB_FLAGS_ID")
	static EntityDataAccessor<Byte> midwayMisc$mobFlags() {
		throw new AssertionError();
	}
}
