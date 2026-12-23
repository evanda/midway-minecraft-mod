package org.remingtons.midwaymisc.poly;

import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * How plain, unmodded games see this mod. Polymer swaps each of our items for a vanilla stand-in that
 * carries our model, and the server sends the models and textures as a resource pack when a player joins.
 */
public final class Poly {
	private Poly() {
	}

	/** Puts this mod's assets in the server's resource pack and asks players to accept it. */
	public static void initPack(String modId) {
		PolymerResourcePackUtils.addModAssets(modId);
		PolymerResourcePackUtils.markAsRequired();
	}

	/** Shows the item to plain games as {@code base}, with our model. */
	public static void item(Item item, Item base) {
		PolymerItem.registerOverlay(item, (stack, context) -> base);
	}

	/** Shows the item as paper with our model: the stand-in for items with no vanilla behavior to borrow. */
	public static void item(Item item) {
		item(item, Items.PAPER);
	}
}
