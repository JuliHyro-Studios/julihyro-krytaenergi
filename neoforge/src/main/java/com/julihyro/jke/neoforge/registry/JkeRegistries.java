package com.julihyro.jke.neoforge.registry;

import com.julihyro.jke.core.cable.CoreCableTier;
import com.julihyro.jke.core.capacitor.CoreCapacitorTier;
import com.julihyro.jke.core.generator.CoreHeatGeneratorTier;
import com.julihyro.jke.core.machine.CoreMachineTier;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.neoforge.JulihyroKrytaEnergiMod;
import com.julihyro.jke.neoforge.block.CapacitorBlock;
import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.block.EnergyCableBlock;
import com.julihyro.jke.neoforge.block.EnergyCableBlockEntity;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlock;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlockEntity;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlock;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
import com.julihyro.jke.neoforge.item.CapacitorBlockItem;
import com.julihyro.jke.neoforge.item.EnergyCableBlockItem;
import com.julihyro.jke.neoforge.item.HeatGeneratorBlockItem;
import com.julihyro.jke.neoforge.item.MachineBlockItem;
import com.julihyro.jke.neoforge.item.JkeWrenchItem;
import com.julihyro.jke.neoforge.item.UpgradeCardItem;
import com.julihyro.jke.neoforge.menu.CapacitorMenu;
import com.julihyro.jke.neoforge.menu.HeatGeneratorMenu;
import com.julihyro.jke.neoforge.menu.MetallurgicInfuserMenu;
import com.julihyro.jke.neoforge.recipe.MetallurgicInfuserRecipe;
import com.julihyro.jke.neoforge.recipe.MetallurgicInfuserRecipeSerializer;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Centralized NeoForge registry for JKE blocks, items, machines, generators, block entities, menus, recipes, and creative tab.
 */
