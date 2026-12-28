package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.npc.EvandaEntity;
import org.remingtons.midwaymisc.npc.Revenge;

public class EvandaGameTests {
	@SuppressWarnings("removal")
	static ServerPlayer player(GameTestHelper h) {
		return h.makeMockServerPlayerInLevel();
	}

	static EvandaEntity evanda(GameTestHelper h) {
		EvandaEntity e = ModContent.EVANDA.create(h.getLevel(), EntitySpawnReason.COMMAND);
		e.snapTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
		h.getLevel().addFreshEntity(e);
		return e;
	}

	@GameTest(maxTicks = 20)
	public void cannotBeHurtAndHoldsAPurpleBook(GameTestHelper h) {
		EvandaEntity e = evanda(h);
		ServerPlayer p = player(h);
		float before = e.getHealth();
		e.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 10F);
		h.assertTrue(e.getHealth() == before && e.isAlive(), "Evanda should take no damage");
		h.assertTrue(e.getMainHandItem().has(net.minecraft.core.component.DataComponents.ITEM_MODEL), "Evanda should carry the purple book");
		h.assertTrue("Evanda".equals(e.getCustomName().getString()), "his name tag should read Evanda");
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void givesFoodOncePerDay(GameTestHelper h) {
		EvandaEntity e = evanda(h);
		ServerPlayer p = player(h);
		p.getInventory().clearContent();
		e.interact(p, InteractionHand.MAIN_HAND, e.position());
		int first = foodCount(p);
		h.runAfterDelay(25, () -> {});
		e.interact(p, InteractionHand.MAIN_HAND, e.position());
		h.assertTrue(first > 0, "the first talk of the day should hand over some food");
		h.assertTrue(foodCount(p) == first, "a second talk the same day should give nothing more");
		h.succeed();
	}

	static int foodCount(ServerPlayer p) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.has(net.minecraft.core.component.DataComponents.FOOD) || s.is(net.minecraft.world.item.Items.MUSHROOM_STEW)) {
				n += s.getCount();
			}
		}
		return n;
	}

	@GameTest(maxTicks = 300)
	public void hittingHimBringsChickens(GameTestHelper h) {
		EvandaEntity e = evanda(h);
		ServerPlayer p = player(h);
		p.snapTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 1.5)));
		e.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 5F);
		h.assertTrue(p.getDeltaMovement().y >= Revenge.LAUNCH_FOR_TESTS - 0.01, "the attacker should be launched upward");
		h.assertTrue(p.getDeltaMovement().horizontalDistance() >= Revenge.PUSH_BACK_FOR_TESTS - 0.01, "the attacker should be thrown back");
		h.assertTrue(p.getDeltaMovement().x * (p.getX() - e.getX()) + p.getDeltaMovement().z * (p.getZ() - e.getZ()) > 0,
				"the attacker should be thrown away from Evanda");
		h.succeedWhen(() -> {
			AABB area = new AABB(p.blockPosition()).inflate(8); // around wherever the attacker landed
			var chickens = h.getLevel().getEntitiesOfClass(Chicken.class, area, c -> c.entityTags().contains(Revenge.CHICKEN_TAG));
			h.assertTrue(chickens.size() >= 4, "chickens should surround the attacker after landing, found " + chickens.size());
		});
	}

	@GameTest(maxTicks = 300)
	public void revengeChickensLeaveNothingBehind(GameTestHelper h) {
		EvandaEntity e = evanda(h);
		ServerPlayer p = player(h);
		p.snapTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 1.5)));
		e.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 5F);
		AABB area = new AABB(p.blockPosition()).inflate(8);
		long[] killedAt = {-1};
		h.succeedWhen(() -> {
			if (killedAt[0] < 0) {
				var chickens = h.getLevel().getEntitiesOfClass(Chicken.class, area, c -> c.entityTags().contains(Revenge.CHICKEN_TAG));
				h.assertTrue(!chickens.isEmpty(), "waiting for the chickens");
				Chicken c = chickens.get(0);
				c.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 100F);
				killedAt[0] = h.getTick();
				h.assertTrue(c.isRemoved(), "a revenge chicken killed by a player should vanish at once");
			}
			// experience would drop when the death animation ends, 20 ticks after the kill
			h.assertTrue(h.getTick() - killedAt[0] > 30, "waiting to see whether anything drops");
			var items = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area, i -> true);
			h.assertTrue(items.isEmpty(), "a revenge chicken should drop no items, found " + items.size());
			var orbs = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area, o -> true);
			h.assertTrue(orbs.isEmpty(), "a revenge chicken should drop no experience, found " + orbs.size());
		});
	}
}
