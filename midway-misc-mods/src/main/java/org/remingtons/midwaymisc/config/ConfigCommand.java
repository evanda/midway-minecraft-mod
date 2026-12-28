package org.remingtons.midwaymisc.config;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;

/**
 * {@code /midwaymisc} shows the settings, each numeric one with its allowed range, and
 * {@code /midwaymisc set <name> <value>} changes one, saying so when a value was pulled into range. Server operators
 * only. Replaces the old settings screen, which needed the mod on each player's computer.
 */
public final class ConfigCommand {
	private ConfigCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
		for (Field f : RoadsterConfig.class.getFields()) {
			if (Modifier.isStatic(f.getModifiers()) || f.getName().equals("configVersion")) {
				continue;
			}
			Class<?> t = f.getType();
			if (t == boolean.class) {
				set.then(Commands.literal(f.getName()).then(Commands.argument("value", BooleanArgument.bool())
						.executes(ctx -> change(ctx, f, BooleanArgument.getBool(ctx, "value")))));
			} else if (t == int.class) {
				set.then(Commands.literal(f.getName()).then(Commands.argument("value", IntegerArgument.integer())
						.executes(ctx -> change(ctx, f, IntegerArgument.getInteger(ctx, "value")))));
			} else if (t == double.class) {
				set.then(Commands.literal(f.getName()).then(Commands.argument("value", DoubleArgument.doubleArg())
						.executes(ctx -> change(ctx, f, DoubleArgument.getDouble(ctx, "value")))));
			}
		}
		dispatcher.register(Commands.literal("midwaymisc")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(ConfigCommand::show)
				.then(set)
				.then(Commands.literal("reload").executes(ctx -> {
					Configs.set(RoadsterConfig.load(Configs.file()), false);
					org.remingtons.midwaymisc.pack.PackRedirect.recheck();
					ctx.getSource().sendSuccess(() -> Component.literal("Reloaded config/midway_misc.json"), true);
					return 1;
				})));
	}

	private static int show(CommandContext<CommandSourceStack> ctx) {
		RoadsterConfig cfg = Configs.get();
		ctx.getSource().sendSuccess(() -> Component.literal("Midway Misc settings (change with /midwaymisc set <name> <value>):")
				.withStyle(ChatFormatting.GOLD), false);
		for (Field f : RoadsterConfig.class.getFields()) {
			if (Modifier.isStatic(f.getModifiers()) || f.getName().equals("configVersion")) {
				continue;
			}
			try {
				Object v = f.get(cfg);
				RoadsterConfig.Range r = RoadsterConfig.range(f.getName());
				MutableComponent line = Component.literal("  " + f.getName() + " = ")
						.append(Component.literal(String.valueOf(v)).withStyle(ChatFormatting.AQUA));
				if (r != null) {
					line.append(Component.literal(" (" + r.describe(f.getType() == int.class) + ")").withStyle(ChatFormatting.GRAY));
				}
				ctx.getSource().sendSuccess(() -> line, false);
			} catch (IllegalAccessException e) {
				// public fields only
			}
		}
		return 1;
	}

	private static int change(CommandContext<CommandSourceStack> ctx, Field f, Object value) {
		RoadsterConfig cfg = Configs.get().copy();
		try {
			f.set(cfg, value);
		} catch (IllegalAccessException e) {
			return 0;
		}
		Configs.set(cfg, true);
		if (f.getName().equals("packFromGitHub") || f.getName().equals("packBaseUrl")) {
			org.remingtons.midwaymisc.pack.PackRedirect.recheck();
		}
		Object read;
		try {
			read = f.get(Configs.get());
		} catch (IllegalAccessException e) {
			read = value;
		}
		Object stored = read;
		ctx.getSource().sendSuccess(() -> Component.literal(RoadsterConfig.describeChange(f.getName(), value, stored)), true);
		return 1;
	}
}
