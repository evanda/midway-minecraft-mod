package org.remingtons.midwaymisc.help;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.block.JumpRampBlock;

/**
 * Operator shortcuts for trying everything without mining or crafting: {@code /midwaymisc kit} hands over a set of
 * items from all three mods (whichever are installed), and {@code /midwaymisc track} builds a small powered rail loop
 * with a roadster on it, a dirt bike and a jump ramp, starting where you stand.
 */
public final class KitCommand {
	private KitCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("midwaymisc")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("kit").executes(KitCommand::kit))
				.then(Commands.literal("track").executes(KitCommand::track))
				.then(Commands.literal("evanda").executes(KitCommand::evanda)
						.then(Commands.literal("home").executes(KitCommand::evandaHome))));
		// anyone can ask where Evanda lives
		dispatcher.register(Commands.literal("evanda").executes(KitCommand::whereIsEvanda));
	}

	/** Item ids and counts; ids of mods that aren't installed are skipped. */
	static final String[][] KIT = {
			{"midway_misc:guide", "1"}, {"minecraft:minecart", "2"}, {"minecraft:rail", "64"}, {"minecraft:powered_rail", "16"},
			{"minecraft:redstone_block", "16"}, {"midway_misc:dirt_bike", "1"}, {"midway_misc:course_wand", "1"},
			{"midway_misc:race_controller", "1"}, {"midway_misc:start_finish_gate", "1"}, {"midway_misc:checkpoint_gate", "2"},
			{"midway_misc:leaderboard", "1"}, {"midway_misc:jump_ramp", "4"},
			{"ligand_lab:lab_bench", "1"}, {"ligand_lab:crystallizer", "2"}, {"ligand_lab:copper_ii_salt", "4"},
			{"ligand_lab:nickel_ii_salt", "4"}, {"ligand_lab:ammonia_flask", "4"}, {"ligand_lab:ethylenediamine", "4"},
			{"minecraft:water_bucket", "1"}, {"ligand_lab:paramagnetic_charm", "1"},
			{"heat_treat:forge", "1"}, {"heat_treat:alloy_crucible", "1"}, {"minecraft:coal", "16"}, {"minecraft:cauldron", "1"},
			{"heat_treat:quench_oil", "4"}, {"heat_treat:medium_carbon_steel_ingot", "8"}, {"heat_treat:steel_pickaxe", "1"},
			{"heat_treat:tin_ingot", "4"}, {"minecraft:copper_ingot", "8"}};

	private static int kit(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		int given = 0;
		for (ItemStack stack : kitStacks()) {
			if (!player.getInventory().add(stack)) {
				player.spawnAtLocation((ServerLevel) player.level(), stack);
			}
			given++;
		}
		int n = given;
		ctx.getSource().sendSuccess(() -> Component.literal("Gave the Midway Misc test kit (" + n + " stacks). Try /midwaymisc track for a ready-made loop."), false);
		return given;
	}

	public static List<ItemStack> kitStacks() {
		List<ItemStack> out = new ArrayList<>();
		for (String[] e : KIT) {
			Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(e[0])).orElse(Items.AIR);
			if (item != Items.AIR) {
				out.add(new ItemStack(item, Integer.parseInt(e[1])));
			}
		}
		return out;
	}

	private static int track(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		ServerLevel level = (ServerLevel) player.level();
		BlockPos origin = player.blockPosition().offset(2, 0, 2);
		build(level, origin);
		ctx.getSource().sendSuccess(() -> Component.literal("Built a test loop at " + origin.toShortString()
				+ ". Right-click the roadster to get in; the powered rails keep it going."), true);
		return 1;
	}

	/** Moves Evanda's home to where you stand. */
	private static int evandaHome(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		if (player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) {
			ctx.getSource().sendFailure(Component.literal("Evanda's home has to be in the overworld."));
			return 0;
		}
		org.remingtons.midwaymisc.npc.EvandaHome.moveHome((ServerLevel) player.level(), player.blockPosition());
		BlockPos p = player.blockPosition();
		ctx.getSource().sendSuccess(() -> Component.literal("Evanda lives here now, at " + p.getX() + " " + p.getY() + " " + p.getZ() + "."), true);
		return 1;
	}

	/** Tells you where Evanda lives and how far that is. */
	private static int whereIsEvanda(CommandContext<CommandSourceStack> ctx) {
		BlockPos home = org.remingtons.midwaymisc.npc.EvandaHome.home();
		if (home == null) {
			ctx.getSource().sendSuccess(() -> Component.literal("Evanda doesn't have a home on this server."), false);
			return 0;
		}
		String where = org.remingtons.midwaymisc.npc.EvandaHome.where();
		String text = "Evanda lives at " + home.getX() + " " + home.getY() + " " + home.getZ() + (where.isEmpty() ? "" : ", in " + where);
		if (ctx.getSource().getEntity() != null && ctx.getSource().getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
			net.minecraft.world.phys.Vec3 me = ctx.getSource().getPosition();
			double dx = home.getX() + 0.5 - me.x;
			double dz = home.getZ() + 0.5 - me.z;
			long dist = Math.round(Math.sqrt(dx * dx + dz * dz));
			text += ", " + dist + " blocks " + direction(dx, dz) + " of you";
		}
		String msg = text + ".";
		ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}

	/** North, northeast and so on for a step of dx, dz (Minecraft's north is -z). */
	static String direction(double dx, double dz) {
		String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
		double deg = Math.toDegrees(Math.atan2(-dx, dz)); // 0 = south, 90 = west
		int i = (int) Math.floorMod(Math.round(deg / 45.0), 8);
		return names[i];
	}

	/** Places Evanda two blocks in front of you, facing you. */
	private static int evanda(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		ServerLevel level = (ServerLevel) player.level();
		var npc = ModContent.EVANDA.create(level, EntitySpawnReason.COMMAND);
		if (npc == null) {
			return 0;
		}
		net.minecraft.world.phys.Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize().scale(2);
		npc.snapTo(player.getX() + look.x, player.getY(), player.getZ() + look.z, player.getYRot() + 180F, 0F);
		npc.setYHeadRot(player.getYRot() + 180F);
		npc.setYBodyRot(player.getYRot() + 180F);
		level.addFreshEntity(npc);
		ctx.getSource().sendSuccess(() -> Component.literal("Evanda is here. Right-click him to talk."), true);
		return 1;
	}

	/** A 20 x 10 rail loop on a stone floor, its long sides powered, with a roadster, a dirt bike and two jump ramps. */
	public static void build(ServerLevel level, BlockPos o) {
		int w = 20;
		int d = 10;
		for (int x = -1; x <= w; x++) {
			for (int z = -1; z <= d + 5; z++) {
				level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
				for (int y = 0; y < 3; y++) {
					level.setBlockAndUpdate(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
				}
			}
		}
		for (int x = 0; x < w; x++) {
			for (int z : new int[] {0, d - 1}) {
				boolean powered = x % 4 == 2;
				BlockPos p = o.offset(x, 0, z);
				if (powered) {
					level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
					level.setBlockAndUpdate(p, Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST)
							.setValue(PoweredRailBlock.POWERED, true));
				} else {
					rail(level, p, RailShape.EAST_WEST);
				}
			}
		}
		for (int z = 1; z < d - 1; z++) {
			rail(level, o.offset(0, 0, z), RailShape.NORTH_SOUTH);
			rail(level, o.offset(w - 1, 0, z), RailShape.NORTH_SOUTH);
		}
		rail(level, o, RailShape.SOUTH_EAST);
		rail(level, o.offset(w - 1, 0, 0), RailShape.SOUTH_WEST);
		rail(level, o.offset(w - 1, 0, d - 1), RailShape.NORTH_WEST);
		rail(level, o.offset(0, 0, d - 1), RailShape.NORTH_EAST);

		Minecart cart = EntityTypes.MINECART.create(level, EntitySpawnReason.COMMAND);
		if (cart != null) {
			cart.snapTo(o.getX() + 5.5, o.getY(), o.getZ() + 0.5);
			level.addFreshEntity(cart);
		}
		DirtBikeEntity bike = ModContent.DIRT_BIKE.create(level, EntitySpawnReason.COMMAND);
		if (bike != null) {
			bike.snapTo(o.getX() + 4.5, o.getY(), o.getZ() + d + 2.5, -90F, 0F);
			level.addFreshEntity(bike);
		}
		for (int x : new int[] {10, 11}) {
			level.setBlockAndUpdate(o.offset(x, 0, d + 2), ModContent.JUMP_RAMP.defaultBlockState().setValue(JumpRampBlock.FACING, Direction.EAST));
		}
	}

	private static void rail(ServerLevel level, BlockPos p, RailShape shape) {
		BlockState s = Blocks.RAIL.defaultBlockState();
		level.setBlockAndUpdate(p, s.setValue(((BaseRailBlock) Blocks.RAIL).getShapeProperty(), shape));
	}
}
