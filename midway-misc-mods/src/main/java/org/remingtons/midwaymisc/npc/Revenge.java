package org.remingtons.midwaymisc.npc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.phys.Vec3;

/**
 * What happens to someone who hits Evanda: a disappointed word, a launch into the air (with no fall damage), and on
 * landing a ring of chickens that peck for a few seconds and then vanish in a puff. The chickens leave nothing behind
 * (no meat, feathers or experience), so hitting him is no chicken farm.
 */
public final class Revenge {
	public static final String CHICKEN_TAG = "midway_evanda_chicken";
	/** Upward speed of the launch, about 14 blocks high for a player. */
	static final double LAUNCH = 1.62;
	public static final double LAUNCH_FOR_TESTS = LAUNCH;
	/** Speed away from Evanda, which carries a player about 15 blocks back before air drag stops them. */
	static final double PUSH_BACK = 2.2;
	public static final double PUSH_BACK_FOR_TESTS = PUSH_BACK;
	static final int CHICKENS = 6;
	static final int PECK_TICKS = 120;
	static final float PECK_DAMAGE = 1.0F;
	/** Chickens stop pecking at two hearts: the joke shouldn't cost anyone their life and their inventory. */
	static final float SPARE_HEALTH = 4.0F;

	private record Flight(ServerPlayer player, long start) {
	}

	private static final class Flock {
		final ServerPlayer player;
		final List<Chicken> chickens = new ArrayList<>();
		final Map<Chicken, Integer> cooldown = new HashMap<>();
		int age;

		Flock(ServerPlayer player) {
			this.player = player;
		}
	}

	private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
	private static final List<Flock> FLOCKS = new ArrayList<>();

	private Revenge() {
	}

	static void start(EvandaEntity evanda, ServerPlayer attacker) {
		if (FLIGHTS.containsKey(attacker.getUUID()) || FLOCKS.stream().anyMatch(f -> f.player == attacker)) {
			return; // already on the receiving end
		}
		EvandaEntity.say(attacker, Component.literal("I'm not mad, just disappointed."));
		Vec3 away = new Vec3(attacker.getX() - evanda.getX(), 0, attacker.getZ() - evanda.getZ());
		away = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, evanda.getYRot()) : away.normalize();
		Vec3 v = new Vec3(away.x * PUSH_BACK, LAUNCH, away.z * PUSH_BACK);
		attacker.setDeltaMovement(v);
		attacker.connection.send(new ClientboundSetEntityMotionPacket(attacker.getId(), v));
		ServerLevel level = attacker.level();
		level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 1F, 1F);
		level.sendParticles(ParticleTypes.CLOUD, attacker.getX(), attacker.getY(), attacker.getZ(), 12, 0.3, 0.1, 0.3, 0.05);
		FLIGHTS.put(attacker.getUUID(), new Flight(attacker, level.getGameTime()));
	}

	public static void tick(MinecraftServer server) {
		for (Iterator<Flight> it = FLIGHTS.values().iterator(); it.hasNext();) {
			Flight f = it.next();
			ServerPlayer p = f.player();
			if (p.isRemoved()) {
				it.remove();
				continue;
			}
			p.resetFallDistance();
			long age = p.level().getGameTime() - f.start();
			if ((age > 6 && p.onGround()) || age > 200) {
				it.remove();
				surround(p);
			}
		}
		for (Iterator<Flock> it = FLOCKS.iterator(); it.hasNext();) {
			Flock flock = it.next();
			flock.age++;
			ServerPlayer p = flock.player;
			if (flock.age < 10) {
				p.resetFallDistance();
			}
			if (p.isRemoved() || flock.age > PECK_TICKS) {
				for (Chicken c : flock.chickens) {
					poof(c);
				}
				it.remove();
				continue;
			}
			for (Chicken c : flock.chickens) {
				if (!c.isAlive()) {
					continue;
				}
				c.getNavigation().moveTo(p, 1.3);
				c.getLookControl().setLookAt(p);
				int cd = flock.cooldown.getOrDefault(c, 10 + c.getRandom().nextInt(20)) - 1;
				if (cd <= 0 && c.level() == p.level() && c.distanceToSqr(p) < 2.5 && p.getHealth() > SPARE_HEALTH) {
					p.hurtServer(p.level(), p.damageSources().mobAttack(c), PECK_DAMAGE);
					cd = 25 + c.getRandom().nextInt(20);
				}
				flock.cooldown.put(c, cd);
			}
		}
	}

	private static void surround(ServerPlayer p) {
		Flock flock = new Flock(p);
		FLOCKS.add(flock); // before the chickens load, so the clean-up below leaves them be
		ServerLevel level = p.level();
		for (int i = 0; i < CHICKENS; i++) {
			double a = Math.PI * 2 * i / CHICKENS;
			Chicken c = EntityTypes.CHICKEN.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (c == null) {
				continue;
			}
			c.snapTo(p.getX() + Math.cos(a) * 1.6, p.getY(), p.getZ() + Math.sin(a) * 1.6, (float) Math.toDegrees(a) + 90F, 0F);
			c.addTag(CHICKEN_TAG);
			c.eggTime = Integer.MAX_VALUE;
			flock.chickens.add(c);
			level.addFreshEntity(c);
		}
		level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1.2F, 0.8F);
	}

	private static void poof(Entity e) {
		if (e.isAlive() && e.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 0.3, e.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
			e.discard();
		}
	}

	/**
	 * Fabric's allow-death hook: a revenge chicken never dies the normal way, which would drop meat, feathers and
	 * experience. Whatever kills it, it vanishes in a puff instead.
	 */
	public static boolean allowDeath(LivingEntity entity) {
		if (!(entity instanceof Chicken c) || !c.entityTags().contains(CHICKEN_TAG)) {
			return true;
		}
		// its health is already at zero, so poof() (which skips anything not alive) would leave it to die later
		if (c.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.POOF, c.getX(), c.getY() + 0.3, c.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
		}
		c.discard();
		return false;
	}

	/** Forgets every flight and flock when the server stops; their chickens are tidied away as they next load. */
	public static void clear() {
		FLIGHTS.clear();
		FLOCKS.clear();
	}

	/** Chickens left over from a server stop are tidied away as they load. */
	public static void onLoad(Entity entity) {
		if (entity instanceof Chicken c && c.entityTags().contains(CHICKEN_TAG)
				&& FLOCKS.stream().noneMatch(f -> f.chickens.contains(c))) {
			c.discard();
		}
	}
}
