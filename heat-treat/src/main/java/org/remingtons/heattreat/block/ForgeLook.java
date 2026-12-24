package org.remingtons.heattreat.block;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The tool lying on the forge's coals, drawn for plain games by a display entity at full brightness so its glow reads
 * at night, plus the smoke and flames of a lit forge (sent as particles, since a plain game adds none of its own).
 */
public class ForgeLook extends ElementHolder {
	private final ServerLevel level;
	private final BlockPos pos;
	private final ItemDisplayElement item = new ItemDisplayElement();
	private ItemStack shown = ItemStack.EMPTY;
	private Direction facing;

	/** Made while the chunk loads, so it reads nothing from the world until its first tick. */
	ForgeLook(ServerLevel level, BlockPos pos) {
		this.level = level;
		this.pos = pos;
		item.setItemDisplayContext(ItemDisplayContext.FIXED);
		item.setBrightness(new Brightness(15, 15));
		item.setViewRange(1.0F);
		item.setScale(new Vector3f(0.6F));
		item.setTranslation(new Vector3f(0, 0.5F + 1F / 64F, 0));
		addElement(item);
	}

	@Override
	protected void onTick() {
		refresh();
		BlockState state = level.getBlockState(pos);
		if (state.hasProperty(ForgeBlock.LIT) && state.getValue(ForgeBlock.LIT) && level.getGameTime() % 4 == 0) {
			double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
			level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0.15, 0, 0.15, 0.01);
			if (level.getRandom().nextInt(3) == 0) {
				level.sendParticles(ParticleTypes.FLAME, x, y - 0.1, z, 1, 0.15, 0, 0.15, 0.005);
			}
		}
	}

	private void refresh() {
		BlockState state = level.getBlockState(pos);
		ItemStack now = level.getBlockEntity(pos) instanceof ForgeBlockEntity be ? be.item() : ItemStack.EMPTY;
		Direction f = state.hasProperty(ForgeBlock.FACING) ? state.getValue(ForgeBlock.FACING) : Direction.NORTH;
		// the forge rewrites the tool's heat record every tick; only a change the display can show (the item, its glow) is resent
		if (!ItemStack.matches(withoutHeat(now), withoutHeat(shown)) || f != facing) {
			shown = now.copy();
			facing = f;
			item.setItem(shown);
			item.setLeftRotation(new Quaternionf().rotateY((float) Math.toRadians(-f.toYRot())).rotateX((float) Math.toRadians(90)));
			item.tick();
		}
	}

	private static ItemStack withoutHeat(ItemStack stack) {
		if (!stack.has(org.remingtons.heattreat.HTContent.HEAT)) {
			return stack;
		}
		ItemStack copy = stack.copy();
		copy.remove(org.remingtons.heattreat.HTContent.HEAT);
		return copy;
	}
}