public final class JkeRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, JulihyroKrytaEnergiMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_FLUID_MB =
            DATA_COMPONENTS.registerComponentType("stored_fluid_mb", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STORED_FE =
            DATA_COMPONENTS.registerComponentType("stored_fe", builder -> builder
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<String, Integer>>> STORED_UPGRADES =
            DATA_COMPONENTS.registerComponentType("stored_upgrades", builder -> builder
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
                    .networkSynchronized(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)));
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, JulihyroKrytaEnergiMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, JulihyroKrytaEnergiMod.MOD_ID);

    // Blocks
    public static final DeferredBlock<CapacitorBlock> IRON_CAPACITOR = BLOCKS.register("iron_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.IRON, blockProps()));
    public static final DeferredBlock<CapacitorBlock> GOLD_CAPACITOR = BLOCKS.register("gold_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.GOLD, blockProps()));
    public static final DeferredBlock<CapacitorBlock> DIAMOND_CAPACITOR = BLOCKS.register("diamond_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.DIAMOND, blockProps()));
    public static final DeferredBlock<CapacitorBlock> EMERALD_CAPACITOR = BLOCKS.register("emerald_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.EMERALD, blockProps()));
    public static final DeferredBlock<CapacitorBlock> NETHERITE_CAPACITOR = BLOCKS.register("netherite_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.NETHERITE, blockProps(5.0f, 1200.0f)));
    public static final DeferredBlock<CapacitorBlock> NETHER_STAR_CAPACITOR = BLOCKS.register("nether_star_capacitor",
            () -> new CapacitorBlock(CoreCapacitorTier.NETHER_STAR, blockProps(6.0f, 1200.0f).lightLevel(s -> 10)));
    public static final DeferredBlock<MetallurgicInfuserBlock> METALLURGIC_INFUSER = BLOCKS.register("metallurgic_infuser",
            () -> new MetallurgicInfuserBlock(CoreMachineTier.BASIC, blockProps()));
    public static final DeferredBlock<MetallurgicInfuserBlock> ADVANCED_METALLURGIC_INFUSER = BLOCKS.register("advanced_metallurgic_infuser",
            () -> new MetallurgicInfuserBlock(CoreMachineTier.ADVANCED, blockProps()));
    public static final DeferredBlock<MetallurgicInfuserBlock> ELITE_METALLURGIC_INFUSER = BLOCKS.register("elite_metallurgic_infuser",
            () -> new MetallurgicInfuserBlock(CoreMachineTier.ELITE, blockProps()));
    public static final DeferredBlock<MetallurgicInfuserBlock> ULTIMATE_METALLURGIC_INFUSER = BLOCKS.register("ultimate_metallurgic_infuser",
            () -> new MetallurgicInfuserBlock(CoreMachineTier.ULTIMATE, blockProps(5.0f, 1200.0f)));
    public static final DeferredBlock<HeatGeneratorBlock> HEAT_GENERATOR = BLOCKS.register("heat_generator",
            () -> new HeatGeneratorBlock(CoreHeatGeneratorTier.BASIC, blockProps()));
    public static final DeferredBlock<HeatGeneratorBlock> ADVANCED_HEAT_GENERATOR = BLOCKS.register("advanced_heat_generator",
            () -> new HeatGeneratorBlock(CoreHeatGeneratorTier.ADVANCED, blockProps()));
    public static final DeferredBlock<HeatGeneratorBlock> ELITE_HEAT_GENERATOR = BLOCKS.register("elite_heat_generator",
            () -> new HeatGeneratorBlock(CoreHeatGeneratorTier.ELITE, blockProps()));
    public static final DeferredBlock<HeatGeneratorBlock> ULTIMATE_HEAT_GENERATOR = BLOCKS.register("ultimate_heat_generator",
            () -> new HeatGeneratorBlock(CoreHeatGeneratorTier.ULTIMATE, blockProps(5.0f, 1200.0f)));

    // Energy Cables
    public static final DeferredBlock<EnergyCableBlock> BASIC_ENERGY_CABLE = BLOCKS.register("basic_energy_cable",
            () -> new EnergyCableBlock(CoreCableTier.BASIC, cableProps()));
    public static final DeferredBlock<EnergyCableBlock> ADVANCED_ENERGY_CABLE = BLOCKS.register("advanced_energy_cable",
            () -> new EnergyCableBlock(CoreCableTier.ADVANCED, cableProps()));
    public static final DeferredBlock<EnergyCableBlock> ELITE_ENERGY_CABLE = BLOCKS.register("elite_energy_cable",
            () -> new EnergyCableBlock(CoreCableTier.ELITE, cableProps()));
    public static final DeferredBlock<EnergyCableBlock> ULTIMATE_ENERGY_CABLE = BLOCKS.register("ultimate_energy_cable",
            () -> new EnergyCableBlock(CoreCableTier.ULTIMATE, cableProps()));

    // JKE Copper Blocks
    public static final DeferredBlock<Block> COPPER_ORE = BLOCKS.register("copper_ore",
            () -> new Block(BlockBehaviour.Properties.of().strength(3.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredBlock<Block> DEEPSLATE_COPPER_ORE = BLOCKS.register("deepslate_copper_ore",
            () -> new Block(BlockBehaviour.Properties.of().strength(4.5f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final DeferredBlock<Block> RAW_COPPER_BLOCK = BLOCKS.register("raw_copper_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredBlock<Block> COPPER_BLOCK = BLOCKS.register("copper_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.COPPER)));

    // Block Items
    public static final DeferredItem<CapacitorBlockItem> IRON_CAPACITOR_ITEM = ITEMS.register("iron_capacitor",
            () -> new CapacitorBlockItem(IRON_CAPACITOR.get(), new Item.Properties()));
    public static final DeferredItem<CapacitorBlockItem> GOLD_CAPACITOR_ITEM = ITEMS.register("gold_capacitor",
            () -> new CapacitorBlockItem(GOLD_CAPACITOR.get(), new Item.Properties()));
    public static final DeferredItem<CapacitorBlockItem> DIAMOND_CAPACITOR_ITEM = ITEMS.register("diamond_capacitor",
            () -> new CapacitorBlockItem(DIAMOND_CAPACITOR.get(), new Item.Properties()));
    public static final DeferredItem<CapacitorBlockItem> EMERALD_CAPACITOR_ITEM = ITEMS.register("emerald_capacitor",
            () -> new CapacitorBlockItem(EMERALD_CAPACITOR.get(), new Item.Properties()));
    public static final DeferredItem<CapacitorBlockItem> NETHERITE_CAPACITOR_ITEM = ITEMS.register("netherite_capacitor",
            () -> new CapacitorBlockItem(NETHERITE_CAPACITOR.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<CapacitorBlockItem> NETHER_STAR_CAPACITOR_ITEM = ITEMS.register("nether_star_capacitor",
            () -> new CapacitorBlockItem(NETHER_STAR_CAPACITOR.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<MachineBlockItem> METALLURGIC_INFUSER_ITEM = ITEMS.register("metallurgic_infuser",
            () -> new MachineBlockItem(METALLURGIC_INFUSER.get(), new Item.Properties()));
    public static final DeferredItem<MachineBlockItem> ADVANCED_METALLURGIC_INFUSER_ITEM = ITEMS.register("advanced_metallurgic_infuser",
            () -> new MachineBlockItem(ADVANCED_METALLURGIC_INFUSER.get(), new Item.Properties()));
    public static final DeferredItem<MachineBlockItem> ELITE_METALLURGIC_INFUSER_ITEM = ITEMS.register("elite_metallurgic_infuser",
            () -> new MachineBlockItem(ELITE_METALLURGIC_INFUSER.get(), new Item.Properties()));
    public static final DeferredItem<MachineBlockItem> ULTIMATE_METALLURGIC_INFUSER_ITEM = ITEMS.register("ultimate_metallurgic_infuser",
            () -> new MachineBlockItem(ULTIMATE_METALLURGIC_INFUSER.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<HeatGeneratorBlockItem> HEAT_GENERATOR_ITEM = ITEMS.register("heat_generator",
            () -> new HeatGeneratorBlockItem(HEAT_GENERATOR.get(), new Item.Properties()));
    public static final DeferredItem<HeatGeneratorBlockItem> ADVANCED_HEAT_GENERATOR_ITEM = ITEMS.register("advanced_heat_generator",
            () -> new HeatGeneratorBlockItem(ADVANCED_HEAT_GENERATOR.get(), new Item.Properties()));
    public static final DeferredItem<HeatGeneratorBlockItem> ELITE_HEAT_GENERATOR_ITEM = ITEMS.register("elite_heat_generator",
            () -> new HeatGeneratorBlockItem(ELITE_HEAT_GENERATOR.get(), new Item.Properties()));
    public static final DeferredItem<HeatGeneratorBlockItem> ULTIMATE_HEAT_GENERATOR_ITEM = ITEMS.register("ultimate_heat_generator",
            () -> new HeatGeneratorBlockItem(ULTIMATE_HEAT_GENERATOR.get(), new Item.Properties().fireResistant()));

    public static final DeferredItem<EnergyCableBlockItem> BASIC_ENERGY_CABLE_ITEM = ITEMS.register("basic_energy_cable",
            () -> new EnergyCableBlockItem(BASIC_ENERGY_CABLE.get(), new Item.Properties()));
    public static final DeferredItem<EnergyCableBlockItem> ADVANCED_ENERGY_CABLE_ITEM = ITEMS.register("advanced_energy_cable",
            () -> new EnergyCableBlockItem(ADVANCED_ENERGY_CABLE.get(), new Item.Properties()));
    public static final DeferredItem<EnergyCableBlockItem> ELITE_ENERGY_CABLE_ITEM = ITEMS.register("elite_energy_cable",
            () -> new EnergyCableBlockItem(ELITE_ENERGY_CABLE.get(), new Item.Properties()));
    public static final DeferredItem<EnergyCableBlockItem> ULTIMATE_ENERGY_CABLE_ITEM = ITEMS.register("ultimate_energy_cable",
            () -> new EnergyCableBlockItem(ULTIMATE_ENERGY_CABLE.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<BlockItem> COPPER_ORE_ITEM = ITEMS.register("copper_ore",
            () -> new BlockItem(COPPER_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> DEEPSLATE_COPPER_ORE_ITEM = ITEMS.register("deepslate_copper_ore",
            () -> new BlockItem(DEEPSLATE_COPPER_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RAW_COPPER_BLOCK_ITEM = ITEMS.register("raw_copper_block",
            () -> new BlockItem(RAW_COPPER_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> COPPER_BLOCK_ITEM = ITEMS.register("copper_block",
            () -> new BlockItem(COPPER_BLOCK.get(), new Item.Properties()));

    // Tools & Materials
    public static final DeferredItem<JkeWrenchItem> WRENCH = ITEMS.register("jke_wrench",
            () -> new JkeWrenchItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> FUSE = ITEMS.register("fuse",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> SILICON = ITEMS.register("silicon",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> BASIC_MACHINE_CHIP = ITEMS.register("basic_machine_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ADVANCED_MACHINE_CHIP = ITEMS.register("advanced_machine_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ELITE_MACHINE_CHIP = ITEMS.register("elite_machine_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ULTIMATE_MACHINE_CHIP = ITEMS.register("ultimate_machine_chip",
            () -> new Item(new Item.Properties().stacksTo(64).fireResistant()));
    public static final DeferredItem<Item> IRON_CHIP = ITEMS.register("iron_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> GOLD_CHIP = ITEMS.register("gold_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> DIAMOND_CHIP = ITEMS.register("diamond_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> EMERALD_CHIP = ITEMS.register("emerald_chip",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> NETHERITE_CHIP = ITEMS.register("netherite_chip",
            () -> new Item(new Item.Properties().stacksTo(64).fireResistant()));
    public static final DeferredItem<Item> NETHER_STAR_CHIP = ITEMS.register("nether_star_chip",
            () -> new Item(new Item.Properties().stacksTo(64).fireResistant()));

    public static final DeferredItem<Item> RAW_COPPER = ITEMS.register("raw_copper",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> COPPER_INGOT = ITEMS.register("copper_ingot",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> COPPER_NUGGET = ITEMS.register("copper_nugget",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ALLOY = ITEMS.register("alloy",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> BASIC_ALLOY = ITEMS.register("basic_alloy",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ADVANCED_ALLOY = ITEMS.register("advanced_alloy",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ELITE_ALLOY = ITEMS.register("elite_alloy",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> ULTIMATE_ALLOY = ITEMS.register("ultimate_alloy",
            () -> new Item(new Item.Properties().stacksTo(64).fireResistant()));

    // Capacitor Upgrade Cards
    public static final DeferredItem<UpgradeCardItem> CAPACITY_UPGRADE_CARD = ITEMS.register("capacity_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.CAPACITY_ID, new Item.Properties().stacksTo(64)));
    public static final DeferredItem<UpgradeCardItem> IO_UPGRADE_CARD = ITEMS.register("io_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.IO_ID, new Item.Properties().stacksTo(64)));

    // Machine & Generator Upgrade Cards
    public static final DeferredItem<UpgradeCardItem> ENERGY_UPGRADE_CARD = ITEMS.register("energy_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.ENERGY_ID, new Item.Properties().stacksTo(64)));
    public static final DeferredItem<UpgradeCardItem> SPEED_UPGRADE_CARD = ITEMS.register("speed_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.SPEED_ID, new Item.Properties().stacksTo(64)));
    public static final DeferredItem<UpgradeCardItem> EFFICIENCY_UPGRADE_CARD = ITEMS.register("efficiency_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.EFFICIENCY_ID, new Item.Properties().stacksTo(64)));
    public static final DeferredItem<UpgradeCardItem> AUTO_EJECT_UPGRADE_CARD = ITEMS.register("auto_eject_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.AUTO_EJECT_ID, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<UpgradeCardItem> BONUS_OUTPUT_UPGRADE_CARD = ITEMS.register("bonus_output_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.BONUS_OUTPUT_ID, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<UpgradeCardItem> TANK_UPGRADE_CARD = ITEMS.register("tank_upgrade",
            () -> new UpgradeCardItem(CoreUpgradeCards.TANK_ID, new Item.Properties().stacksTo(64)));

    // Block Entities
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CapacitorBlockEntity>> CAPACITOR_BE =
            BLOCK_ENTITIES.register("capacitor", () -> BlockEntityType.Builder.of(
                    CapacitorBlockEntity::new,
                    IRON_CAPACITOR.get(),
                    GOLD_CAPACITOR.get(),
                    DIAMOND_CAPACITOR.get(),
                    EMERALD_CAPACITOR.get(),
                    NETHERITE_CAPACITOR.get(),
                    NETHER_STAR_CAPACITOR.get()
            ).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MetallurgicInfuserBlockEntity>> METALLURGIC_INFUSER_BE =
            BLOCK_ENTITIES.register("metallurgic_infuser", () -> BlockEntityType.Builder.of(
                    MetallurgicInfuserBlockEntity::new,
                    METALLURGIC_INFUSER.get(),
                    ADVANCED_METALLURGIC_INFUSER.get(),
                    ELITE_METALLURGIC_INFUSER.get(),
                    ULTIMATE_METALLURGIC_INFUSER.get()
            ).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeatGeneratorBlockEntity>> HEAT_GENERATOR_BE =
            BLOCK_ENTITIES.register("heat_generator", () -> BlockEntityType.Builder.of(
                    HeatGeneratorBlockEntity::new,
                    HEAT_GENERATOR.get(),
                    ADVANCED_HEAT_GENERATOR.get(),
                    ELITE_HEAT_GENERATOR.get(),
                    ULTIMATE_HEAT_GENERATOR.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyCableBlockEntity>> ENERGY_CABLE_BE =
            BLOCK_ENTITIES.register("energy_cable", () -> BlockEntityType.Builder.of(
                    EnergyCableBlockEntity::new,
                    BASIC_ENERGY_CABLE.get(),
                    ADVANCED_ENERGY_CABLE.get(),
                    ELITE_ENERGY_CABLE.get(),
                    ULTIMATE_ENERGY_CABLE.get()
            ).build(null));

    // Menus
    public static final DeferredHolder<MenuType<?>, MenuType<CapacitorMenu>> CAPACITOR_MENU =
            MENUS.register("capacitor_menu", () -> IMenuTypeExtension.create(CapacitorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<MetallurgicInfuserMenu>> METALLURGIC_INFUSER_MENU =
            MENUS.register("metallurgic_infuser_menu", () -> IMenuTypeExtension.create(MetallurgicInfuserMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<HeatGeneratorMenu>> HEAT_GENERATOR_MENU =
            MENUS.register("heat_generator_menu", () -> IMenuTypeExtension.create(HeatGeneratorMenu::new));

    // Recipes
    public static final DeferredHolder<RecipeType<?>, RecipeType<MetallurgicInfuserRecipe>> METALLURGIC_INFUSER_RECIPE_TYPE =
            RECIPE_TYPES.register("metallurgic_infuser", () -> RecipeType.simple(
                    ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "metallurgic_infuser")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MetallurgicInfuserRecipe>> METALLURGIC_INFUSER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("metallurgic_infuser", MetallurgicInfuserRecipeSerializer::new);

    // Creative Tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> JKE_TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.jke"))
                    .icon(() -> new ItemStack(GOLD_CAPACITOR_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(WRENCH.get());
                        output.accept(IRON_CAPACITOR_ITEM.get());
                        output.accept(GOLD_CAPACITOR_ITEM.get());
                        output.accept(DIAMOND_CAPACITOR_ITEM.get());
                        output.accept(EMERALD_CAPACITOR_ITEM.get());
                        output.accept(NETHERITE_CAPACITOR_ITEM.get());
                        output.accept(NETHER_STAR_CAPACITOR_ITEM.get());
                        output.accept(METALLURGIC_INFUSER_ITEM.get());
                        output.accept(ADVANCED_METALLURGIC_INFUSER_ITEM.get());
                        output.accept(ELITE_METALLURGIC_INFUSER_ITEM.get());
                        output.accept(ULTIMATE_METALLURGIC_INFUSER_ITEM.get());
                        output.accept(HEAT_GENERATOR_ITEM.get());
                        output.accept(ADVANCED_HEAT_GENERATOR_ITEM.get());
                        output.accept(ELITE_HEAT_GENERATOR_ITEM.get());
                        output.accept(ULTIMATE_HEAT_GENERATOR_ITEM.get());
                        output.accept(SILICON.get());
                        output.accept(BASIC_MACHINE_CHIP.get());
                        output.accept(ADVANCED_MACHINE_CHIP.get());
                        output.accept(ELITE_MACHINE_CHIP.get());
                        output.accept(ULTIMATE_MACHINE_CHIP.get());
                        output.accept(FUSE.get());
                        output.accept(IRON_CHIP.get());
                        output.accept(GOLD_CHIP.get());
                        output.accept(DIAMOND_CHIP.get());
                        output.accept(EMERALD_CHIP.get());
                        output.accept(NETHERITE_CHIP.get());
                        output.accept(NETHER_STAR_CHIP.get());
                        output.accept(CAPACITY_UPGRADE_CARD.get());
                        output.accept(IO_UPGRADE_CARD.get());
                        output.accept(ENERGY_UPGRADE_CARD.get());
                        output.accept(SPEED_UPGRADE_CARD.get());
                        output.accept(EFFICIENCY_UPGRADE_CARD.get());
                        output.accept(AUTO_EJECT_UPGRADE_CARD.get());
                        output.accept(BONUS_OUTPUT_UPGRADE_CARD.get());
                        output.accept(TANK_UPGRADE_CARD.get());
                        output.accept(BASIC_ENERGY_CABLE_ITEM.get());
                        output.accept(ADVANCED_ENERGY_CABLE_ITEM.get());
                        output.accept(ELITE_ENERGY_CABLE_ITEM.get());
                        output.accept(ULTIMATE_ENERGY_CABLE_ITEM.get());
                        output.accept(COPPER_ORE_ITEM.get());
                        output.accept(DEEPSLATE_COPPER_ORE_ITEM.get());
                        output.accept(RAW_COPPER_BLOCK_ITEM.get());
                        output.accept(COPPER_BLOCK_ITEM.get());
                        output.accept(RAW_COPPER.get());
                        output.accept(COPPER_INGOT.get());
                        output.accept(COPPER_NUGGET.get());
                        output.accept(ALLOY.get());
                        output.accept(BASIC_ALLOY.get());
                        output.accept(ADVANCED_ALLOY.get());
                        output.accept(ELITE_ALLOY.get());
                        output.accept(ULTIMATE_ALLOY.get());
                    })
                    .build());

    private JkeRegistries() {}

    private static BlockBehaviour.Properties blockProps() {
        return blockProps(3.5f, 6.0f);
    }

    private static BlockBehaviour.Properties blockProps(float destroyTime, float explosionResistance) {
        return BlockBehaviour.Properties.of()
                .strength(destroyTime, explosionResistance)
                .requiresCorrectToolForDrops();
    }


    private static BlockBehaviour.Properties cableProps() {
        return BlockBehaviour.Properties.of()
                .strength(1.5f, 3.0f)
                .noOcclusion()
                .requiresCorrectToolForDrops()
                .isSuffocating((s, l, p) -> false)
                .isViewBlocking((s, l, p) -> false)
                .isRedstoneConductor((s, l, p) -> false);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        DATA_COMPONENTS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        TABS.register(modBus);
    }
}
