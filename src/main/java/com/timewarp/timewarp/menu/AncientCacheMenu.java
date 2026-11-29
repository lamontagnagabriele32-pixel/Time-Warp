package com.timewarp.timewarp.menu;

import com.timewarp.timewarp.init.TimeWarpMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

/** Uses the vanilla chest slot and transfer rules with a dedicated screen. */
public final class AncientCacheMenu extends ChestMenu {
    public static final int ROWS = 3;

    public AncientCacheMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(9 * ROWS));
    }

    public AncientCacheMenu(int id, Inventory inventory, Container container) {
        super(TimeWarpMenus.ANCIENT_CACHE.get(), id, inventory, container, ROWS);
    }
}
