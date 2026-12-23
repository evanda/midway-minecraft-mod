package org.remingtons.midwaymisc.physics;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.logic.Facing;
import org.remingtons.midwaymisc.logic.RailShapeLite;

/** Seat placement shared by server and client. */
public final class Seats {
	public static final double SPACING = 4.5 / 16.0; // seat centers in the model are 4.5 px either side
	public static final double LOWER = 2.0 / 16.0;

	private Seats() {
	}

	/** The car's front, following movement and held while stopped. */
	public static double[] front(AbstractMinecart cart) {
		CartState state = (CartState) cart;
		Vec3 v = cart.getDeltaMovement();
		double lookX = 0;
		double lookZ = 0;
		List<Entity> riders = cart.getPassengers();
		if (!riders.isEmpty()) {
			Vec3 look = riders.getFirst().getLookAngle();
			lookX = look.x;
			lookZ = look.z;
		}
		RailShapeLite rail = McRailView.shapeOf(cart.level().getBlockState(cart.blockPosition()));
		if (rail != null) {
			double[] along = Facing.alongRail(rail.connections(), lookX, lookZ);
			lookX = along[0];
			lookZ = along[1];
		}
		double[] f = Facing.resolve(v.x, v.z, state.midwayMisc$lastFront(), lookX, lookZ);
		state.midwayMisc$setLastFront(f);
		return f;
	}

	public static Vec3 offset(AbstractMinecart cart, Entity passenger) {
		List<Entity> riders = cart.getPassengers();
		int seat = Math.max(0, riders.indexOf(passenger));
		double[] o = Facing.seatOffset(front(cart), seat, riders.size(), SPACING);
		return new Vec3(o[0], -LOWER, o[1]);
	}
}
