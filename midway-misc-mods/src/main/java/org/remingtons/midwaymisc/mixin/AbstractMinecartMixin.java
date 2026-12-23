package org.remingtons.midwaymisc.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.net.ServerPresence;
import org.remingtons.midwaymisc.logic.RailShapeLite;
import org.remingtons.midwaymisc.physics.CartState;
import org.remingtons.midwaymisc.physics.GapCrossing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin implements CartState {
	@Unique private BlockPos midwayMisc$lastRailPos;
	@Unique private RailShapeLite midwayMisc$lastRailShape;
	@Unique private int midwayMisc$railsSinceBridge = 1000;
	@Unique private CartState.Bridge midwayMisc$bridge;
	@Unique private double[] midwayMisc$lastFront;

	/** Use vanilla's newer minecart physics in every world, without the experiment. Must match on client and server. */
	@Inject(method = "useExperimentalMovement", at = @At("HEAD"), cancellable = true)
	private static void midwayMisc$forceNewPhysics(Level level, CallbackInfoReturnable<Boolean> cir) {
		// On the client, only when the server runs this mod too; on a vanilla server, vanilla decides.
		if (Configs.get().forceNewPhysics && (!level.isClientSide() || ServerPresence.moddedServer())) {
			cir.setReturnValue(true);
		}
	}

	/** Remember the rail under the cart each sub-step, for gap bridging. */
	@Inject(method = "makeStepAlongTrack", at = @At("HEAD"))
	private void midwayMisc$recordStep(BlockPos pos, RailShape shape, double movementLeft, CallbackInfoReturnable<Double> cir) {
		midwayMisc$recordRail(pos.immutable(), RailShapeLite.byName(shape.name()));
		midwayMisc$bridge = null;
	}

	/** Off the rails: maybe cross a single missing rail instead of vanilla's off-track movement. */
	@Inject(method = "comeOffTrack", at = @At("HEAD"), cancellable = true)
	private void midwayMisc$bridgeGap(ServerLevel level, CallbackInfo ci) {
		if (GapCrossing.handleOffTrack((AbstractMinecart) (Object) this, level, Configs.get())) {
			ci.cancel();
		}
	}

	@Override
	public BlockPos midwayMisc$lastRailPos() {
		return midwayMisc$lastRailPos;
	}

	@Override
	public RailShapeLite midwayMisc$lastRailShape() {
		return midwayMisc$lastRailShape;
	}

	@Override
	public void midwayMisc$recordRail(BlockPos pos, RailShapeLite shape) {
		if (pos == null) {
			midwayMisc$lastRailPos = null;
			midwayMisc$lastRailShape = null;
			midwayMisc$railsSinceBridge = 0;
			return;
		}
		if (!pos.equals(midwayMisc$lastRailPos)) {
			midwayMisc$railsSinceBridge++;
		}
		midwayMisc$lastRailPos = pos;
		midwayMisc$lastRailShape = shape;
	}

	@Override
	public int midwayMisc$railsSinceBridge() {
		return midwayMisc$railsSinceBridge;
	}

	@Override
	public CartState.Bridge midwayMisc$bridge() {
		return midwayMisc$bridge;
	}

	@Override
	public void midwayMisc$setBridge(CartState.Bridge bridge) {
		midwayMisc$bridge = bridge;
	}

	@Override
	public double[] midwayMisc$lastFront() {
		return midwayMisc$lastFront;
	}

	@Override
	public void midwayMisc$setLastFront(double[] front) {
		midwayMisc$lastFront = front;
	}
}
