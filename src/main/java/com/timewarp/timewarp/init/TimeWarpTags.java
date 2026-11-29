package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class TimeWarpTags {
    /**
     * The four Rune Core items go here once they exist (next phase). Empty for now —
     * see the note in TemporalForgeBlockEntity about the Rune slot's temporary validation.
     */
    public static final TagKey<Item> RUNE_CORES =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "rune_cores"));
}
