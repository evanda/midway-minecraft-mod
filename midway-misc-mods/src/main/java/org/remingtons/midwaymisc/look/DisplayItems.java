package org.remingtons.midwaymisc.look;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import org.remingtons.midwaymisc.MidwayMisc;

/** Item stacks that display entities show: a plain item wearing one of our display models from the resource pack. */
public final class DisplayItems {
	private DisplayItems() {
	}

	/** {@code variant} picks a case of the model's select on custom model data (strings, index 0). */
	public static ItemStack model(String name, String variant) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "display/" + name));
		if (variant != null) {
			stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(variant), List.of()));
		}
		return stack;
	}

	public static ItemStack dyed(String name, int rgb) {
		ItemStack stack = model(name, null);
		stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
		return stack;
	}
}
