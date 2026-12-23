package org.remingtons.heattreat.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.remingtons.heattreat.logic.HeatTreatModel;
import org.remingtons.heattreat.logic.HeatTreatModel.Props;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.SteelData;

/** A steel tool that can be hardened, tempered and annealed. */
public class HeatTreatableItem extends Item {
	public HeatTreatableItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (level.getGameTime() % 10 == 0) {
			State before = HeatTreating.get(stack).stateValue();
			HeatTreating.tick(stack, level.getGameTime());
			if (before != State.TEMPERED && HeatTreating.get(stack).stateValue() == State.TEMPERED
					&& owner instanceof net.minecraft.server.level.ServerPlayer sp) {
				org.remingtons.heattreat.help.EventTrigger.fire(sp, "temper");
			}
		}
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity owner) {
		boolean r = super.mineBlock(stack, level, state, pos, owner);
		if (!level.isClientSide() && (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.OBSIDIAN) || state.is(BlockTags.STONE_ORE_REPLACEABLES)
				|| state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES))) {
			HeatState s = HeatTreating.get(stack);
			double chance = HeatTreatModel.chipChance(SteelData.get(), s.carbonLevel(), s.stateValue(), s.temperValue());
			if (chance > 0 && owner.getRandom().nextDouble() < chance) {
				int chip = Math.max(1, stack.getMaxDamage() / 20);
				stack.hurtAndBreak(chip, owner, EquipmentSlot.MAINHAND);
				if (owner instanceof net.minecraft.world.entity.player.Player p) {
					p.sendOverlayMessage(Component.translatable("heat_treat.chipped").withStyle(ChatFormatting.GOLD));
				}
			}
		}
		return r;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		HeatState s = HeatTreating.get(stack);
		Props p = HeatTreating.props(stack);
		out.accept(Component.translatable("heat_treat.tooltip.carbon." + s.carbon()).withStyle(ChatFormatting.GRAY));
		Component state = s.stateValue() == State.TEMPERED
				? Component.translatable("heat_treat.tooltip.tempered", Component.translatable("heat_treat.temper." + s.temper()))
				: Component.translatable("heat_treat.state." + s.state());
		out.accept(Component.translatable("heat_treat.tooltip.state", state,
				Component.translatable("heat_treat.micro." + HeatTreatModel.microstructure(s.stateValue()))).withStyle(ChatFormatting.GRAY));
		out.accept(Component.translatable("heat_treat.tooltip.props", p.hardness(), p.toughness()).withStyle(ChatFormatting.DARK_AQUA));
		double chip = HeatTreatModel.chipChance(SteelData.get(), s.carbonLevel(), s.stateValue(), s.temperValue());
		if (chip > 0) {
			out.accept(Component.translatable("heat_treat.tooltip.brittle").withStyle(ChatFormatting.RED));
		}
	}
}
