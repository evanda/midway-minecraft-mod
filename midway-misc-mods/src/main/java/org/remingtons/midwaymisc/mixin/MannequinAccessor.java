package org.remingtons.midwaymisc.mixin;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A mannequin's skin profile and label, so Evanda's stand-in on plain games wears his skin and no "NPC" label. */
@Mixin(Mannequin.class)
public interface MannequinAccessor {
	@Accessor("DATA_PROFILE")
	static EntityDataAccessor<ResolvableProfile> midwayMisc$profile() {
		throw new AssertionError();
	}

	@Accessor("DATA_DESCRIPTION")
	static EntityDataAccessor<Optional<Component>> midwayMisc$description() {
		throw new AssertionError();
	}
}
