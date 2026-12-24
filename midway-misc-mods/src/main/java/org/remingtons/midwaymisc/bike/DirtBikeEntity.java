package org.remingtons.midwaymisc.bike;

import com.mojang.datafixers.util.Pair;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import org.remingtons.midwaymisc.mixin.AbstractHorseAccessor;
import org.remingtons.midwaymisc.mixin.EntityAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.config.RoadsterConfig;
import org.remingtons.midwaymisc.logic.BikeMath;

/**
 * The dirt bike. A living entity with no AI, so vanilla's riding code handles the controlling rider, step-up,
 * gravity and fall damage. Like a horse, the rider's own game moves it and the server checks the moves.
 *
 * <p>Plain games see an invisible, silent, tame, saddled horse at half size, which their own game knows how to ride;
 * {@link org.remingtons.midwaymisc.look.BikeLook} draws the bike on top. So on a plain game the bike steers and
 * hops the way a horse does, with the bike's top speed and hop height.
 */
public class DirtBikeEntity extends LivingEntity implements PolymerEntity {

	/** Red, the same shade as red dye. */
	public static final int DEFAULT_COLOR = 0xB02E26;
	public static final double SEAT_HEIGHT = 0.72;
	/** The horse plain games see is scaled so its seat (1.44375 blocks up at full size) sits at the bike's seat height. */
	public static final double HORSE_SCALE = SEAT_HEIGHT / 1.44375;
	/** Blocks per second of a ridden horse per point of its movement speed attribute, on flat ground. */
	public static final double HORSE_BPS_PER_SPEED = 43.17;
	public static final double PASSENGER_BACK = 0.45;
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(DirtBikeEntity.class, EntityDataSerializers.INT);

	/** Signed speed along the heading, blocks/tick. Only meaningful where the bike is simulated (the driver's game). */
	private double speed;
	private int hopCooldown;
	/** Where the bike stood at the end of the last tick, to tell how fast a rider's game is driving it. */
	private Vec3 lastTickPos = Vec3.ZERO;
	private int rampCooldown;
	/** Degrees turned last tick, for the model's lean. */
	public float lastTurn;

	/** Client only: wheel rotation in radians, this tick and last, for the model. */
	public float wheelSpin;
	public float wheelSpinO;
	/** Set by the client: starts this bike's engine sound. The server leaves it empty. */
	public static java.util.function.Consumer<DirtBikeEntity> engineSoundStarter = bike -> {
	};
	private boolean engineSoundOn;
	/** Client only: smoothed lean in degrees, this tick and last. */
	public float lean;
	public float leanO;

	public DirtBikeEntity(EntityType<? extends DirtBikeEntity> type, Level level) {
		super(type, level);
	}

