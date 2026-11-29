package com.timewarp.timewarp.client;

import com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents;
import com.timewarp.timewarp.enchantment.TimeWarpEnchantment;
import com.timewarp.timewarp.init.TimeWarpItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws two small status icons to the right of the hotbar: one for the TimeWarp enchantment, one
 * for the Space (Recall) enchantment. Each is only shown while the player is actually wearing the
 * relevant enchant, and uses the vanilla item-cooldown system (the same one that puts a dark sweep
 * over a cooling-down item in the hotbar) for its cooldown overlay, so the sweep always matches the
 * real cooldown - there's no separate timer to keep in sync.
 *
 * Uses the existing timewarp_icon.png texture (TimeWarp) and a hue-shifted companion generated
 * from it (recall_icon.png, purple/magenta - matches the void_shard palette) rather than hand-drawn
 * shapes, so both icons share the same painted-gradient look instead of looking like a placeholder.
 * Both textures are also the real item icon for a small dedicated item each (TIMEWARP_CORE,
 * RECALL_CORE - see TimeWarpItems) which exist purely to give the cooldown system something to
 * key against, instead of piggy-backing on unrelated existing items.
 */
public final class TimeWarpStatusIcons {

    private static final ResourceLocation TIMEWARP_ICON = ResourceLocation.fromNamespaceAndPath("timewarp", "textures/gui/timewarp_icon.png");
    private static final ResourceLocation RECALL_ICON = ResourceLocation.fromNamespaceAndPath("timewarp", "textures/gui/recall_icon.png");
    private static final int ICON_TEXTURE_SIZE = 16;

    private static final int SIZE = 20;
    private static final int GAP = 6;

    private static int animTick = 0;

    private TimeWarpStatusIcons() {
    }

    public static void render(GuiGraphics gg, int screenWidth, int screenHeight, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        animTick++;

        boolean showTimeWarp = TimeWarpEnchantment.hasFullArmorSet(player) && TimeWarpEnchantment.hasAnyEnchant(player);
        boolean showRecall = SpaceEnchantmentEvents.hasAnyRecallEnchantment(player);
        if (!showTimeWarp && !showRecall) {
            return;
        }

        int hotbarHalfWidth = 91;
        int hotbarHeight = 22;
        int x = screenWidth / 2 + hotbarHalfWidth + 8; // just to the right of the hotbar
        int y = screenHeight - hotbarHeight + (hotbarHeight - SIZE) / 2;

        if (showTimeWarp) {
            float cooldown = player.getCooldowns().getCooldownPercent(TimeWarpItems.TIMEWARP_CORE.get(), partialTick);
            drawStatusIcon(gg, x, y, TIMEWARP_ICON, cooldown, animTick);
            x += SIZE + GAP;
        }
        if (showRecall) {
            float cooldown = player.getCooldowns().getCooldownPercent(TimeWarpItems.RECALL_CORE.get(), partialTick);
            drawStatusIcon(gg, x, y, RECALL_ICON, cooldown, animTick);
        }
    }

    private static void drawStatusIcon(GuiGraphics gg, int x, int y, ResourceLocation texture, float cooldownPercent, int tick) {
        // Faint frame, matching the Timeline GUI's own panel/slot styling.
        gg.fill(x - 1, y - 1, x + SIZE + 1, y + SIZE + 1, 0x80000000);

        boolean ready = cooldownPercent <= 0f;
        float pulse = ready ? (0.85f + 0.15f * (float) Math.sin(tick * 0.3)) : 1f;
        gg.setColor(pulse, pulse, pulse, 1f);
        gg.blit(texture, x, y, SIZE, SIZE, 0, 0, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        gg.setColor(1f, 1f, 1f, 1f);

        if (cooldownPercent > 0f) {
            int height = Math.round(SIZE * cooldownPercent);
            gg.fill(x, y + (SIZE - height), x + SIZE, y + SIZE, 0xB0000000);
        }
    }
}

