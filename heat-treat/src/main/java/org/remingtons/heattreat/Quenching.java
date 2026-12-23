package org.remingtons.heattreat;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.remingtons.heattreat.block.OilCauldronBlock;
import org.remingtons.heattreat.item.HeatTreating;
import org.remingtons.heattreat.logic.HeatTreatModel.Medium;

/** Quenching a hot tool in a water or oil cauldron, and filling a cauldron with quench oil. */
public final class Quenching {
	private Quenching() {
	}

	static void register() {
		UseBlockCallback.EVENT.register(Quenching::onUse);
	}

	public static InteractionResult onUse(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		// Fabric runs this before vanilla's spectator check
		if (player.isSpectator()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		boolean water = state.is(Blocks.WATER_CAULDRON);
		boolean oil = state.is(HTContent.OIL_CAULDRON);
		if (HeatTreating.treatable(stack) && (water || oil)) {
			if (!level.isClientSide()) {
				quench(player, (ServerLevel) level, hand, stack, pos, water ? Medium.WATER : Medium.OIL);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(HTContent.QUENCH_OIL) && (state.is(Blocks.CAULDRON) || (oil && state.getValue(OilCauldronBlock.LEVEL) < 3))) {
			if (!level.isClientSide()) {
				int lvl = oil ? state.getValue(OilCauldronBlock.LEVEL) + 1 : 1;
				level.setBlockAndUpdate(pos, HTContent.OIL_CAULDRON.defaultBlockState().setValue(OilCauldronBlock.LEVEL, lvl));
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
					ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
					if (!player.getInventory().add(bottle)) {
						player.spawnAtLocation((ServerLevel) level, bottle);
					}
				}
				level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1, 0.8F);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Items.GLASS_BOTTLE) && oil) {
			if (!level.isClientSide()) {
				int lvl = state.getValue(OilCauldronBlock.LEVEL);
				level.setBlockAndUpdate(pos, lvl > 1 ? state.setValue(OilCauldronBlock.LEVEL, lvl - 1) : Blocks.CAULDRON.defaultBlockState());
				stack.consume(1, player);
				ItemStack bottle = new ItemStack(HTContent.QUENCH_OIL);
				if (!player.getInventory().add(bottle)) {
					player.spawnAtLocation((ServerLevel) level, bottle);
				}
				level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 0.8F);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	public static void quench(Player player, ServerLevel level, InteractionHand hand, ItemStack stack, BlockPos pos, Medium medium) {
		HeatTreating.QuenchResult r = HeatTreating.quench(stack, level.getGameTime(), medium, level.getRandom());
		double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
		switch (r) {
			case HARDENED -> {
				if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
					org.remingtons.heattreat.help.EventTrigger.fire(sp, "quench");
				}
				level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1, medium == Medium.WATER ? 1.2F : 0.7F);
				level.sendParticles(medium == Medium.WATER ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE, x, y, z, 12, 0.2, 0.2, 0.2, 0.02);
				var p = HeatTreating.props(stack);
				player.sendOverlayMessage(Component.translatable("heat_treat.quench.hardened", Component.translatable("heat_treat.medium." + medium.key()),
						p.hardness(), p.toughness()));
			}
			case CRACKED -> {
				if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
					org.remingtons.heattreat.help.EventTrigger.fire(sp, "crack");
				}
				player.setItemInHand(hand, new ItemStack(HTContent.STEEL_SCRAP, 2));
				level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 1, 0.8F);
				level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1, 1.2F);
				player.sendSystemMessage(Component.translatable("heat_treat.quench.cracked", Component.translatable("heat_treat.medium." + medium.key())));
			}
			default -> {
				level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6F, 1.0F);
				player.sendOverlayMessage(Component.translatable("heat_treat.quench.too_cool"));
			}
		}
	}
}
