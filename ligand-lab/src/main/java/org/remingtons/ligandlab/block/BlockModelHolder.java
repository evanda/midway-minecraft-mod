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

	public BlockModelHolder(ServerLevel level, BlockPos pos, Function<ServerLevel, ItemStack> look) {
		this.level = level;
		this.pos = pos;
		this.look = look;
		display.setItemDisplayContext(ItemDisplayContext.NONE);
		display.setViewRange(1.0F);
		refresh();
		addElement(display);
	}

	public BlockPos pos() {
		return pos;
	}

	@Override
	protected void onTick() {
		if ((level.getGameTime() + pos.hashCode()) % 10 == 0) {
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
