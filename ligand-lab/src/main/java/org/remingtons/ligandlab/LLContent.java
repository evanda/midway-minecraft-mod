package org.remingtons.ligandlab;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import org.remingtons.ligandlab.block.CrystalBlock;
import org.remingtons.ligandlab.block.CrystalBlockEntity;
import org.remingtons.ligandlab.block.CrystallizerBlock;
import org.remingtons.ligandlab.block.CrystallizerBlockEntity;
import org.remingtons.ligandlab.block.LabBenchBlock;
import org.remingtons.ligandlab.item.CharmItem;
import org.remingtons.ligandlab.item.CrystalClusterItem;
import org.remingtons.ligandlab.item.CrystalItems;
import org.remingtons.ligandlab.item.LigandItem;
import org.remingtons.ligandlab.item.SaltItem;

/** Everything Ligand Lab adds. */
public final class LLContent {
	public static final String MOD_ID = "ligand_lab";

	private static final BlockBehaviour.Properties ORE = BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE)
			.requiresCorrectToolForDrops().strength(4.5F, 3.0F).sound(BlockSoundSets.DEEPSLATE);
	public static final Block DEEPSLATE_NICKEL_ORE = block("deepslate_nickel_ore", Block::new, ORE);
	public static final Block DEEPSLATE_COBALT_ORE = block("deepslate_cobalt_ore", Block::new, ORE);
	public static final Block DEEPSLATE_CHROMIUM_ORE = block("deepslate_chromium_ore", Block::new, ORE);

	public static final Item RAW_NICKEL = item("raw_nickel", Item::new);
	public static final Item RAW_COBALT = item("raw_cobalt", Item::new);
	public static final Item RAW_CHROMIUM = item("raw_chromium", Item::new);
	public static final Item NICKEL_INGOT = item("nickel_ingot", Item::new);
	public static final Item COBALT_INGOT = item("cobalt_ingot", Item::new);
	public static final Item CHROMIUM_INGOT = item("chromium_ingot", Item::new);

	/** metal key (cu_ii, co_iii, ...) to its salt item */
	public static final Map<String, Item> SALTS = new LinkedHashMap<>();
	/** ligand key (chloride, en, ...) to its item; water comes from a bucket or water bottle */
	public static final Map<String, Item> LIGANDS = new LinkedHashMap<>();

	static {
		for (String m : List.of("cu_ii", "ni_ii", "co_ii", "co_iii", "fe_ii", "fe_iii", "cr_iii")) {
			SALTS.put(m, item(saltName(m), p -> new SaltItem(m, p)));
		}
		Map<String, String> ligandItems = Map.of("chloride", "sea_salt", "oxalate", "oxalic_acid", "ammonia", "ammonia_flask",
				"en", "ethylenediamine", "phen", "phenanthroline");
		for (String l : List.of("chloride", "oxalate", "ammonia", "en", "phen")) {
			LIGANDS.put(l, item(ligandItems.get(l), p -> new LigandItem(l, p)));
		}
	}

	public static final Block LAB_BENCH = block("lab_bench", LabBenchBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(BlockSoundSets.WOOD));
	public static final Block CRYSTALLIZER = block("crystallizer", CrystallizerBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.GLASS).noOcclusion());
	public static final Block CRYSTAL_CLUSTER = registerBlock("crystal_cluster", CrystalBlock::new,
			BlockBehaviour.Properties.of().strength(1.5F).sound(BlockSoundSets.AMETHYST_CLUSTER).noOcclusion()
					.lightLevel(CrystalBlock::light).requiresCorrectToolForDrops());
	public static final Item CRYSTAL_ITEM = registerItem("crystal_cluster",
			p -> new CrystalClusterItem(CRYSTAL_CLUSTER, p.useBlockDescriptionPrefix()));
	public static final Item CHARM = item("paramagnetic_charm", p -> new CharmItem(p.stacksTo(1)));

	public static final BlockEntityType<CrystallizerBlockEntity> CRYSTALLIZER_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			id("crystallizer"), new BlockEntityType<>(CrystallizerBlockEntity::new, Set.of(CRYSTALLIZER)));
	public static final BlockEntityType<CrystalBlockEntity> CRYSTAL_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			id("crystal_cluster"), new BlockEntityType<>(CrystalBlockEntity::new, Set.of(CRYSTAL_CLUSTER)));

	public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("ligand_lab"));

	private LLContent() {
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	static String saltName(String metal) {
		return switch (metal) {
			case "cu_ii" -> "copper_ii_salt";
			case "ni_ii" -> "nickel_ii_salt";
			case "co_ii" -> "cobalt_ii_salt";
			case "co_iii" -> "cobalt_iii_salt";
			case "fe_ii" -> "iron_ii_salt";
			case "fe_iii" -> "iron_iii_salt";
			default -> "chromium_iii_salt";
		};
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		return registerItem(name, factory);
	}

	private static Item registerItem(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		Block b = registerBlock(name, factory, props);
		registerItem(name, p -> new BlockItem(b, p.useBlockDescriptionPrefix()));
		return b;
	}

	static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.ligand_lab"))
				.icon(() -> CrystalItems.crystal("co_ii", "chloride", 3, 1))
				.displayItems((params, output) -> {
					for (Block b : List.of(DEEPSLATE_NICKEL_ORE, DEEPSLATE_COBALT_ORE, DEEPSLATE_CHROMIUM_ORE, LAB_BENCH, CRYSTALLIZER)) {
						output.accept(b);
					}
					for (Item i : List.of(RAW_NICKEL, RAW_COBALT, RAW_CHROMIUM, NICKEL_INGOT, COBALT_INGOT, CHROMIUM_INGOT)) {
						output.accept(i);
					}
					SALTS.values().forEach(output::accept);
					LIGANDS.values().forEach(output::accept);
					// a sample crystal of every listed complex
					for (String pair : org.remingtons.ligandlab.chem.Chemistry.get().colors.keySet()) {
						String[] mp = pair.split("\\+");
						output.accept(CrystalItems.crystal(mp[0], mp[1], 3, 1));
					}
					output.accept(CHARM);
				})
				.build());
		for (String ore : List.of("ore_nickel", "ore_cobalt", "ore_chromium")) {
			BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
					ResourceKey.create(Registries.PLACED_FEATURE, id(ore)));
		}
	}
}
