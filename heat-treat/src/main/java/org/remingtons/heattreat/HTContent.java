package org.remingtons.heattreat;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import eu.pb4.polymer.core.api.block.PolymerBlockUtils;
import eu.pb4.polymer.core.api.item.PolymerBlockItem;
import eu.pb4.polymer.core.api.other.PolymerComponent;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.remingtons.heattreat.poly.Models;
import org.remingtons.heattreat.poly.Poly;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import org.remingtons.heattreat.block.AlloyCrucibleBlock;
import org.remingtons.heattreat.block.AlloyCrucibleBlockEntity;
import org.remingtons.heattreat.block.ForgeBlock;
import org.remingtons.heattreat.block.ForgeBlockEntity;
import org.remingtons.heattreat.block.OilCauldronBlock;
import org.remingtons.heattreat.item.AlloyIngotItem;
import org.remingtons.heattreat.item.HeatState;
import org.remingtons.heattreat.item.HeatTreatableItem;

/** Everything Heat Treat adds. */
public final class HTContent {
	public static final String MOD_ID = "heat_treat";

	public static final DataComponentType<HeatState> HEAT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("heat"),
			DataComponentType.<HeatState>builder().persistent(HeatState.CODEC).networkSynchronized(HeatState.STREAM_CODEC).build());

	public static final Block TIN_ORE = block("tin_ore", Block::new, stoneOre());
	public static final Block DEEPSLATE_TIN_ORE = block("deepslate_tin_ore", Block::new, deepOre());
	public static final Block ZINC_ORE = block("zinc_ore", Block::new, stoneOre());
	public static final Block DEEPSLATE_ZINC_ORE = block("deepslate_zinc_ore", Block::new, deepOre());

	public static final Item RAW_TIN = item("raw_tin", Item::new);
	public static final Item RAW_ZINC = item("raw_zinc", Item::new);
	public static final Item TIN_INGOT = item("tin_ingot", Item::new);
	public static final Item ZINC_INGOT = item("zinc_ingot", Item::new);

	public static final Item BRONZE_INGOT = ingot("bronze_ingot");
	public static final Item BRASS_INGOT = ingot("brass_ingot");
	public static final Item CUPRONICKEL_INGOT = ingot("cupronickel_ingot");
	public static final Item MILD_STEEL_INGOT = ingot("mild_steel_ingot");
	public static final Item MEDIUM_CARBON_STEEL_INGOT = ingot("medium_carbon_steel_ingot");
	public static final Item HIGH_CARBON_STEEL_INGOT = ingot("high_carbon_steel_ingot");
	public static final Item STAINLESS_STEEL_INGOT = ingot("stainless_steel_ingot");
	public static final Item COBALT_CHROME_INGOT = ingot("cobalt_chrome_ingot");
	public static final Item STEEL_SCRAP = item("steel_scrap", p -> new AlloyIngotItem("heat_treat.tooltip.scrap", p));
	public static final Item QUENCH_OIL = item("quench_oil", p -> new AlloyIngotItem("heat_treat.tooltip.quench_oil", p.stacksTo(16)));

	public static final Block BRONZE_BLOCK = block("bronze_block", Block::new, metal(MapColor.COLOR_ORANGE));
	public static final Block BRASS_BLOCK = block("brass_block", Block::new, metal(MapColor.GOLD));
	public static final Block CUPRONICKEL_BLOCK = block("cupronickel_block", Block::new, metal(MapColor.METAL));
	public static final Block STEEL_BLOCK = block("steel_block", Block::new, metal(MapColor.METAL));

	public static final Block ALLOY_CRUCIBLE = block("alloy_crucible", AlloyCrucibleBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(2.0F).noOcclusion().lightLevel(AlloyCrucibleBlock::light));
	public static final Block FORGE = block("forge", ForgeBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops().strength(3.5F).lightLevel(s -> s.getValue(ForgeBlock.LIT) ? 13 : 0));
	public static final Block OIL_CAULDRON = registerBlock("oil_cauldron", OilCauldronBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(2.0F).noOcclusion());

	public static final BlockEntityType<ForgeBlockEntity> FORGE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("forge"),
			new BlockEntityType<>(ForgeBlockEntity::new, Set.of(FORGE)));
	public static final BlockEntityType<AlloyCrucibleBlockEntity> CRUCIBLE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			id("alloy_crucible"), new BlockEntityType<>(AlloyCrucibleBlockEntity::new, Set.of(ALLOY_CRUCIBLE)));

	// ---- tools ----
	public static final ToolMaterial BRONZE = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 200, 5.0F, 1.5F, 12, itemTag("bronze_tool_materials"));
	public static final ToolMaterial STEEL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 600, 7.0F, 2.5F, 12, itemTag("steel_ingots"));
	public static final ToolMaterial STAINLESS = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 800, 7.0F, 2.5F, 14,
			itemTag("stainless_tool_materials"));
	public static final ToolMaterial COBALT_CHROME = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 1000, 7.5F, 2.5F, 12,
			itemTag("cobalt_chrome_tool_materials"));

	public static final String[] TOOL_KINDS = {"pickaxe", "axe", "shovel", "hoe", "sword"};
	/** "steel_pickaxe" and so on, in creative tab order */
	public static final Map<String, Item> TOOLS = new LinkedHashMap<>();

	static {
		tools("bronze", BRONZE, false, false);
		tools("steel", STEEL, true, false);
		tools("stainless_steel", STAINLESS, true, false);
		tools("cobalt_chrome", COBALT_CHROME, false, true);
	}

	// ---- armor ----
	public static final ResourceKey<EquipmentAsset> STEEL_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, id("steel"));
	public static final ArmorMaterial STEEL_ARMOR = new ArmorMaterial(24, defense(), 11, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.0F,
			itemTag("steel_ingots"), STEEL_ASSET);
	public static final Item STEEL_HELMET = item("steel_helmet", p -> new Item(p.humanoidArmor(STEEL_ARMOR, ArmorType.HELMET)));
	public static final Item STEEL_CHESTPLATE = item("steel_chestplate", p -> new Item(p.humanoidArmor(STEEL_ARMOR, ArmorType.CHESTPLATE)));
	public static final Item STEEL_LEGGINGS = item("steel_leggings", p -> new Item(p.humanoidArmor(STEEL_ARMOR, ArmorType.LEGGINGS)));
	public static final Item STEEL_BOOTS = item("steel_boots", p -> new Item(p.humanoidArmor(STEEL_ARMOR, ArmorType.BOOTS)));

	public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("heat_treat"));

	private HTContent() {
	}

	private static Map<ArmorType, Integer> defense() {
		Map<ArmorType, Integer> m = new EnumMap<>(ArmorType.class);
		m.put(ArmorType.BOOTS, 2);
		m.put(ArmorType.LEGGINGS, 6);
		m.put(ArmorType.CHESTPLATE, 7);
		m.put(ArmorType.HELMET, 2);
		m.put(ArmorType.BODY, 6);
		return m;
	}

	private static void tools(String metal, ToolMaterial m, boolean treatable, boolean fireproof) {
		String carbon = "medium";
		for (String kind : TOOL_KINDS) {
			String name = metal + "_" + kind;
			TOOLS.put(name, item(name, p -> {
				p = switch (kind) {
					case "pickaxe" -> p.pickaxe(m, 1.0F, -2.8F);
					case "axe" -> p.axe(m, 6.0F, -3.1F);
					case "shovel" -> p.shovel(m, 1.5F, -3.0F);
					case "hoe" -> p.hoe(m, -2.0F, -1.0F);
					default -> p.sword(m, 3.0F, -2.4F);
				};
				if (fireproof) {
					p = p.fireResistant();
				}
				return treatable ? new HeatTreatableItem(p.component(HEAT, HeatState.forged(carbon))) : new Item(p);
			}));
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, id(path));
	}

	private static Item ingot(String name) {
		return item(name, p -> new AlloyIngotItem("heat_treat.tooltip." + name, p));
	}

	// a fresh Properties per block: Properties is a mutable builder, and registerBlock sets each block's id on it
	private static BlockBehaviour.Properties stoneOre() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.0F, 3.0F);
	}

	private static BlockBehaviour.Properties deepOre() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(4.5F, 3.0F)
				.sound(BlockSoundSets.DEEPSLATE);
	}

	private static BlockBehaviour.Properties metal(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(5.0F, 6.0F).sound(BlockSoundSets.METAL);
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		Block b = registerBlock(name, factory, props);
		// plain games see paper with our block's model, so their game doesn't try to place a block of its own
		item(name, p -> new PolymerBlockItem(b, p.useBlockDescriptionPrefix(), Items.PAPER, true));
		return b;
	}

	/** A plain full block for plain games: a spare vanilla state drawn with our block model. */
	private static void texturedCube(Block block, String model) {
		BlockState client = Models.fullBlock(id("block/" + model));
		PolymerBlock.registerOverlay(block, (PolymerTexturedBlock) (state, context) -> client);
	}

	/** Plain games see a vanilla item that behaves the same way (a pickaxe mines, a helmet goes on the head), with our model. */
	private static Item vanillaLike(String kind) {
		return switch (kind) {
			case "pickaxe" -> Items.IRON_PICKAXE;
			case "axe" -> Items.IRON_AXE;
			case "shovel" -> Items.IRON_SHOVEL;
			case "hoe" -> Items.IRON_HOE;
			default -> Items.IRON_SWORD;
		};
	}

	static void init() {
		PolymerComponent.registerDataComponent(HEAT);
		PolymerBlockUtils.registerBlockEntity(FORGE_BE, CRUCIBLE_BE);
		for (Block b : List.of(TIN_ORE, DEEPSLATE_TIN_ORE, ZINC_ORE, DEEPSLATE_ZINC_ORE, BRONZE_BLOCK, BRASS_BLOCK, CUPRONICKEL_BLOCK, STEEL_BLOCK)) {
			texturedCube(b, BuiltInRegistries.BLOCK.getKey(b).getPath());
		}
		((ForgeBlock) FORGE).requestClientStates();
		for (Item i : List.of(RAW_TIN, RAW_ZINC, TIN_INGOT, ZINC_INGOT, BRONZE_INGOT, BRASS_INGOT, CUPRONICKEL_INGOT, MILD_STEEL_INGOT,
				MEDIUM_CARBON_STEEL_INGOT, HIGH_CARBON_STEEL_INGOT, STAINLESS_STEEL_INGOT, COBALT_CHROME_INGOT, STEEL_SCRAP, QUENCH_OIL)) {
			Poly.item(i);
		}
		TOOLS.forEach((name, item) -> Poly.item(item, vanillaLike(name.substring(name.lastIndexOf('_') + 1))));
		Poly.item(STEEL_HELMET, Items.IRON_HELMET);
		Poly.item(STEEL_CHESTPLATE, Items.IRON_CHESTPLATE);
		Poly.item(STEEL_LEGGINGS, Items.IRON_LEGGINGS);
		Poly.item(STEEL_BOOTS, Items.IRON_BOOTS);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.heat_treat"))
				.icon(() -> TOOLS.get("steel_pickaxe").getDefaultInstance())
				.displayItems((params, output) -> {
					List<Item> all = new ArrayList<>(List.of(TIN_ORE.asItem(), DEEPSLATE_TIN_ORE.asItem(), ZINC_ORE.asItem(), DEEPSLATE_ZINC_ORE.asItem(),
							RAW_TIN, RAW_ZINC, TIN_INGOT, ZINC_INGOT, BRONZE_INGOT, BRASS_INGOT, CUPRONICKEL_INGOT, MILD_STEEL_INGOT,
							MEDIUM_CARBON_STEEL_INGOT, HIGH_CARBON_STEEL_INGOT, STAINLESS_STEEL_INGOT, COBALT_CHROME_INGOT, STEEL_SCRAP, QUENCH_OIL,
							BRONZE_BLOCK.asItem(), BRASS_BLOCK.asItem(), CUPRONICKEL_BLOCK.asItem(), STEEL_BLOCK.asItem(), ALLOY_CRUCIBLE.asItem(),
							FORGE.asItem()));
					all.addAll(TOOLS.values());
					all.addAll(List.of(STEEL_HELMET, STEEL_CHESTPLATE, STEEL_LEGGINGS, STEEL_BOOTS));
					all.forEach(output::accept);
				}).build());
		for (String ore : List.of("ore_tin", "ore_zinc")) {
			BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
					ResourceKey.create(Registries.PLACED_FEATURE, id(ore)));
		}
	}
}
