package org.remingtons.midwaymisc.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.config.RoadsterConfig;
import org.remingtons.midwaymisc.logic.SpeedMath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NewMinecartBehavior.class)
public abstract class NewMinecartBehaviorMixin {
	/** Top speed from our config instead of the experiment's game rule, with a lower cap on curves. */
	@Inject(method = "getMaxSpeed", at = @At("HEAD"), cancellable = true)
	private void midwayMisc$maxSpeed(ServerLevel level, CallbackInfoReturnable<Double> cir) {
		AbstractMinecart cart = ((MinecartBehaviorAccessor) this).midwayMisc$getMinecart();
		RoadsterConfig cfg = Configs.get();
		cir.setReturnValue(SpeedMath.limitFor(midwayMisc$onCurve(cart), cfg.speedMultiplier, cfg.curveSpeedMultiplier, cart.isInWater()));
	}

	/** Scale the powered-rail push so carts reach the higher top speed in a sensible distance. */
	@ModifyConstant(method = "calculateBoostTrackSpeed", constant = @Constant(doubleValue = 0.06))
	private double midwayMisc$boost(double original) {
		return original * Configs.get().poweredRailBoost;
	}

	private static boolean midwayMisc$onCurve(AbstractMinecart cart) {
		BlockPos pos = cart.getCurrentBlockPosOrRailBelow();
		BlockState state = cart.level().getBlockState(pos);
		if (!(state.getBlock() instanceof BaseRailBlock rail)) {
			return false;
		}
		RailShape shape = state.getValue(rail.getShapeProperty());
		return shape == RailShape.NORTH_EAST || shape == RailShape.NORTH_WEST || shape == RailShape.SOUTH_EAST || shape == RailShape.SOUTH_WEST;
	}
}
