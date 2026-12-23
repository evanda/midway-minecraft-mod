package org.remingtons.ligandlab.block;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a block for plain games with a display entity in the block's space, for blocks whose look changes in ways a
 * block model can't show (a color that comes from the block entity). Rechecks what to show twice a second.
 */
public class BlockModelHolder extends ElementHolder {
	private final ServerLevel level;
	private final BlockPos pos;
	private final Function<ServerLevel, ItemStack> look;
	private final ItemDisplayElement display = new ItemDisplayElement();
	private ItemStack shown = ItemStack.EMPTY;
	private boolean firstTick = true;

	/**
	 * {@code initial} is shown until the first tick: holders are made while their chunk loads, when reading the world
	 * (the block entity, say) would wait on that same chunk.
	 */
	public BlockModelHolder(ServerLevel level, BlockPos pos, ItemStack initial, Function<ServerLevel, ItemStack> look) {
		this.level = level;
		this.pos = pos;
		this.look = look;
		display.setItemDisplayContext(ItemDisplayContext.NONE);
		display.setViewRange(1.0F);
		// item displays turn their item half a turn; undo it so the block model lines up as it would in the world
		display.setRightRotation(new org.joml.Quaternionf().rotateY((float) Math.PI));
		shown = initial;
		display.setItem(initial);
		addElement(display);
	}

	public BlockPos pos() {
		return pos;
	}

	@Override
	protected void onTick() {
		if (firstTick || (level.getGameTime() + pos.hashCode()) % 10 == 0) {
			firstTick = false;
			refresh();
		}
	}

	public void refresh() {
		ItemStack next = look.apply(level);
		if (!ItemStack.matches(next, shown)) {
			shown = next;
			display.setItem(next);
			display.tick();
		}
	}
}
