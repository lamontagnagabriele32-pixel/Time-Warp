package com.timewarp.timewarp;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FuelControlEvents {

    /**
     * Legacy attempt: try to block fuel based on tile entity when the furnace requests burn time.
     * Keep it as a best-effort fallback, but it may not always expose the tile depending on Forge version.
     */
    @SubscribeEvent
    public static void onFurnaceFuelCheck(FurnaceFuelBurnTimeEvent event) {
        try {
            ItemStack fuel = event.getItemStack();
            if (fuel == null || fuel.isEmpty()) return;

            // Best-effort: try to discover the tile/container from the event (some Forge versions provide it)
            Object tile = null;
            try {
                try {
                    java.lang.reflect.Method m = event.getClass().getMethod("getTile");
                    tile = m.invoke(event);
                } catch (NoSuchMethodException e) {
                    try {
                        java.lang.reflect.Method m2 = event.getClass().getMethod("getContainer");
                        tile = m2.invoke(event);
                    } catch (NoSuchMethodException e2) {
                        // no tile available - cannot enforce here
                        return;
                    }
                }
            } catch (Exception e) {
                return; // cannot inspect tile, do nothing
            }

            if (tile instanceof AbstractFurnaceBlockEntity furnace) {
                ItemStack input = furnace.getItem(0);
                if (input != null && !input.isEmpty() && input.getItem() == Items.NETHERITE_INGOT) {
                    // Only allow blaze rod as fuel for this input
                    if (fuel.getItem() != Items.BLAZE_ROD) {
                        event.setBurnTime(0);
                    }
                }
            }

        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("FuelControlEvents.onFurnaceFuelCheck: failed to inspect furnace fuel: {}", t.toString());
        }
    }

    /**
     * For interactive furnaces (player GUI), attach a container listener to validate fuel/ingredient changes
     * and prevent non-Blaze Rod fuels when the ingredient is Netherite Ingot.
     */
    @SubscribeEvent
    public static void onContainerOpen(net.minecraftforge.event.entity.player.PlayerContainerEvent.Open event) {
        if (!(event.getContainer() instanceof net.minecraft.world.inventory.AbstractFurnaceMenu menu)) return;

        // Try to get the ServerPlayer that opened the container via reflection (the event class exposes it as a public field on most Forge versions)
        final net.minecraft.server.level.ServerPlayer player;
        net.minecraft.server.level.ServerPlayer _tmpPlayer = null;
        try {
            try {
                java.lang.reflect.Field pf = event.getClass().getField("player");
                Object p = pf.get(event);
                if (p instanceof net.minecraft.server.level.ServerPlayer sp) _tmpPlayer = sp;
            } catch (NoSuchFieldException | IllegalAccessException ignored) {
                try {
                    java.lang.reflect.Method gm = event.getClass().getMethod("getPlayer");
                    Object p = gm.invoke(event);
                    if (p instanceof net.minecraft.server.level.ServerPlayer sp) _tmpPlayer = sp;
                } catch (NoSuchMethodException | IllegalAccessException | java.lang.reflect.InvocationTargetException ignored2) {
                }
            }
        } catch (Throwable t) {
            TimeWarp.LOGGER.debug("FuelControlEvents.onContainerOpen: could not determine player: {}", t.toString());
        }
        if (_tmpPlayer == null) return;
        player = _tmpPlayer;

        menu.addSlotListener(new net.minecraft.world.inventory.ContainerListener() {
            @Override
            public void slotChanged(net.minecraft.world.inventory.AbstractContainerMenu container, int slotId, net.minecraft.world.item.ItemStack stack) {
                try {
                    int INGREDIENT_SLOT = net.minecraft.world.inventory.AbstractFurnaceMenu.INGREDIENT_SLOT;
                    int FUEL_SLOT = net.minecraft.world.inventory.AbstractFurnaceMenu.FUEL_SLOT;

                    net.minecraft.world.item.ItemStack ingredient = menu.getSlot(INGREDIENT_SLOT).getItem();
                    net.minecraft.world.item.ItemStack fuel = menu.getSlot(FUEL_SLOT).getItem();

                    if (!ingredient.isEmpty() && ingredient.getItem() == net.minecraft.world.item.Items.NETHERITE_INGOT) {
                        if (!fuel.isEmpty() && fuel.getItem() != net.minecraft.world.item.Items.BLAZE_ROD) {
                            // remove invalid fuel
                            menu.getSlot(FUEL_SLOT).set(net.minecraft.world.item.ItemStack.EMPTY);
                            TimeWarp.LOGGER.info("FuelControlEvents: removed invalid fuel from furnace opened by {}", player.getName().getString());
                            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("timewarp.message.invalid_fuel").withStyle(net.minecraft.ChatFormatting.RED), true);
                            player.containerMenu.broadcastChanges();
                        }
                    }
                } catch (Throwable t) {
                    TimeWarp.LOGGER.debug("FuelControlEvents.containerListener: error checking furnace slots: {}", t.toString());
                }
            }

            @Override
            public void dataChanged(net.minecraft.world.inventory.AbstractContainerMenu container, int index, int value) {
                // not needed for our purposes
            }
        });
    }
}
