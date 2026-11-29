package com.timewarp.timewarp.init;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

/** Natural materials found in the Void biomes. */
public final class VoidTerrainBlocks {
    public static final RegistryObject<Block> ASH = block("void_ash", () ->
            new Block(BlockBehaviour.Properties.copy(Blocks.COARSE_DIRT).mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> SEDIMENT = block("void_sediment", () ->
            new Block(BlockBehaviour.Properties.copy(Blocks.GRAVEL).mapColor(MapColor.COLOR_GRAY)));
    public static final RegistryObject<Block> SHALE = block("void_shale", () ->
            new Block(BlockBehaviour.Properties.copy(Blocks.TUFF).mapColor(MapColor.DEEPSLATE)
                    .sound(SoundType.TUFF)));

    private static final EnumMap<Mineral, RegistryObject<Block>> ORES = new EnumMap<>(Mineral.class);
    private static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    private VoidTerrainBlocks() {}

    public static void register() {
        registerItem(ASH);
        registerItem(SEDIMENT);
        registerItem(SHALE);
        for (Mineral mineral : Mineral.values()) {
            var ore = block(mineral.id, mineral::create);
            ORES.put(mineral, ore);
            registerItem(ore);
        }
    }

    public static void addToTab(CreativeModeTab.Output output) {
        for (var item : ITEMS) output.accept(item.get());
    }

    public static Block ore(Mineral mineral) {
        return ORES.get(mineral).get();
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        return TimeWarpBlocks.BLOCKS.register(name, factory);
    }

    private static void registerItem(RegistryObject<Block> block) {
        ITEMS.add(TimeWarpItems.ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties())));
    }

    public enum Mineral {
        COAL("coal", Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, 0, 2),
        IRON("iron", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 0, 0),
        COPPER("copper", Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, 0, 0),
        GOLD("gold", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 0, 0),
        REDSTONE("redstone", Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, 1, 5),
        LAPIS("lapis", Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, 2, 5),
        DIAMOND("diamond", Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 3, 7),
        EMERALD("emerald", Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, 3, 7);

        public final Block stone;
        public final Block deepslate;
        private final String id;
        private final int minXp;
        private final int maxXp;

        Mineral(String name, Block stone, Block deepslate, int minXp, int maxXp) {
            this.id = "void_" + name + "_ore";
            this.stone = stone;
            this.deepslate = deepslate;
            this.minXp = minXp;
            this.maxXp = maxXp;
        }

        private Block create() {
            var properties = BlockBehaviour.Properties.copy(deepslate);
            return this == REDSTONE ? new RedStoneOreBlock(properties)
                    : new DropExperienceBlock(properties, UniformInt.of(minXp, maxXp));
        }
    }
}