	/** A saddle with no look of its own: it tells a plain game the horse can be steered, and draws nothing. */
	static ItemStack hiddenSaddle() {
		ItemStack saddle = new ItemStack(Items.SADDLE);
		saddle.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.SADDLE).build());
		return saddle;
	}

	// ---- what plain games see ----

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return net.minecraft.world.entity.EntityTypes.HORSE;
	}

	@Override
	public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
		// the bike's color means nothing to a horse (and has the id of a horse's own byte field), so swap it for the tame flag
		data.removeIf(v -> v.id() == COLOR.id());
		// and the horse is invisible (shared flag 5) and makes no sounds of its own
		byte shared = entityData.get(DATA_SHARED_FLAGS_ID);
		boolean hadShared = data.removeIf(v -> v.id() == DATA_SHARED_FLAGS_ID.id());
		if (initial || hadShared) {
			data.add(SynchedEntityData.DataValue.create(DATA_SHARED_FLAGS_ID, (byte) (shared | 1 << 5)));
		}
		if (initial) {
			data.removeIf(v -> v.id() == EntityAccessor.midwayMisc$silent().id());
			data.add(SynchedEntityData.DataValue.create(EntityAccessor.midwayMisc$silent(), true));
			data.add(SynchedEntityData.DataValue.create(AbstractHorseAccessor.midwayMisc$flags(), (byte) 2));
		}
	}

	@Override
	public void modifyRawEntityAttributeData(List<ClientboundUpdateAttributesPacket.AttributeSnapshot> data, ServerPlayer player, boolean initial) {
		RoadsterConfig cfg = Configs.get();
		data.removeIf(a -> a.attribute().equals(Attributes.MOVEMENT_SPEED) || a.attribute().equals(Attributes.SCALE)
				|| a.attribute().equals(Attributes.STEP_HEIGHT) || a.attribute().equals(Attributes.JUMP_STRENGTH));
		data.add(snapshot(Attributes.MOVEMENT_SPEED, cfg.bikeTopSpeed / HORSE_BPS_PER_SPEED));
		data.add(snapshot(Attributes.SCALE, HORSE_SCALE));
		data.add(snapshot(Attributes.STEP_HEIGHT, 1.0));
		data.add(snapshot(Attributes.JUMP_STRENGTH, BikeMath.horseJumpStrength(cfg.bikeHopHeight)));
	}

	private static ClientboundUpdateAttributesPacket.AttributeSnapshot snapshot(Holder<Attribute> attribute, double value) {
		return new ClientboundUpdateAttributesPacket.AttributeSnapshot(attribute, value, List.of());
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel server) {
			steer();
			lastTickPos = position();
			if (rampCooldown > 0) {
				rampCooldown--;
			}
			engineSound(server);
			// what plain games see wears a saddle they don't draw, which lets them steer it; loading a bike from a save
			// or a command can clear the slot, so put it back
			if (getItemBySlot(EquipmentSlot.SADDLE).isEmpty()) {
				setItemSlot(EquipmentSlot.SADDLE, hiddenSaddle());
			}
		}
		if (level().isClientSide()) {
			double dx = getX() - xo;
			double dz = getZ() - zo;
			double rad = getYRot() * Mth.DEG_TO_RAD;
			double along = -Math.sin(rad) * dx + Math.cos(rad) * dz;
			wheelSpinO = wheelSpin;
			wheelSpin += (float) (along / 0.375);
			leanO = lean;
			float turn = Mth.wrapDegrees(getYRot() - yRotO);
			float target = (float) BikeMath.lean(turn, Math.hypot(dx, dz), Configs.get().bikeTopSpeed);
			lean += (target - lean) * 0.35F;
			boolean ridden = !getPassengers().isEmpty();
			if (ridden && !engineSoundOn) {
				engineSoundStarter.accept(this);
			}
			engineSoundOn = ridden;
		}
	}

	/** The engine: vanilla's minecart rumble, restarted every second and a half while ridden, its pitch rising with speed. */
	private void engineSound(ServerLevel server) {
		if (getPassengers().isEmpty() || tickCount % 30 != 0) {
			return;
		}
		double bps = Math.hypot(getX() - xo, getZ() - zo) * 20.0;
		float frac = (float) Math.min(1.0, bps / Math.max(1.0, Configs.get().bikeTopSpeed));
		server.playSound(null, getX(), getY(), getZ(), SoundEvents.MINECART_INSIDE, SoundSource.NEUTRAL, 0.25F + 0.45F * frac, 0.6F + frac);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LivingEntity.createLivingAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.STEP_HEIGHT, 1.0)
				.add(Attributes.MOVEMENT_SPEED, 0.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(COLOR, DEFAULT_COLOR);
	}

	public int getColor() {
		return entityData.get(COLOR);
	}

	public void setColor(int rgb) {
		entityData.set(COLOR, rgb & 0xFFFFFF);
	}

	public double speed() {
		return speed;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Color", getColor());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setColor(input.getIntOr("Color", DEFAULT_COLOR));
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	public boolean isAffectedByPotions() {
		return false;
	}

	/** The item this bike becomes when picked up or broken, keeping its color. */
	public ItemStack toItem() {
		ItemStack stack = new ItemStack(ModContent.DIRT_BIKE_ITEM);
		if (getColor() != DEFAULT_COLOR) {
			stack.set(DataComponents.DYED_COLOR, new DyedItemColor(getColor()));
		}
		return stack;
	}

	@Override
	public @Nullable ItemStack getPickResult() {
		return toItem();
	}

	// ---- riders ----

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		int seats = Configs.get().bikePassenger ? 2 : 1;
		return passenger instanceof Player && getPassengers().size() < seats;
	}

	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof Player player ? player : null;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		int seat = Math.max(0, getPassengers().indexOf(passenger));
		double back = seat == 0 ? 0.05 : -PASSENGER_BACK;
		return new Vec3(0.0, SEAT_HEIGHT, back).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		if (getPassengers().size() == 1) {
			passenger.setYRot(getYRot());
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		ItemStack held = player.getItemInHand(hand);
		if (player.isSecondaryUseActive()) {
			if (held.isEmpty() && getPassengers().isEmpty()) {
				if (level() instanceof ServerLevel) {
					ItemStack item = toItem();
					if (!player.getInventory().add(item)) {
						spawnAtLocation((ServerLevel) level(), item);
					}
					level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.0F);
					discard();
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}
		DyeColor dye = held.get(DataComponents.DYE);
		if (dye != null && getPassengers().isEmpty()) {
			int rgb = DyedItemColor.applyDyes((DyedItemColor) null, List.of(dye)).rgb();
			if (rgb != getColor()) {
				if (level() instanceof ServerLevel) {
					setColor(rgb);
					held.consume(1, player);
					if (player instanceof ServerPlayer sp) {
						org.remingtons.midwaymisc.help.EventTrigger.fire(sp, "paint_bike");
					}
					level().playSound(null, getX(), getY(), getZ(), SoundEvents.DYE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}
		if (canAddPassenger(player) && !player.isPassenger()) {
			if (level() instanceof ServerLevel) {
				player.startRiding(this);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	// ---- damage ----

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isRemoved() || isInvulnerableTo(level, source)) {
			return false;
		}
		if (source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
			discard();
			return true;
		}
		if (isPassenger(source.getEntity())) {
			return false;
		}
		setHealth(getHealth() - damage);
		hurtTime = 10;
		hurtDuration = 10;
		level.broadcastDamageEvent(this, source);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK.value(), SoundSource.NEUTRAL, 0.4F, 1.6F);
		if (getHealth() <= 0) {
			spawnAtLocation(level, toItem());
			discard();
		}
		return true;
	}

	private boolean isPassenger(@Nullable Entity e) {
		return e != null && getPassengers().contains(e);
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource source) {
		// like horses: 5 blocks is free, then a reduced share goes to the riders and the bike
		int dmg = Mth.ceil((fallDistance - 5.0) * 0.5 * damageModifier);
		if (dmg <= 0) {
			return false;
		}
		if (level() instanceof ServerLevel server) {
			hurtServer(server, source, dmg);
		}
		for (Entity rider : getPassengers()) {
			rider.causeFallDamage(fallDistance - 3.0, damageModifier * 0.5F, source);
		}
		return true;
	}

	// ---- movement ----

	/**
	 * How the bike moved this tick, in blocks. A rider's own game drives the bike and the server only hears where it
	 * went, so its velocity on the server says nothing; this does.
	 */
	public Vec3 motionThisTick() {
		return getControllingPassenger() != null ? position().subtract(lastTickPos) : getDeltaMovement();
	}

	/**
	 * A plain game moves a ridden horse sideways on A and D. Bikes don't strafe, so the server also turns the rider's
	 * view (and with it the bike) while A or D is held: the bike carves a turn, and the model points along it.
	 */
	private void steer() {
		if (getControllingPassenger() instanceof ServerPlayer rider) {
			net.minecraft.world.entity.player.Input in = rider.getLastClientInput();
			int steer = (in.right() ? 1 : 0) - (in.left() ? 1 : 0);
			double rate = Configs.get().bikeTurnDegrees;
			if (steer != 0 && rate > 0) {
				// backing up, the bike turns the other way, as a steered wheel does
				float turn = (float) (steer * rate * (in.backward() && !in.forward() ? -1 : 1));
				rider.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket(turn, true, 0F, true));
			}
		}
	}

	public boolean canRampKick() {
		return rampCooldown == 0;
	}

	/** Throws the bike upward off a ramp, keeping its forward speed, and tells the rider's game, which drives it. */
	public void rampKick(Vec3 horizontal, double up) {
		rampCooldown = 10;
		Vec3 v = new Vec3(horizontal.x, up, horizontal.z);
		setDeltaMovement(v);
		if (getControllingPassenger() instanceof ServerPlayer rider) {
			rider.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(getId(), v));
		} else {
			needsSync = true;
		}
	}

	@Override
	protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
		// keys are on or off: the player's own input values are scaled down while riding, so use their sign
		return new Vec3(Math.signum(controller.xxa), 0.0, Math.signum(controller.zza));
	}

	@Override
	protected void tickRidden(Player controller, Vec3 riddenInput) {
		super.tickRidden(controller, riddenInput);
		if (hopCooldown > 0) {
			hopCooldown--;
		}
	}

	@Override
	public void travel(Vec3 input) {
		if (!(getControllingPassenger() instanceof Player driver)) {
			speed = 0;
			lastTurn = 0;
			super.travel(Vec3.ZERO);
			return;
		}
		RoadsterConfig cfg = Configs.get();
		double top = cfg.bikeTopSpeed;
		boolean deepWater = isInWater() && getFluidHeight(FluidTags.WATER) > 0.9;
		boolean grounded = onGround();

		// heading
		float oldYaw = getYRot();
		float newYaw = (float) BikeMath.steer(oldYaw, driver.getYRot(), input.x, speed, top, grounded || deepWater);
		setYRot(newYaw);
		yRotO = oldYaw;
		setYBodyRot(newYaw);
		setYHeadRot(newYaw);
		lastTurn = newYaw - oldYaw;

		// speed: no throttle or brakes in the air, momentum carries
		if (grounded || deepWater) {
			speed = BikeMath.nextSpeed(speed, input.z, top, deepWater);
		}
		double factor = getBlockSpeedFactor();
		double rad = newYaw * Mth.DEG_TO_RAD;
		double dx = -Math.sin(rad) * speed * factor;
		double dz = Math.cos(rad) * speed * factor;

		double vy = getDeltaMovement().y;
		if (grounded && driver.isJumping() && hopCooldown == 0) {
			vy = BikeMath.hopVelocity(cfg.bikeHopHeight);
			hopCooldown = 10;
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_JUMP, SoundSource.NEUTRAL, 0.4F, 1.4F);
		}
		setDeltaMovement(dx, vy, dz);
		move(MoverType.SELF, getDeltaMovement());

		if (horizontalCollision) {
			// ran into something it couldn't climb
			speed *= 0.3;
		}
		if (onGround() && vy <= 0) {
			// keep pressing down a little, as vanilla gravity does, so the bike stays on the ground next tick
			vy = -BikeMath.GRAVITY * BikeMath.VERTICAL_DRAG;
		} else if (deepWater) {
			vy = Math.max(vy - 0.02, -0.1); // sinks slowly, doesn't float
		} else {
			vy = (vy - BikeMath.GRAVITY) * BikeMath.VERTICAL_DRAG;
		}
		setDeltaMovement(dx, vy, dz);
		calculateEntityAnimation(false);
	}

	@Override
	protected float getRiddenSpeed(Player controller) {
		return 0F;
	}
}
