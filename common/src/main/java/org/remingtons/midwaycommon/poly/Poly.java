package org.remingtons.midwaycommon.poly;

import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.Items;

/**
 * How plain, unmodded games see this mod. Polymer swaps each of our items for a vanilla stand-in that
 * carries our model, and the server sends the models and textures as a resource pack when a player joins.
 *
 * <p>Shared source: the template lives in {@code common/src/main/java} and {@code gradle/mod.gradle} copies it into
 * each mod under that mod's own package and namespace. Edit the template, not the copy in {@code build/}.
 */
public final class Poly {
	/** This mod's namespace; the build fills it in for each mod. */
	public static final String NAMESPACE = "@MOD_ID@";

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

	/**
	 * A plain item wearing one of our display models (items/display/&lt;name&gt;.json in the pack), for display entities.
	 * {@code variant}, if not null, picks a case of the model's select on custom model data (strings, index 0);
	 * {@code rgb}, if not negative, tints the parts the model marks for dye (only its low 24 bits count).
	 */
	public static ItemStack displayModel(String name, String variant, int rgb) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(NAMESPACE, "display/" + name));
		if (variant != null) {
			stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(variant), List.of()));
		}
		if (rgb >= 0) {
			stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb & 0xFFFFFF));
		}
		return stack;
	}
}
