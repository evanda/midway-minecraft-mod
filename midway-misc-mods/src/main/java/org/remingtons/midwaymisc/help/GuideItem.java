package org.remingtons.midwaymisc.help;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Midway Misc Guide. Plain games see a written book holding every chapter, which opens on their side with no
 * help from the server; the cover keeps our guide model.
 */
public class GuideItem extends Item implements PolymerItem {
	public GuideItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack stack, PacketContext context) {
		return Items.WRITTEN_BOOK;
	}

	@Override
	public void modifyBasePolymerItemStack(ItemStack out, ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
		out.set(DataComponents.WRITTEN_BOOK_CONTENT, GuideBook.content());
		// a written book's name shows its title in yellow; keep the guide's own name instead
		out.set(DataComponents.ITEM_NAME, stack.getItemName());
	}
}
