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
			console("kill @e[type=midway_misc:dirt_bike]");
			for (int i = 0; i < 4; i++) {
				console("summon midway_misc:dirt_bike " + (i * 3 + 0.5) + " " + Y + " 30.5 {Rotation:[" + (i * 90) + "f,0f]}");
			}
			// looking straight down while facing south: screen top is south, screen left is east
			shot("orient_bikes_yaw_0_90_180_270_from_east", 4.5, Y + 9, 30.5, 0, 90);
		}
		if (wants(scenes, "kit")) {
			kitAndTrack();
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
				if (e instanceof net.minecraft.world.entity.animal.equine.AbstractHorse || e instanceof net.minecraft.world.entity.vehicle.minecart.AbstractMinecart) {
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

	private void shot(String name, double x, double y, double z, float yaw, float pitch) {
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
