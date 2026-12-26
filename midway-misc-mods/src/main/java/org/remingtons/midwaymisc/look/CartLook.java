package org.remingtons.midwaymisc.look;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.logic.HeadlightAnimation;
import org.remingtons.midwaymisc.physics.Seats;
import org.remingtons.midwaymisc.poly.Poly;

/**
 * Draws a minecart for plain games. The server's resource pack makes vanilla's minecart body see-through; a display
 * entity riding along with the cart shows the roadster (rideable carts) or a plain cart body (every other kind).
 */
public class CartLook extends ElementHolder {
	/** Model rotations reach the target over this many ticks, smoothing the 20-per-second updates. */
	private static final int SMOOTHING_TICKS = 2;
	/** Game time each cart's latest headlight greeting started, by entity id. */
	private static final Int2LongMap GREETINGS = new Int2LongOpenHashMap();
	/**
	 * Loaded carts drawn as roadsters, the only carts that greet, by entity id. The greeting reads this list instead of
	 * scanning every entity in a level each tick. Guarded by GREETINGS.
	 */
	private static final Int2ObjectMap<Minecart> ROADSTERS = new Int2ObjectOpenHashMap<>();

	private final AbstractMinecart cart;
	private final boolean roadster;
	private final ItemDisplayElement body = new ItemDisplayElement();
	private String variant = "";
	private float lastYaw = Float.NaN;
	private float lastPitch = Float.NaN;

	CartLook(AbstractMinecart cart) {
		this.cart = cart;
		this.roadster = cart instanceof Minecart && Configs.get().roadsterModel;
		if (roadster) {
			synchronized (GREETINGS) {
				ROADSTERS.put(cart.getId(), (Minecart) cart);
			}
		}
		body.setItemDisplayContext(ItemDisplayContext.NONE);
		body.setInterpolationDuration(SMOOTHING_TICKS);
		body.setShadowRadius(roadster ? 0.6F : 0.5F);
		body.setShadowStrength(0.8F);
		body.setViewRange(2.0F);
		// item displays turn their item half a turn before drawing it; undo that so the model's front stays +X
		body.setRightRotation(new Quaternionf().rotateY((float) Math.PI));
		// carts load with their chunk; read the rails under them from the first tick on, not here
		variant = roadster ? "roadster_closed" : "cart_body";
		body.setItem(Poly.displayModel(roadster ? "roadster" : "cart_body", roadster ? "closed" : null, -1));
		body.setYaw(cart.getYRot());
		addPassengerElement(body);
	}

	/** Gives every minecart its look when it loads on the server. */
	public static void attach(Entity entity, ServerLevel level) {
		if (entity instanceof AbstractMinecart cart) {
			EntityAttachment.ofTicking(new CartLook(cart), cart);
		}
	}

	/** Starts the pop-up headlight greeting on this cart, if it is drawn as a roadster; other carts have no headlights. */
	public static void greet(AbstractMinecart cart) {
		synchronized (GREETINGS) {
			if (ROADSTERS.containsKey(cart.getId())) {
				GREETINGS.put(cart.getId(), cart.level().getGameTime());
			}
		}
	}

	/** True if this cart is drawn as a roadster, so it can greet. */
	public static boolean isRoadster(Entity cart) {
		synchronized (GREETINGS) {
			return ROADSTERS.containsKey(cart.getId());
		}
	}

	/** The roadsters loaded in this level. Drops any removed cart that was somehow never forgotten. */
	public static List<Minecart> roadsters(ServerLevel level) {
		List<Minecart> out = new ArrayList<>();
		synchronized (GREETINGS) {
			for (Iterator<Minecart> it = ROADSTERS.values().iterator(); it.hasNext();) {
				Minecart c = it.next();
				if (c.isRemoved()) {
					it.remove();
				} else if (c.level() == level) {
					out.add(c);
				}
			}
		}
		return out;
	}

	/** True while this cart's headlight greeting is playing. For tests. */
	public static boolean isGreeting(Entity cart) {
		synchronized (GREETINGS) {
			return GREETINGS.containsKey(cart.getId());
		}
	}

	/** Forgets a cart that was removed or unloaded, along with its display: its greeting and its roadster mark. */
	public static void forget(Entity entity) {
		if (entity instanceof AbstractMinecart) {
			synchronized (GREETINGS) {
				GREETINGS.remove(entity.getId());
				ROADSTERS.remove(entity.getId());
			}
		}
	}

	@Override
	protected void onAttachmentRemoved(HolderAttachment oldAttachment) {
		super.onAttachmentRemoved(oldAttachment);
		forget(cart);
	}

	/** Ticks until the cart's riders are sent again; see {@link #resendRiders()}. */
	private int resendIn = 1;

	/**
	 * A vanilla server only says who rides an entity when someone does, and a new watcher's game may not know the
	 * cart yet when this display first appears, so say that the display rides the cart a tick after anyone new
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
			sendPacket(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(cart));
		}
	}

	@Override
	protected void onTick() {
		resendRiders();
		update();
		body.startInterpolationIfDirty();
	}

	private void update() {
		String v = roadster ? "roadster_" + headlights() : "cart_body";
		if (!v.equals(variant)) {
			variant = v;
			body.setItem(Poly.displayModel(roadster ? "roadster" : "cart_body", roadster ? headlights() : null, -1));
		}
		float yaw;
		float pitch = 0;
		if (roadster) {
			double[] front = Seats.front(cart);
			yaw = (float) Math.atan2(-front[1], front[0]);
			Vec3 v3 = cart.getDeltaMovement();
			double horizontal = Math.hypot(v3.x, v3.z);
			if (horizontal > 0.01) {
				pitch = (float) Math.max(-Math.PI / 4, Math.min(Math.PI / 4, Math.atan2(v3.y, horizontal)));
				// the model's front leads the motion, so climbing means nose up
				if (front[0] * v3.x + front[1] * v3.z < 0) {
					pitch = -pitch;
				}
			}
		} else {
			yaw = 0;
		}
		// the display turns with its own yaw (kept at the cart's), so turn the model by the rest of the way
		float cartYaw = cart.getYRot();
		float relative = roadster ? yaw + (float) Math.toRadians(cartYaw) : 0;
		if (relative != lastYaw || pitch != lastPitch || cartYaw != body.getYaw()) {
			lastYaw = relative;
			lastPitch = pitch;
			body.setYaw(cartYaw);
			body.setLeftRotation(new Quaternionf().rotateY(relative).rotateZ(pitch));
		}
	}

	private String headlights() {
		long start;
		synchronized (GREETINGS) {
			start = GREETINGS.getOrDefault(cart.getId(), -1L);
		}
		if (start < 0) {
			return "closed";
		}
		HeadlightAnimation.Frame f = HeadlightAnimation.at(cart.level().getGameTime() - start);
		if (f.done()) {
			synchronized (GREETINGS) {
				GREETINGS.remove(cart.getId());
			}
			return "closed";
		}
		if (f.lit()) {
			return "lit";
		}
		return f.angle() < 0.35F ? "closed" : f.angle() < 0.8F ? "half" : "open";
	}
}
