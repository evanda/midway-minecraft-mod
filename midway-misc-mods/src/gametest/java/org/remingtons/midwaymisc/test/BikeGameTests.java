package org.remingtons.midwaymisc.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;

public class BikeGameTests {
	static DirtBikeEntity bike(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 6, 0, 6);
		return h.spawn(ModContent.DIRT_BIKE, new Vec3(3.5, TrackBuilder.Y, 3.5));
	}

	@GameTest(maxTicks = 40, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void dyeThenPickUpKeepsTheColor(GameTestHelper h) {
		DirtBikeEntity bike = bike(h);
		h.assertTrue(bike.getColor() == DirtBikeEntity.DEFAULT_COLOR, "new bikes are red");
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(DyeColor.BLUE), 2));
		bike.interact(p, InteractionHand.MAIN_HAND, bike.position());
		int blue = DyedItemColor.applyDyes((DyedItemColor) null, List.of(DyeColor.BLUE)).rgb();
		h.assertTrue(bike.getColor() == blue, "bike should be blue after the dye, is " + Integer.toHexString(bike.getColor()));
		h.assertTrue(p.getMainHandItem().getCount() == 1, "one dye should be used up");

		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		p.setShiftKeyDown(true);
		bike.interact(p, InteractionHand.MAIN_HAND, bike.position());
		h.assertTrue(bike.isRemoved(), "sneak and use with an empty hand picks the bike up");
		ItemStack got = ItemStack.EMPTY;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(ModContent.DIRT_BIKE_ITEM)) {
				got = p.getInventory().getItem(i);
			}
		}
		h.assertTrue(!got.isEmpty(), "the player should get the bike item");
		DyedItemColor c = got.get(DataComponents.DYED_COLOR);
		h.assertTrue(c != null && c.rgb() == blue, "the item keeps the bike's color");
		h.succeed();
	}

	@GameTest(maxTicks = 40, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void breaksIntoItsItem(GameTestHelper h) {
		DirtBikeEntity bike = bike(h);
		bike.setColor(0x123456);
		bike.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 25F);
		h.assertTrue(bike.isRemoved(), "20 health, 25 damage: the bike breaks");
		h.succeedWhen(() -> {
			List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,
					new AABB(h.absolutePos(new BlockPos(0, 0, 0))).inflate(10));
			boolean found = drops.stream().anyMatch(e -> e.getItem().is(ModContent.DIRT_BIKE_ITEM)
					&& e.getItem().get(DataComponents.DYED_COLOR) != null
					&& e.getItem().get(DataComponents.DYED_COLOR).rgb() == 0x123456);
			h.assertTrue(found, "a dirt bike item in the bike's color should drop");
		});
	}

	@GameTest(maxTicks = 40, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void twoPlayersRideMobsDont(GameTestHelper h) {
		// off by default, because a plain game draws both riders in the same spot
		org.remingtons.midwaymisc.config.Configs.get().bikePassenger = true;
		DirtBikeEntity bike = bike(h);
		h.assertFalse(h.spawn(EntityTypes.PIG, new Vec3(1.5, TrackBuilder.Y, 1.5)).startRiding(bike), "a pig can't ride the bike");
		Player a = h.makeMockPlayer(GameType.SURVIVAL);
		Player b = h.makeMockPlayer(GameType.SURVIVAL);
		Player c = h.makeMockPlayer(GameType.SURVIVAL);
		h.assertTrue(a.startRiding(bike), "driver gets on");
		h.assertTrue(b.startRiding(bike), "passenger gets on");
		h.assertFalse(c.startRiding(bike), "no third seat");
		h.assertTrue(bike.getControllingPassenger() == a, "the first rider drives");
		h.succeedWhen(() -> {
			// riders are placed on the next tick
			Vec3 driver = a.position().subtract(bike.position());
			Vec3 passenger = b.position().subtract(bike.position());
			h.assertTrue(passenger.horizontalDistance() > 0.3, "the passenger sits behind the driver");
			h.assertTrue(driver.horizontalDistance() < passenger.horizontalDistance(), "the driver sits ahead of the passenger");
		});
	}

	@SuppressWarnings("removal")
	@GameTest(maxTicks = 40, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void dyeingAPlacedBikeEarnsFreshPaint(GameTestHelper h) {
		DirtBikeEntity bike = bike(h);
		net.minecraft.server.level.ServerPlayer p = h.makeMockServerPlayerInLevel();
		var paint = h.getLevel().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("midway_misc", "paint_bike"));
		h.assertTrue(paint != null, "the paint_bike advancement loaded");
		h.assertFalse(p.getAdvancements().getOrStartProgress(paint).isDone(), "not earned yet");
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(DyeColor.LIME), 1));
		bike.interact(p, InteractionHand.MAIN_HAND, bike.position());
		h.assertTrue(p.getAdvancements().getOrStartProgress(paint).isDone(), "dyeing a placed bike earns Fresh Paint");
		h.getLevel().getServer().getPlayerList().remove(p);
		h.succeed();
	}

	/**
	 * A rider's own game drives a ridden bike, like a horse: the server never simulates its movement, so vanilla's
	 * travelRidden never calls the bike's travel() while someone rides it.
	 */
	@SuppressWarnings("removal")
	@GameTest(maxTicks = 20, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void serverNeverDrivesARiddenBike(GameTestHelper h) {
		DirtBikeEntity bike = bike(h);
		h.assertTrue(bike.canSimulateMovement(), "the server moves an empty bike (it falls and settles)");
		net.minecraft.server.level.ServerPlayer p = h.makeMockServerPlayerInLevel();
		h.assertTrue(p.startRiding(bike, false, true), "the rider gets on");
		h.assertTrue(bike.getControllingPassenger() == p, "the rider steers");
		h.assertFalse(bike.canSimulateMovement(), "the server should leave a ridden bike to its rider's game");
		p.stopRiding();
		h.getLevel().getServer().getPlayerList().remove(p);
		bike.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void recipesAreLoaded(GameTestHelper h) {
		var recipes = h.getLevel().getServer().getRecipeManager();
		for (String name : List.of("dirt_bike", "dirt_bike_dyed")) {
			var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("midway_misc", name));
			h.assertTrue(recipes.byKey(key).isPresent(), "recipe midway_misc:" + name + " should be loaded");
		}
		h.succeed();
	}
}
