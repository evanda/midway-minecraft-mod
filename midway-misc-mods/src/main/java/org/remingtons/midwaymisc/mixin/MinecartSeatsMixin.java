package org.remingtons.midwaymisc.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.physics.Seats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Two seats in the rideable minecart: a driver on the left and a passenger on the right. */
@Mixin(AbstractMinecart.class)
public abstract class MinecartSeatsMixin extends Entity {
	private MinecartSeatsMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		if ((Object) this instanceof Minecart && Configs.get().twoSeats) {
			int riders = this.getPassengers().size();
			if (riders == 0) {
				return true;
			}
			// only players take the second seat
			return riders < 2 && passenger instanceof Player;
		}
		return super.canAddPassenger(passenger);
	}

	@Inject(method = "getPassengerAttachmentPoint", at = @At("RETURN"), cancellable = true)
	private void midwayMisc$seatOffset(Entity passenger, EntityDimensions dimensions, float scale, CallbackInfoReturnable<Vec3> cir) {
		if ((Object) this instanceof Minecart cart && Configs.get().twoSeats) {
			cir.setReturnValue(cir.getReturnValue().add(Seats.offset(cart, passenger)));
		}
	}
}
