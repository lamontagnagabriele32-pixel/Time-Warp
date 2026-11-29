package com.timewarp.timewarp.init;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.menu.AncientCacheMenu;
import com.timewarp.timewarp.menu.TemporalForgeMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TimeWarpMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, TimeWarp.MODID);

    public static final RegistryObject<MenuType<AncientCacheMenu>> ANCIENT_CACHE =
            MENUS.register("ancient_cache", () -> IForgeMenuType.create((id, inventory, data) ->
                    new AncientCacheMenu(id, inventory)));

    public static final RegistryObject<MenuType<TemporalForgeMenu>> TEMPORAL_FORGE =
            MENUS.register("temporal_forge", () -> IForgeMenuType.create(TemporalForgeMenu::fromNetwork));

    public static final RegistryObject<MenuType<com.timewarp.timewarp.menu.SimpleMachineMenu>> RUNE_RESEARCH_TABLE =
            MENUS.register("rune_research_table", () -> IForgeMenuType.create((windowId, inv, buf) ->
                    fromNetworkSimple(TimeWarpMenus.RUNE_RESEARCH_TABLE.get(), windowId, inv, buf)));

    public static final RegistryObject<MenuType<com.timewarp.timewarp.menu.SimpleMachineMenu>> CRYSTAL_RESONATOR =
            MENUS.register("crystal_resonator", () -> IForgeMenuType.create((windowId, inv, buf) ->
                    fromNetworkSimple(TimeWarpMenus.CRYSTAL_RESONATOR.get(), windowId, inv, buf)));

    public static final RegistryObject<MenuType<com.timewarp.timewarp.menu.SimpleMachineMenu>> ANCIENT_RESEARCH_DEVICE =
            MENUS.register("ancient_research_device", () -> IForgeMenuType.create((windowId, inv, buf) ->
                    fromNetworkSimple(TimeWarpMenus.ANCIENT_RESEARCH_DEVICE.get(), windowId, inv, buf)));

    private static com.timewarp.timewarp.menu.SimpleMachineMenu fromNetworkSimple(
            net.minecraft.world.inventory.MenuType<com.timewarp.timewarp.menu.SimpleMachineMenu> type,
            int windowId, net.minecraft.world.entity.player.Inventory inv, net.minecraft.network.FriendlyByteBuf buf) {
        net.minecraft.core.BlockPos pos = buf.readBlockPos();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.world.level.block.entity.BlockEntity be = mc.level != null ? mc.level.getBlockEntity(pos) : null;
        if (be instanceof com.timewarp.timewarp.blockentity.AbstractSimpleMachineBlockEntity machine) {
            return new com.timewarp.timewarp.menu.SimpleMachineMenu(type, windowId, inv, machine);
        }
        throw new IllegalStateException("Simple machine BlockEntity not found on client at " + pos);
    }

    public static final RegistryObject<MenuType<com.timewarp.timewarp.menu.SimpleMachineMenu>> RUNE_ALTAR =
            MENUS.register("rune_altar", () -> IForgeMenuType.create((windowId, inv, buf) ->
                    fromNetworkSimple(TimeWarpMenus.RUNE_ALTAR.get(), windowId, inv, buf)));
}
