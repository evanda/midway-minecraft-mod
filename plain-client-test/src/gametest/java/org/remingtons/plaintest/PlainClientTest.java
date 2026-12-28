package org.remingtons.plaintest;

import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.item.ItemStack;

/**
 * Joins a server running the mods with a plain game (no mods but this tester) and checks what a player would see:
 * screenshots of each scene, plus a few checks of what the game was told. The server is started separately; this
 * test types into its console through a named pipe (-Dplaintest.console).
 */
public class PlainClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	private ClientGameTestContext ctx;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.ctx = context;
		List<String> scenes = Arrays.asList(System.getProperty("plaintest.scenes", "all").split(","));
		join();
		console("time set noon", "weather clear", "gamerule advance_time false", "gamerule send_command_feedback false", "gamerule log_admin_commands false",
				"gamerule announce_advancements false", "gamemode creative Tester", "clear Tester", "kill @e[type=!minecraft:player]",
				"fill -12 " + (Y - 1) + " -14 72 " + (Y - 1) + " 40 minecraft:smooth_stone",
				"tp Tester 2 " + (Y + 3) + " -8 0 20");
		ctx.waitTicks(40);
		checkMinecartPhysics();
		if (wants(scenes, "racing")) {
			racing();
		}
		if (wants(scenes, "lab")) {
			lab();
		}
		if (wants(scenes, "forge")) {
			forge();
		}
		if (wants(scenes, "items")) {
			items();
		}
		if (wants(scenes, "guide")) {
			guide();
		}
		if (scenes.contains("orient")) {
			console("kill @e[type=midway_misc:dirt_bike]", "kill @e[type=minecraft:item]");
			for (int i = 0; i < 4; i++) {
				console("summon midway_misc:dirt_bike " + (i * 3 + 0.5) + " " + Y + " 30.5 {Rotation:[" + (i * 90) + "f,0f]}");
			}
			// looking straight down while facing south: screen top is south, screen left is east
			shot("orient_bikes_yaw_0_90_180_270_from_east", 4.5, Y + 9, 30.5, 0, 90);
		}
		if (wants(scenes, "kit")) {
			kitAndTrack();
		}
		if (wants(scenes, "handling")) {
			handling();
		}
		if (wants(scenes, "greet")) {
			greet();
		}
		if (wants(scenes, "recipes")) {
			recipes();
		}
		if (wants(scenes, "evanda")) {
			evanda();
		}
		if (wants(scenes, "home")) {
			evandaHome();
		}
		if (scenes.contains("readme")) {
			readme();
		}
		if (wants(scenes, "ride")) {
			ride();
		}
		ctx.runOnClient(mc -> mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("done")));
		ctx.waitTicks(20);
		ctx.setScreen(() -> new TitleScreen());
	}

	private static boolean wants(List<String> scenes, String name) {
		return scenes.contains("all") || scenes.contains(name);
	}

	private void join() {
		String address = System.getProperty("plaintest.server", "localhost:25565");
		ctx.runOnClient(mc -> {
			ServerData data = new ServerData("Midway test", address, ServerData.Type.OTHER);
			data.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
			ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), data, false, null);
		});
		ctx.waitFor(mc -> mc.player != null && mc.level != null, 20 * 120);
		// the server's pack downloads and loads after joining; give it time to finish and the world to draw
		ctx.waitFor(mc -> mc.gui.overlay() == null && mc.gui.screen() == null, 20 * 120);
		ctx.waitTicks(100);
		ctx.waitFor(mc -> mc.gui.overlay() == null, 20 * 120);
	}

	/** The newer minecart physics must be on in the plain game, or it ignores the server's cart movement. */
	private void checkMinecartPhysics() {
		console("summon minecraft:minecart 0.5 " + Y + " -10.5 {Tags:[\"probe\"]}");
		ctx.waitTicks(20);
		String seen = ctx.computeOnClient(mc -> {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof AbstractMinecart m) {
					return m.getBehavior().getClass().getSimpleName();
				}
			}
			return "no cart";
		});
		console("kill @e[tag=probe]");
		if (!seen.equals("NewMinecartBehavior")) {
			throw new AssertionError("the plain game should be told to use the newer minecart physics, saw " + seen);
		}
	}

	private void racing() {
		console("fill 0 " + Y + " 0 20 " + Y + " 0 minecraft:rail[shape=east_west]",
				"summon minecraft:minecart 4.5 " + Y + " 0.5",
				"summon minecraft:chest_minecart 9.5 " + Y + " 0.5",
				"summon minecraft:furnace_minecart 13.5 " + Y + " 0.5",
				"summon midway_misc:dirt_bike 4.5 " + Y + " 4.5 {Color:3361970,Rotation:[60f,0f]}",
				"summon midway_misc:dirt_bike 7.5 " + Y + " 4.5 {Rotation:[-30f,0f]}",
				"setblock 10 " + Y + " 7 midway_misc:start_finish_gate[facing=east]",
				"setblock 16 " + Y + " 7 midway_misc:checkpoint_gate[facing=north]",
				"setblock 4 " + Y + " 9 midway_misc:jump_ramp[facing=east]",
				"setblock 5 " + Y + " 9 midway_misc:jump_ramp[facing=east]",
				"fill 2 " + Y + " 14 7 " + (Y + 2) + " 14 minecraft:spruce_planks",
				"setblock 4 " + Y + " 13 midway_misc:leaderboard[facing=north]",
				"setblock 9 " + Y + " 12 midway_misc:race_controller");
		ctx.waitTicks(40);
		System.out.println("[plaintest] cart displays: " + ctx.computeOnClient(mc -> {
			StringBuilder b = new StringBuilder();
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof AbstractMinecart m) {
					b.append(m.getType().toShortString()).append(" yaw=").append(m.getYRot());
					for (Entity p : m.getPassengers()) {
						b.append(" display yaw=").append(p.getYRot());
					}
					b.append("; ");
				}
			}
			return b.toString();
		}));
		shot("racing_overview", 3.5, Y + 4, -7.5, -25, 22);
		shot("racing_roadster", 1.0, Y + 1.5, 2.5, -120, 20);
		shot("racing_roadster_top", 4.5, Y + 5, 0.5, 0, 90);
		shot("racing_bikes", 6.0, Y + 2, 1.5, 0, 30);
		System.out.println("[plaintest] racing vehicles and their displays: " + vehicleRiders());
		shot("racing_bikes_top", 6.0, Y + 6, 4.5, 0, 90);
		shot("racing_board", 4.5, Y + 2, 9.0, 0, 10);
		shot("racing_gates", 13, Y + 3, 1.0, -10, 30);
	}

	private void lab() {
		int x = 26;
		console("setblock " + x + " " + Y + " 0 ligand_lab:lab_bench",
				"setblock " + (x + 2) + " " + Y + " 0 ligand_lab:crystallizer[fill=2]{Metal:\"cu_ii\",Ligand:\"ammonia\",Solvent:1b,Dissolved:2}",
				"setblock " + (x + 3) + " " + Y + " 0 ligand_lab:crystallizer[fill=0]",
				"setblock " + (x + 4) + " " + Y + " 0 ligand_lab:crystallizer[fill=3]{Metal:\"co_ii\",Ligand:\"chloride\",Solvent:1b,Dissolved:3}",
				"setblock " + x + " " + Y + " 3 ligand_lab:crystal_cluster[stage=4]{Metal:\"cu_ii\",Ligand:\"water\"}",
				"setblock " + (x + 1) + " " + Y + " 3 ligand_lab:crystal_cluster[stage=3]{Metal:\"ni_ii\",Ligand:\"en\"}",
				"setblock " + (x + 2) + " " + Y + " 3 ligand_lab:crystal_cluster[stage=2]{Metal:\"co_ii\",Ligand:\"chloride\"}",
				"setblock " + (x + 3) + " " + Y + " 3 ligand_lab:crystal_cluster[stage=4]{Metal:\"fe_ii\",Ligand:\"phen\"}",
				"setblock " + (x + 4) + " " + Y + " 3 ligand_lab:crystal_cluster[stage=1]{Metal:\"cr_iii\",Ligand:\"water\"}",
				"setblock " + x + " " + Y + " 6 ligand_lab:deepslate_nickel_ore",
				"setblock " + (x + 1) + " " + Y + " 6 ligand_lab:deepslate_cobalt_ore",
				"setblock " + (x + 2) + " " + Y + " 6 ligand_lab:deepslate_chromium_ore");
		ctx.waitTicks(40);
		shot("lab", x + 2.0, Y + 2.2, -3.5, 0, 25);
		shot("lab_crystals", x + 2.0, Y + 1.6, 1.2, 0, 30);
	}

	private void forge() {
		int x = 44;
		console("setblock " + x + " " + Y + " 0 heat_treat:forge[facing=north,lit=true]{Item:{id:\"heat_treat:steel_sword\",count:1},Fuel:2000,Temp:850f}",
				"setblock " + (x + 2) + " " + Y + " 0 heat_treat:alloy_crucible[contents=0]",
				"setblock " + (x + 3) + " " + Y + " 0 heat_treat:alloy_crucible[contents=1]",
				"setblock " + (x + 4) + " " + Y + " 0 heat_treat:alloy_crucible[contents=2]",
				"setblock " + (x + 6) + " " + Y + " 0 heat_treat:oil_cauldron[level=1]",
				"setblock " + (x + 7) + " " + Y + " 0 heat_treat:oil_cauldron[level=3]",
				"setblock " + x + " " + Y + " 3 heat_treat:tin_ore",
				"setblock " + (x + 1) + " " + Y + " 3 heat_treat:deepslate_zinc_ore",
				"setblock " + (x + 2) + " " + Y + " 3 heat_treat:bronze_block",
				"setblock " + (x + 3) + " " + Y + " 3 heat_treat:brass_block",
				"setblock " + (x + 4) + " " + Y + " 3 heat_treat:cupronickel_block",
				"setblock " + (x + 5) + " " + Y + " 3 heat_treat:steel_block",
				"summon minecraft:armor_stand " + (x + 7.5) + " " + Y + " 3.5 {Rotation:[180f,0f],equipment:{head:{id:\"heat_treat:steel_helmet\"},"
						+ "chest:{id:\"heat_treat:steel_chestplate\"},legs:{id:\"heat_treat:steel_leggings\"},feet:{id:\"heat_treat:steel_boots\"},"
						+ "mainhand:{id:\"heat_treat:bronze_pickaxe\"}}}");
		ctx.waitTicks(40);
		shot("forge", x + 3.5, Y + 2.2, -3.5, 0, 25);
		shot("forge_top", x + 0.5, Y + 2.4, -0.9, 0, 70);
	}

	private void items() {
		console("clear Tester",
				"give Tester midway_misc:dirt_bike", "give Tester midway_misc:course_wand", "give Tester midway_misc:guide",
				"give Tester midway_misc:jump_ramp", "give Tester midway_misc:leaderboard", "give Tester midway_misc:start_finish_gate",
				"give Tester ligand_lab:copper_ii_salt", "give Tester ligand_lab:ethylenediamine", "give Tester ligand_lab:crystallizer",
				"give Tester ligand_lab:paramagnetic_charm", "give Tester ligand_lab:nickel_ingot",
				"give Tester heat_treat:steel_pickaxe", "give Tester heat_treat:bronze_sword", "give Tester heat_treat:steel_chestplate",
				"give Tester heat_treat:brass_ingot", "give Tester heat_treat:forge", "give Tester heat_treat:quench_oil",
				"give Tester heat_treat:steel_sword[minecraft:custom_model_data={floats:[800f]}]");
		ctx.waitTicks(20);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		ctx.waitTicks(10);
		ctx.takeScreenshot("items_inventory");
		ctx.setScreen(() -> null);
		String name = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(0).getHoverName().getString());
		if (!name.toLowerCase().contains("bike")) {
			throw new AssertionError("the dirt bike item should show its own name on a plain game, got " + name);
		}
	}

	private void guide() {
		console("clear Tester", "give Tester midway_misc:guide");
		ctx.waitTicks(20);
		ItemStack held = ctx.computeOnClient(mc -> mc.player.getMainHandItem().copy());
		if (!held.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
			throw new AssertionError("the guide should reach a plain game as a written book, got " + held);
		}
		console("tp Tester 0 " + (Y + 30) + " -30 0 -90");
		ctx.waitTicks(10);
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitTicks(10);
		boolean open = ctx.computeOnClient(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.BookViewScreen);
		if (!open) {
			throw new AssertionError("using the guide on a plain game should open it as a book");
		}
		ctx.takeScreenshot("guide_contents");
		for (int i = 0; i < 2; i++) {
			ctx.tryClickScreenButton("book.nextPage");
			ctx.getInput().pressKey(267); // page down
			ctx.waitTicks(5);
		}
		ctx.takeScreenshot("guide_page");
		ctx.setScreen(() -> null);
	}

	/** Each minecart and horse the game knows, with how many entities ride it; MISSING marks one with none. */
	private String vehicleRiders() {
		return ctx.computeOnClient(mc -> {
			StringBuilder out = new StringBuilder();
			for (var e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.Display.ItemDisplay d) {
					out.append(String.format("display@%.1f,%.1f,%.1f rides %s; ", d.getX(), d.getY(), d.getZ(),
							d.getVehicle() == null ? "nothing" : d.getVehicle().getType().toShortString()));
				}
				// a bike is an invisible horse; a visible horse or donkey is a wild one the world generated, with no model
				boolean bike = e instanceof net.minecraft.world.entity.animal.equine.AbstractHorse && e.isInvisible();
				if (bike || e instanceof net.minecraft.world.entity.vehicle.minecart.AbstractMinecart) {
					out.append(e.getType().toShortString()).append('=').append(e.getPassengers().size()).append(' ');
					if (e.getPassengers().isEmpty()) {
						out.append("MISSING ");
					}
				}
			}
			return out.toString();
		});
	}

	/** The operator shortcuts: a test kit in the inventory and a ready-made loop. */
	private void kitAndTrack() {
		console("clear Tester", "kill @e[type=!minecraft:player]", "tp Tester 10 " + Y + " -12 0 0");
		ctx.waitTicks(40);
		console("execute as Tester at Tester run midwaymisc kit", "execute as Tester at Tester run midwaymisc track");
		ctx.waitTicks(40);
		int stacks = ctx.computeOnClient(mc -> {
			int n = 0;
			for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
				if (!mc.player.getInventory().getItem(i).isEmpty()) {
					n++;
				}
			}
			return n;
		});
		if (stacks < 20) {
			throw new AssertionError("the test kit should fill the inventory with 20 or more stacks, got " + stacks);
		}
		ctx.waitTicks(40);
		shot("kit_track", 22.0, Y + 9, -19.0, 0, 45);
		console("data get entity @e[type=midway_misc:dirt_bike,limit=1] Pos", "data get entity @e[type=minecraft:minecart,limit=1] Pos");
		shot("kit_track_bike", 16.5, Y + 0.6, -1.5, 0, 10);
		// a bike that appears right next to the player must still carry its model, or the model sits in the ground
		String carried = vehicleRiders();
		System.out.println("[plaintest] loop vehicles and their displays: " + carried);
		if (carried.contains("MISSING") || carried.isEmpty()) {
			throw new AssertionError("the loop's bike and cart should each carry their model, got " + carried);
		}
	}

	/** Ride the bike forward: the plain game should drive its stand-in horse and the server should follow. */
	private void ride() {
		console("kill @e[type=midway_misc:dirt_bike]", "tp Tester 2.5 " + Y + " 20.5 -90 0",
				"summon midway_misc:dirt_bike 2.5 " + Y + " 20.5 {Rotation:[-90f,0f],Color:16701501}");
		ctx.waitTicks(20);
		console("ride Tester mount @e[type=midway_misc:dirt_bike,limit=1]");
		ctx.waitTicks(20);
		String horse = ctx.computeOnClient(mc -> mc.player.getVehicle() instanceof Horse h
				? "invisible=" + h.isInvisible() + " silent=" + h.isSilent() + " tamed=" + h.isTamed() + " saddled=" + h.isSaddled()
						+ " scale=" + h.getScale() + " speed=" + h.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
						+ " controller=" + h.getControllingPassenger()
				: "not a horse: " + mc.player.getVehicle());
		System.out.println("[plaintest] bike as seen by a plain game: " + horse);
		if (!horse.startsWith("invisible=true") || !horse.contains("tamed=true") || !horse.contains("saddled=true")) {
			throw new AssertionError("a plain game should see the bike as an invisible, tame, saddled horse: " + horse);
		}
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			mc.player.setYRot(-90);
		});
		double startX = ctx.computeOnClient(mc -> mc.player.getVehicle().getX());
		ctx.getInput().holdKeyFor(options -> options.keyUp, 30);
		ctx.waitTicks(5);
		ctx.takeScreenshot("ride_bike");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		ctx.waitTicks(5);
		ctx.takeScreenshot("ride_bike_front");
		String displays = ctx.computeOnClient(mc -> {
			StringBuilder b = new StringBuilder("horse yaw=" + mc.player.getVehicle().getYRot());
			for (Entity e : mc.player.getVehicle().getPassengers()) {
				b.append(" | ").append(e.getType().toShortString()).append(" yaw=").append(e.getYRot());
				if (e instanceof net.minecraft.world.entity.Display.ItemDisplay d) {
					b.append(" displayYaw=").append(d.getYRot(1.0F));
				}
			}
			return b.toString();
		});
		System.out.println("[plaintest] while riding: " + displays);
		double endX = ctx.computeOnClient(mc -> mc.player.getVehicle().getX());
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		if (endX - startX < 4) {
			throw new AssertionError("the bike should have moved forward under the rider, moved " + (endX - startX));
		}
		console("ride Tester dismount");
	}

	// ---- bike handling, headlights and recipes (2.0.2 fixes) ----

	private int serverResets() {
		try {
			java.nio.file.Path log = java.nio.file.Path.of(System.getProperty("plaintest.console")).resolveSibling("srv.log");
			return (int) java.nio.file.Files.readAllLines(log).stream().filter(l -> l.contains("moved wrongly")).count();
		} catch (IOException e) {
			return -1;
		}
	}

	private void mountNewBike(double x, double z, float yaw) {
		console("ride Tester dismount", "kill @e[type=midway_misc:dirt_bike]",
				String.format("tp Tester %.1f %d %.1f %.1f 0", x, Y, z, yaw),
				String.format("summon midway_misc:dirt_bike %.1f %d %.1f {Rotation:[%.1ff,0f]}", x, Y, z, yaw));
		ctx.waitTicks(20);
		console("ride Tester mount @e[type=midway_misc:dirt_bike,limit=1]");
		ctx.waitTicks(15);
		ctx.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(10);
		});
		ctx.waitTicks(2);
	}

	private void handling() {
		console("fill 0 " + Y + " 22 70 " + (Y + 6) + " 40 minecraft:air",
				"fill 0 " + (Y - 1) + " 22 70 " + (Y - 1) + " 40 minecraft:smooth_stone",
				"fill 0 " + Y + " 38 70 " + (Y + 2) + " 38 minecraft:stone_bricks",
				"setblock 40 " + Y + " 25 midway_misc:jump_ramp[facing=east]",
				"setblock 40 " + Y + " 26 midway_misc:jump_ramp[facing=east]",
				"setblock 40 " + Y + " 27 midway_misc:jump_ramp[facing=east]");
		ctx.waitTicks(10);

		// 1. ride at an angle into a wall: the bike should slide along it, and the server shouldn't push it back
		int resetsBefore = serverResets();
		mountNewBike(5.5, 31.5, -45);
		double startX = ctx.computeOnClient(mc -> mc.player.getVehicle().getX());
		ctx.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 60; i++) {
			ctx.waitTick();
		}
		ctx.getInput().releaseKey(options -> options.keyUp);
		double endX = ctx.computeOnClient(mc -> mc.player.getVehicle().getX());
		double endZ = ctx.computeOnClient(mc -> mc.player.getVehicle().getZ());
		int resets = serverResets() - resetsBefore;
		System.out.printf("[plaintest] wall slide: x %.1f -> %.1f, z ends %.1f, server push-backs %d%n", startX, endX, endZ, resets);
		if (endX - startX < 20 || endZ < 36) {
			throw new AssertionError("the bike should slide along the wall, moved x " + (endX - startX) + " and ended at z " + endZ);
		}
		if (resets > 0) {
			throw new AssertionError("the server pushed the bike back " + resets + " times while it slid along the wall");
		}

		// 2. a fully charged hop should clear two blocks
		mountNewBike(5.5, 28.5, -90);
		double hopPeak = ctx.computeOnClient(mc -> mc.player.getVehicle().getY());
		ctx.getInput().holdKeyFor(options -> options.keyJump, 10);
		for (int i = 0; i < 25; i++) {
			ctx.waitTick();
			hopPeak = Math.max(hopPeak, ctx.computeOnClient(mc -> mc.player.getVehicle().getY()));
		}
		System.out.printf("[plaintest] full hop peak: %.2f blocks%n", hopPeak - Y);
		if (hopPeak - Y < 2.0) {
			throw new AssertionError("a fully charged hop should rise at least 2 blocks, rose " + (hopPeak - Y));
		}

		// 3. riding over a jump ramp at speed should throw the bike upward, well above the ramp's one block
		mountNewBike(16.5, 26.5, -90);
		double rampPeak = -1e9;
		ctx.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 50; i++) {
			ctx.waitTick();
			rampPeak = Math.max(rampPeak, ctx.computeOnClient(mc -> mc.player.getVehicle().getY()));
		}
		ctx.getInput().releaseKey(options -> options.keyUp);
		System.out.printf("[plaintest] off the ramp, peak: %.2f blocks%n", rampPeak - Y);
		if (rampPeak - Y < 1.6) {
			throw new AssertionError("the ramp should throw the bike up past 1.6 blocks, peaked at " + (rampPeak - Y));
		}
		// 4. W with D held turns the bike right (the server turns the rider's view) instead of sliding it sideways
		console("fill 0 " + Y + " 38 70 " + (Y + 2) + " 38 minecraft:air");
		mountNewBike(35.5, 30.5, -90);
		float yaw0 = ctx.computeOnClient(mc -> mc.player.getYRot());
		ctx.getInput().holdKey(options -> options.keyUp);
		ctx.getInput().holdKey(options -> options.keyRight);
		ctx.waitTicks(12);
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		ctx.waitTicks(3);
		ctx.takeScreenshot("bike_turning");
		ctx.waitTicks(10);
		ctx.getInput().releaseKey(options -> options.keyRight);
		ctx.getInput().releaseKey(options -> options.keyUp);
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		float turned = ctx.computeOnClient(mc -> mc.player.getYRot()) - yaw0;
		System.out.printf("[plaintest] W and D for 25 ticks turned the rider %.0f degrees%n", turned);
		if (turned < 60) {
			throw new AssertionError("holding D should turn the bike right, turned " + turned + " degrees");
		}
		console("ride Tester dismount", "kill @e[type=midway_misc:dirt_bike]");
	}

	/** A cart driving past a parked one: both should flash their headlights in a plain game. */
	private void greet() {
		console("ride Tester dismount", "fill 0 " + Y + " 22 70 " + (Y + 6) + " 40 minecraft:air",
				"fill 0 " + (Y - 1) + " 22 70 " + (Y - 1) + " 40 minecraft:smooth_stone",
				"fill 0 " + Y + " 24 70 " + Y + " 24 minecraft:rail[shape=east_west]",
				"fill 0 " + Y + " 26 70 " + Y + " 26 minecraft:rail[shape=east_west]",
				"kill @e[type=minecraft:minecart]",
				"summon minecraft:minecart 35.5 " + Y + " 26.5", "tp Tester 35.5 " + (Y + 3) + " 31.5 180 25");
		ctx.waitTicks(30);
		console("summon minecraft:minecart 10.5 " + Y + " 24.5 {Motion:[1.2d,0d,0d]}");
		java.util.Set<String> seen = new java.util.TreeSet<>();
		boolean shot = false;
		for (int i = 0; i < 100; i++) {
			ctx.waitTick();
			java.util.Set<String> now = ctx.computeOnClient(mc -> {
				java.util.Set<String> out = new java.util.TreeSet<>();
				for (Entity e : mc.level.entitiesForRendering()) {
					if (e instanceof net.minecraft.world.entity.Display.ItemDisplay d && d.getVehicle() != null) {
						var data = d.getItemStack().get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
						if (data != null && !data.strings().isEmpty()) {
							out.add(data.strings().get(0));
						}
					}
				}
				return out;
			});
			seen.addAll(now);
			if (!shot && (now.contains("open") || now.contains("lit"))) {
				ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
				ctx.takeScreenshot("greet_flash");
				ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
				shot = true;
			}
		}
		System.out.println("[plaintest] headlight states seen: " + seen);
		if (!seen.contains("lit")) {
			throw new AssertionError("a cart passing a parked one should flash its headlights, saw " + seen);
		}

		// the driver can flash too, with Space
		console("kill @e[type=minecraft:minecart]", "summon minecraft:minecart 35.5 " + Y + " 26.5");
		ctx.waitTicks(80);
		console("ride Tester mount @e[type=minecraft:minecart,limit=1]");
		ctx.waitTicks(20);
		ctx.getInput().holdKeyFor(options -> options.keyJump, 3);
		java.util.Set<String> flashed = new java.util.TreeSet<>();
		for (int i = 0; i < 40; i++) {
			ctx.waitTick();
			flashed.addAll(headlightStates());
		}
		console("ride Tester dismount");
		System.out.println("[plaintest] after the driver pressed Space: " + flashed);
		if (!flashed.contains("lit")) {
			throw new AssertionError("pressing Space in a roadster should flash its headlights, saw " + flashed);
		}
	}

	private java.util.Set<String> headlightStates() {
		return ctx.computeOnClient(mc -> {
			java.util.Set<String> out = new java.util.TreeSet<>();
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.Display.ItemDisplay d && d.getVehicle() != null) {
					var data = d.getItemStack().get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
					if (data != null && !data.strings().isEmpty()) {
						out.add(data.strings().get(0));
					}
				}
			}
			return out;
		});
	}

	/** Holding an iron ingot should put the dirt bike in the recipe book, where its name can be searched. */
	private void recipes() {
		console("clear Tester", "recipe take Tester *", "give Tester minecraft:iron_ingot");
		ctx.waitTicks(20);
		String found = ctx.computeOnClient(mc -> {
			var ctxMap = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(mc.level);
			StringBuilder names = new StringBuilder();
			for (var collection : mc.player.getRecipeBook().getCollections()) {
				for (var entry : collection.getRecipes()) {
					ItemStack result = entry.display().result().resolveForFirstStack(ctxMap);
					names.append(result.getHoverName().getString()).append(';');
				}
			}
			return names.toString();
		});
		System.out.println("[plaintest] recipe book after picking up iron: " + found);
		if (!found.contains("Dirt Bike")) {
			throw new AssertionError("picking up iron should put the dirt bike in the recipe book, which has: " + found);
		}
		console("clear Tester", "give Tester midway_misc:guide");
		ctx.waitTicks(10);
		console("tp Tester 0 " + (Y + 30) + " -30 0 -90");
		ctx.waitTicks(10);
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitTicks(10);
		int page = ctx.computeOnClient(mc -> {
			var book = mc.player.getMainHandItem().get(DataComponents.WRITTEN_BOOK_CONTENT);
			if (book == null) {
				return -1;
			}
			for (int i = 0; i < book.pages().size(); i++) {
				if (book.pages().get(i).raw().getString().contains("Crafting grid, Dirt Bike")) {
					return i;
				}
			}
			return -1;
		});
		if (page < 0) {
			throw new AssertionError("the guide should have a page on making a bike");
		}
		ctx.runOnClient(mc -> {
			if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.BookViewScreen b) {
				b.setPage(page);
			}
		});
		ctx.waitTicks(5);
		ctx.takeScreenshot("guide_bike_recipe");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.waitTicks(5);
	}

	/** How many named Evandas the game sees within {@code r} blocks of x, z. */
	private int evandasNear(double x, double z, double r) {
		return ctx.computeOnClient(mc -> {
			int n = 0;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.decoration.Mannequin m && m.getCustomName() != null
						&& m.getCustomName().getString().equals("Evanda") && Math.hypot(e.getX() - x, e.getZ() - z) < r) {
					n++;
				}
			}
			return n;
		});
	}

	/** Evanda's home: he appears there by himself, says where with /evanda, and comes back after /kill. */
	private void evandaHome() {
		console("ride Tester dismount", "kill @e[type=!minecraft:player]", "gamemode creative Tester",
				"fill 0 " + Y + " 64 30 " + (Y + 12) + " 90 minecraft:air",
				"fill 0 " + (Y - 1) + " 64 30 " + (Y - 1) + " 90 minecraft:grass_block",
				"tp Tester 15.5 " + Y + " 80.5 180 0");
		ctx.waitTicks(40);
		// the test server starts with the home turned off, so it stays out of the other scenes
		console("midwaymisc set evandaAutoSpawn true");
		ctx.waitTicks(20);
		console("execute as Tester at Tester run midwaymisc evanda home", "tp Tester 15.5 " + Y + " 86.5 180 10", "evanda");
		int there = 0;
		for (int wait = 0; wait < 10 && there == 0; wait++) {
			ctx.waitTicks(20);
			there = evandasNear(15.5, 80.5, 6);
		}
		String log = serverLog();
		boolean told = log.contains("Evanda lives at 15 " + Y + " 80");
		console("kill @e[type=midway_misc:evanda]");
		ctx.waitTicks(30);
		int afterKill = evandasNear(15.5, 80.5, 30);
		int back = 0;
		for (int wait = 0; wait < 15 && back == 0; wait++) {
			ctx.waitTicks(20);
			back = evandasNear(15.5, 80.5, 6);
		}
		shot("evanda_home", 15.5, Y + 0.2, 86.5, 180, 10);
		System.out.printf("[plaintest] Evanda's home: %d there, /evanda told where: %s, %d after /kill, %d back later%n", there, told, afterKill, back);
		console("midwaymisc set evandaAutoSpawn false", "kill @e[type=midway_misc:evanda]");
		if (there != 1) {
			throw new AssertionError("exactly one Evanda should be at his home, saw " + there);
		}
		if (!told) {
			throw new AssertionError("/evanda should say where he lives");
		}
		if (afterKill != 0 || back != 1) {
			throw new AssertionError("after /kill he should be gone, then back home a few seconds later: " + afterKill + " then " + back);
		}
	}

	private String serverLog() {
		try {
			return java.nio.file.Files.readString(java.nio.file.Path.of(System.getProperty("plaintest.console")).resolveSibling("srv.log"));
		} catch (IOException e) {
			return "";
		}
	}

	/** What the plain game knows of the first mannequin it sees. */
	private String seeEvanda() {
		return ctx.computeOnClient(mc -> {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.decoration.Mannequin m) {
					return "mannequin name=" + (m.getCustomName() == null ? null : m.getCustomName().getString())
							+ " skin=" + m.getProfile().skinPatch().body().map(t -> t.id().toString()).orElse("none")
							+ " holding=" + m.getMainHandItem().get(DataComponents.ITEM_MODEL);
				}
			}
			return "no mannequin";
		});
	}

	/** Evanda: drawn with his skin, talks, and doesn't take kindly to being hit. */
	private void evanda() {
		// the test server is peaceful, where mobs (pecking chickens included) do no damage
		console("ride Tester dismount", "kill @e[type=!minecraft:player]", "gamemode creative Tester", "effect clear Tester", "difficulty easy",
				"fill 0 " + Y + " 20 30 " + (Y + 12) + " 60 minecraft:air",
				"fill 0 " + (Y - 1) + " 20 30 " + (Y - 1) + " 60 minecraft:grass_block",
				"tp Tester 10.5 " + Y + " 50.5 0 0", "clear Tester", "tag Tester remove dummy");
		// land in creative first, so a fall carried over from an earlier scene can't hurt
		ctx.runOnClient(mc -> mc.player.getAbilities().flying = false);
		ctx.waitTicks(20);
		console("gamemode survival Tester", "effect give Tester minecraft:instant_health 1 5 true");
		ctx.waitTicks(10);
		console("execute as Tester at Tester rotated 0 0 run midwaymisc evanda");
		// after a long teleport the game may take a few seconds to load the spot and hear about him
		String seen = "no mannequin";
		for (int wait = 0; wait < 10 && seen.equals("no mannequin"); wait++) {
			ctx.waitTicks(20);
			seen = seeEvanda();
		}
		System.out.println("[plaintest] Evanda as seen by a plain game: " + seen);
		if (!seen.contains("name=Evanda") || !seen.contains("midway_misc:entity/evanda") || !seen.contains("purple_book")) {
			throw new AssertionError("a plain game should see Evanda as a named mannequin with his skin and book: " + seen);
		}
		ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		ctx.takeScreenshot("evanda");
		ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

		// talk to him: a line, and (first time today) some food
		ctx.runOnClient(mc -> mc.player.setXRot(10));
		ctx.waitTicks(2);
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitTicks(20);
		int food = ctx.computeOnClient(mc -> {
			int n = 0;
			for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
				if (!mc.player.getInventory().getItem(i).isEmpty()) {
					n += mc.player.getInventory().getItem(i).getCount();
				}
			}
			return n;
		});
		System.out.println("[plaintest] items after talking to Evanda: " + food);
		if (food == 0) {
			throw new AssertionError("Evanda should hand over some food the first time each day");
		}

		// hit him: up you go, no fall damage, then chickens
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		double startY = ctx.computeOnClient(mc -> mc.player.getY());
		double startZ = ctx.computeOnClient(mc -> mc.player.getZ());
		ctx.getInput().pressKey(options -> options.keyAttack);
		double peak = startY;
		float afterLanding = health;
		for (int i = 0; i < 100; i++) {
			ctx.waitTick();
			peak = Math.max(peak, ctx.computeOnClient(mc -> mc.player.getY()));
			if (peak - startY > 1 && ctx.computeOnClient(mc -> mc.player.onGround())) {
				ctx.waitTicks(2);
				afterLanding = ctx.computeOnClient(mc -> mc.player.getHealth());
				break;
			}
		}
		double back = startZ - ctx.computeOnClient(mc -> mc.player.getZ());
		ctx.waitTicks(10);
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			mc.player.setXRot(30);
			if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
		});
		ctx.waitTicks(3);
		ctx.takeScreenshot("evanda_chickens");
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
		});
		int chickens = ctx.computeOnClient(mc -> {
			int n = 0;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.animal.chicken.Chicken && e.distanceTo(mc.player) < 6) {
					n++;
				}
			}
			return n;
		});
		float afterPecks = afterLanding;
		for (int i = 0; i < 140; i++) {
			ctx.waitTick();
			afterPecks = Math.min(afterPecks, ctx.computeOnClient(mc -> mc.player.getHealth()));
		}
		// a flat world grows its own chickens out in the fields, so count only those near the player
		int chickensLeft = ctx.computeOnClient(mc -> {
			int n = 0;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.animal.chicken.Chicken && e.distanceTo(mc.player) < 6) {
					n++;
				}
			}
			return n;
		});
		System.out.printf("[plaintest] hit Evanda: rose %.1f blocks and landed %.1f blocks back, health %.1f -> %.1f on landing, lowest %.1f while pecked, %d chickens, %d left after%n",
				peak - startY, back, health, afterLanding, afterPecks, chickens, chickensLeft);
		console("gamemode creative Tester", "difficulty peaceful");
		if (peak - startY < 12) {
			throw new AssertionError("hitting Evanda should launch the player about 14 blocks up, rose " + (peak - startY));
		}
		if (back < 12) {
			throw new AssertionError("hitting Evanda should throw the player about 15 blocks back, landed " + back + " back");
		}
		if (afterLanding < health - 0.01) {
			throw new AssertionError("the landing should do no damage, health went " + health + " -> " + afterLanding);
		}
		if (chickens < 4) {
			throw new AssertionError("chickens should surround the player after landing, saw " + chickens);
		}
		if (afterPecks >= afterLanding) {
			throw new AssertionError("the chickens should peck a little, health stayed " + afterPecks);
		}
		if (chickensLeft > 0) {
			throw new AssertionError("the chickens should be gone after a few seconds, " + chickensLeft + " left");
		}
	}

	/** Pictures for the README (only when asked for by name, not part of "all"). */
	private void readme() {
		int z0 = 22;
		console("ride Tester dismount", "kill @e[type=!minecraft:player]",
				"fill 0 " + Y + " " + z0 + " 70 " + (Y + 8) + " 40 minecraft:air",
				"fill 0 " + (Y - 1) + " " + z0 + " 70 " + (Y - 1) + " 40 minecraft:grass_block",
				"time set 6000");
		ctx.waitTicks(10);

		// a row of painted bikes
		int[] colors = {0xB02E26, 0x3C44AA, 0xF9FFFE, 0x5E7C16, 0xFED83D, 0x1D1D21};
		for (int i = 0; i < colors.length; i++) {
			console(String.format("summon midway_misc:dirt_bike %.1f %d %.1f {Rotation:[-60f,0f],Color:%d}", 6.5 + i * 2.2, Y, 26.5, colors[i]));
		}
		ctx.waitTicks(20);
		shot("readme_bikes", 12.0, Y + 2.2, 21.0, 0, 18);

		// Evanda, looking at the camera
		console("kill @e[type=midway_misc:dirt_bike]", "kill @e[type=minecraft:item]");
		ctx.waitTicks(5);
		console("summon midway_misc:evanda 20.5 " + Y + " 26.5 {Rotation:[180f,0f]}");
		ctx.waitTicks(30);
		shot("readme_evanda", 19.6, Y + 0.6, 24.0, -20, 8);
		console("kill @e[type=midway_misc:evanda]");

		// a parked roadster flashing its headlights as another one drives past
		console("kill @e[type=midway_misc:dirt_bike]",
				"fill 10 " + Y + " 30 60 " + Y + " 30 minecraft:rail[shape=east_west]",
				"fill 10 " + Y + " 28 60 " + Y + " 28 minecraft:rail[shape=east_west]",
				"summon minecraft:minecart 33.5 " + Y + " 30.5");
		ctx.waitTicks(10);
		console(String.format("tp Tester 37.5 %.1f 31.8 120 18", Y + 1.4));
		ctx.waitTicks(40);
		ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		console("summon minecraft:minecart 12.5 " + Y + " 28.5 {Motion:[1.2d,0d,0d]}");
		for (int i = 0; i < 100; i++) {
			ctx.waitTick();
			if (headlightStates().contains("lit")) {
				ctx.waitTicks(2);
				break;
			}
		}
		ctx.takeScreenshot("readme_roadster_flash");
		ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		console("kill @e[type=minecraft:minecart]", "fill 10 " + Y + " 28 60 " + Y + " 30 minecraft:air");

		// the test loop an operator gets from /midwaymisc track
		console("tp Tester 2 " + Y + " 23 0 0");
		ctx.waitTicks(10);
		console("execute as Tester at Tester run midwaymisc track");
		ctx.waitTicks(30);
		// a spectator camera stays where it is put
		console("kill @e[type=minecraft:item]", "gamemode spectator Tester");
		shot("readme_test_loop", 14.0, Y + 11, 19.0, 0, 50);
		console("gamemode creative Tester");

	}

	private void shot(String name, double x, double y, double z, float yaw, float pitch) {
		// creative flight, so the camera doesn't fall while it waits
		ctx.runOnClient(mc -> {
			if (mc.player.getVehicle() == null && mc.player.getAbilities().mayfly) {
				mc.player.getAbilities().flying = true;
				mc.player.onUpdateAbilities();
			}
		});
		console(String.format("tp Tester %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		ctx.waitTicks(30);
		ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		ctx.waitTicks(2);
		ctx.takeScreenshot(name);
		ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
	}

	private void console(String... commands) {
		String pipe = System.getProperty("plaintest.console", "");
		if (pipe.isEmpty()) {
			throw new IllegalStateException("set -Dplaintest.console to the server console's named pipe");
		}
		try (Writer w = new FileWriter(pipe, true)) {
			for (String c : commands) {
				w.write(c + "\n");
			}
		} catch (IOException e) {
			throw new IllegalStateException("couldn't write to the server console at " + pipe, e);
		}
		ctx.waitTicks(2);
	}
}
