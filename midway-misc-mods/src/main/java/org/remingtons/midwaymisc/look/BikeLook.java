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
import org.remingtons.midwaymisc.poly.Poly;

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
	private double lastX = Double.NaN;
	private double lastZ = Double.NaN;
	/** Degrees between where the bike points and where it is going. */
	private float headingOffset;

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
			body.setItem(Poly.displayModel("dirt_bike", null, color));
		}
		float yaw = bike.getYRot();
		// a plain game slides a horse sideways on A and D; point the bike the way it is really going, so a slide reads
		// as the bike carving a turn (backing up keeps it facing forward)
		double dx = Double.isNaN(lastX) ? 0 : bike.getX() - lastX;
		double dz = Double.isNaN(lastZ) ? 0 : bike.getZ() - lastZ;
		lastX = bike.getX();
		lastZ = bike.getZ();
		double moved = Math.hypot(dx, dz);
		float targetOffset = 0;
		if (moved > 0.03) {
			float heading = (float) Math.toDegrees(Math.atan2(-dx, dz));
			targetOffset = Mth.wrapDegrees(heading - yaw);
			if (Math.abs(targetOffset) > 90) {
				targetOffset = Mth.wrapDegrees(targetOffset + 180);
			}
			targetOffset = Math.max(-30F, Math.min(30F, targetOffset));
		}
		headingOffset += (targetOffset - headingOffset) * 0.5F;
		float turn = Float.isNaN(lastYaw) ? 0 : Mth.wrapDegrees(yaw + headingOffset - lastYaw);
		float target = (float) BikeMath.lean(turn, moved, Configs.get().bikeTopSpeed);
		lean += (target - lean) * 0.35F;
		lastYaw = yaw + headingOffset;
		// the display turns with its own yaw, which the rider's game also sets to the horse's while riding; keep it at
		// the bike's yaw, then turn the model (front +X) a quarter turn plus the heading offset, and lean it
		body.setYaw(yaw);
		body.setLeftRotation(new Quaternionf().rotateY((float) Math.toRadians(-headingOffset)).rotateY((float) (-Math.PI / 2))
				.rotateX((float) Math.toRadians(lean)));
	}
}
