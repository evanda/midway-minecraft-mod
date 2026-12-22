package org.remingtons.midwaymisc.mixin;

import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import org.remingtons.midwaymisc.config.Configs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
	/** Use vanilla's newer minecart physics in every world, without the experiment. Must match on client and server. */
	@Inject(method = "useExperimentalMovement", at = @At("HEAD"), cancellable = true)
	private static void midwayMisc$forceNewPhysics(Level level, CallbackInfoReturnable<Boolean> cir) {
		if (Configs.get().forceNewPhysics) {
			cir.setReturnValue(true);
		}
	}
}
