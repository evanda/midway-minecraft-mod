package org.remingtons.midwaymisc.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.config.RoadsterConfig;
import org.remingtons.midwaymisc.logic.BlockPosLite;
import org.remingtons.midwaymisc.logic.Dir;
import org.remingtons.midwaymisc.logic.GapBridge;

/** Runs a planned crossing over one missing rail. Server only. */
public final class GapCrossing {
	private GapCrossing() {
	}

	/** Called when a cart is off its rails. Returns true if this method moved the cart (vanilla must not). */
	public static boolean handleOffTrack(AbstractMinecart cart, ServerLevel level, RoadsterConfig cfg) {
		CartState state = (CartState) cart;
		CartState.Bridge bridge = state.midwayMisc$bridge();
		if (bridge == null) {
			bridge = tryStart(cart, level, cfg, state);
			if (bridge == null) {
				return false;
			}
			state.midwayMisc$setBridge(bridge);
			for (var rider : cart.getPassengers()) {
				if (rider instanceof net.minecraft.server.level.ServerPlayer sp) {
					org.remingtons.midwaymisc.help.EventTrigger.fire(sp, "jump_gap");
				}
			}
		}
		return step(cart, state, bridge);
	}

	private static CartState.Bridge tryStart(AbstractMinecart cart, ServerLevel level, RoadsterConfig cfg, CartState state) {
		BlockPos last = state.midwayMisc$lastRailPos();
		if (last == null || state.midwayMisc$lastRailShape() == null) {
			return null;
		}
		Vec3 v = cart.getDeltaMovement();
		Dir heading = state.midwayMisc$lastRailShape().exitDirection(v.x, v.z);
		double speed = v.horizontalDistance();
		GapBridge.Plan plan = GapBridge.plan(new McRailView(level), new GapBridge.Params(cfg.gapBridging, cfg.maxGapBlocks, cfg.minBridgeSpeed),
				new BlockPosLite(last.getX(), last.getY(), last.getZ()), state.midwayMisc$lastRailShape(), heading, speed * 20.0,
				state.midwayMisc$railsSinceBridge());
		if (plan == null) {
			return null;
		}
		BlockPos target = new BlockPos(plan.target().x(), plan.target().y(), plan.target().z());
		boolean alongX = heading.dx != 0;
		double along = alongX ? cart.getX() : cart.getZ();
		// stop just inside the target block's entry edge, so vanilla takes the rail (straight, slope or curve) from its open end
		int sign = alongX ? heading.dx : heading.dz;
		double targetAlong = (alongX ? target.getX() : target.getZ()) + (sign > 0 ? 0.05 : 0.95);
		double line = (alongX ? target.getZ() : target.getX()) + 0.5;
		double targetY = cart.getY() + (plan.target().y() - plan.exitHeight());
		return new CartState.Bridge(target, heading, speed, along, targetAlong, cart.getY(), targetY, line, GapBridge.maxBridgeTicks(speed));
	}

	private static boolean step(AbstractMinecart cart, CartState state, CartState.Bridge b) {
		b.ticks++;
		if (b.ticks > b.maxTicks) {
			state.midwayMisc$setBridge(null);
			return false; // safety stop: let the cart fall
		}
		boolean alongX = b.heading.dx != 0;
		int sign = alongX ? b.heading.dx : b.heading.dz;
		double along = alongX ? cart.getX() : cart.getZ();
		double remaining = (b.targetAlong - along) * sign;
		double move = Math.min(b.speedPerTick, Math.max(remaining, 0.0));
		double newAlong = along + move * sign;
		double total = Math.abs(b.targetAlong - b.startAlong);
		double progress = total < 1.0e-6 ? 1.0 : Math.abs(newAlong - b.startAlong) / total;
		double newY = GapBridge.heightAt(b.startY, b.targetY, progress);
		double nx = alongX ? newAlong : b.line;
		double nz = alongX ? b.line : newAlong;
		Vec3 before = cart.position();
		cart.setDeltaMovement(b.heading.dx * b.speedPerTick, 0.0, b.heading.dz * b.speedPerTick);
		cart.move(MoverType.SELF, new Vec3(nx - before.x, newY - before.y, nz - before.z));
		double moved = alongX ? Math.abs(cart.getX() - before.x) : Math.abs(cart.getZ() - before.z);
		if (move > 1.0e-4 && moved < move * 0.5) {
			state.midwayMisc$setBridge(null); // blocked: vanilla takes over
			return true;
		}
		cart.setDeltaMovement(b.heading.dx * b.speedPerTick, 0.0, b.heading.dz * b.speedPerTick);
		cart.resetFallDistance();
		if (remaining <= b.speedPerTick) {
			// arrived over the target rail; vanilla picks it up next tick
			state.midwayMisc$setBridge(null);
			((CartState) cart).midwayMisc$recordRail(null, null);
		}
		return true;
	}
}
