package org.remingtons.midwaymisc.look;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.logic.BikeMath;

/**
 * Draws the dirt bike for plain games: a display entity riding the bike's stand-in horse, showing the bike model in
 * the bike's color, leaning into turns.
 */
public class BikeLook extends ElementHolder {
	/** The old entity renderer drew the model at this size. */
	private static final float MODEL_SCALE = 0.85F;

	private final DirtBikeEntity bike;
	private final ItemDisplayElement body = new ItemDisplayElement();
	private int color = -1;
	private float lean;
	private float lastYaw = Float.NaN;

	BikeLook(DirtBikeEntity bike) {
		this.bike = bike;
		body.setItemDisplayContext(ItemDisplayContext.NONE);
		body.setInterpolationDuration(2);
		body.setShadowRadius(0.45F);
		body.setShadowStrength(0.8F);
		body.setViewRange(2.0F);
		body.setScale(new Vector3f(MODEL_SCALE));
		// item displays turn their item half a turn before drawing it; undo that so the model's front stays +X
		body.setRightRotation(new Quaternionf().rotateY((float) Math.PI));
		// the display rides at the horse's seat; the model's wheels touch the ground the seat height below
		body.setTranslation(new Vector3f(0, (float) -DirtBikeEntity.SEAT_HEIGHT, 0));
		update();
		addPassengerElement(body);
	}

	static void attach(DirtBikeEntity bike) {
		EntityAttachment.ofTicking(new BikeLook(bike), bike);
	}

	/** Ticks until the bike's riders are sent again; see {@link #resendRiders()}. */
	private int resendIn = 1;

	/**
	 * A vanilla server only says who rides an entity when someone does, and a new watcher's game may not know the
	 * bike yet when this display first appears, so say that the display rides the bike a tick after anyone new
	 * starts watching, and again every few seconds in case a packet arrived out of order.
	 */
	@Override
	protected void startWatchingExtraPackets(net.minecraft.server.network.ServerGamePacketListenerImpl player,
			java.util.function.Consumer<net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>> packets) {
		super.startWatchingExtraPackets(player, packets);
		resendIn = 2;
	}

	private void resendRiders() {
		if (--resendIn <= 0) {
			resendIn = 60;
			sendPacket(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(bike));
		}
	}

	@Override
	protected void onTick() {
		resendRiders();
		update();
		body.startInterpolationIfDirty();
	}

	private void update() {
		if (bike.getColor() != color) {
			color = bike.getColor();
			body.setItem(DisplayItems.dyed("dirt_bike", color));
		}
		float yaw = bike.getYRot();
		float turn = Float.isNaN(lastYaw) ? 0 : Mth.wrapDegrees(yaw - lastYaw);
		double moved = Math.hypot(bike.getX() - bike.xo, bike.getZ() - bike.zo);
		float target = (float) BikeMath.lean(turn, moved, Configs.get().bikeTopSpeed);
		lean += (target - lean) * 0.35F;
		if (yaw != lastYaw || Math.abs(target - lean) > 0.05F) {
			lastYaw = yaw;
			// the display turns with its own yaw, which the rider's game also sets to the horse's while riding; keep
			// it at the bike's yaw, then turn the model (front +X) a quarter turn to face that way and lean it
			body.setYaw(yaw);
			body.setLeftRotation(new Quaternionf().rotateY((float) (-Math.PI / 2)).rotateX((float) Math.toRadians(lean)));
		}
	}
}
