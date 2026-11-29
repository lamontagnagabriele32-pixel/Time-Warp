package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-only playback screen for a Memory Crystal. Background is the real GUI
 * texture provided for this update (textures/gui/memory_crystal.png); the crystal
 * itself is rendered live as an item icon inside the portrait box on the left,
 * exactly as requested, rather than being baked into the panel art. Plays the
 * crystal's real recorded audio and shows its real transcript (both provided by
 * the author), paced against the actual measured duration of each .ogg file so
 * the last word lands close to when the recording ends.
 */
public class MemoryCrystalScreen extends Screen {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "textures/gui/memory_crystal.png");
    private static final int TEX_W = 360, TEX_H = 64;

    // Real transcripts, provided directly by the author.
    public static final String[][] LINES = {
            {},
            {"Day forty-seven.",
             "We found something beneath the lower chambers.",
             "At first, we thought it was a mineral.",
             "It isn't.",
             "The crystal reacts to our symbols.",
             "We've tried moving it.",
             "It always returns to the same position.",
             "Tomorrow, we're going deeper."},
            {"The symbols are older than our settlement.",
             "We've tried translating them.",
             "Nothing makes sense.",
             "But the crystals understand them.",
             "Whenever we bring one near the symbols...",
             "the light changes.",
             "Maybe the symbols aren't meant to be read.",
             "Maybe they're meant to be used."},
            {"The deeper we go, the stranger it becomes.",
             "Our clocks no longer agree.",
             "Mine says we've been here for three hours.",
             "The others say six.",
             "We checked the mechanisms.",
             "They're working perfectly.",
             "Yesterday, one of the clocks stopped.",
             "Today, it started again.",
             "It was running backwards.",
             "We need to leave."},
            {"We've found the source.",
             "The energy isn't coming from the crystals.",
             "They're only storing it.",
             "Whatever is beneath us...",
             "it's much older.",
             "We've found traces of it in every chamber.",
             "The deeper we dig, the stronger the readings become.",
             "We should never have dug this deep.",
             "But we're too close now.",
             "We have to know what's down there."},
            {"We've finally built it.",
             "The Gate is ready.",
             "Twelve years of work...",
             "and tomorrow we'll finally know if it works.",
             "The calculations are consistent.",
             "The energy is stable.",
             "For the first time, we've managed to control the field.",
             "We don't know what lies beyond it.",
             "But if our calculations are correct...",
             "we should be able to see what came before.",
             "Not another world.",
             "Our world.",
             "Before us.",
             "Tomorrow, we begin the experiment."},
            {"...the readings are impossible...",
             "...it's already reacting...",
             "We haven't even activated—",
             "Wait.",
             "Did you hear that?",
             "Who's there?",
             "No.",
             "No, that's impossible.",
             "Everyone left the chamber.",
             "I'm alone.",
             "Who's there?!"},
            {"If anyone finds this...",
             "don't trust the recordings.",
             "Some of them aren't from us.",
             "I don't know how that's possible.",
             "I've checked the crystals.",
             "The recordings are real.",
             "The voices are ours.",
             "But the dates...",
             "the dates are wrong.",
             "I've heard my own voice.",
             "Before I ever recorded it.",
             "I heard myself say something I haven't said yet.",
             "I don't know what this place is doing to us.",
             "If you find the Gate...",
             "don't activate it.",
             "Please.",
             "I already know what happens.",
             "...I'm sorry."},
    };

    private final int recordingId;
    private final ItemStack crystalStack;
    private final List<String> words = new ArrayList<>();
    private final int durationTicks;
    private int ticksOpen = 0;
    private SimpleSoundInstance soundInstance;

    public MemoryCrystalScreen(int recordingId, ItemStack crystalStack) {
        super(Component.translatable(String.format("item.timewarp.memory_crystal_%03d.title", recordingId)));
        this.recordingId = recordingId;
        this.crystalStack = crystalStack;
        this.durationTicks = com.timewarp.timewarp.item.MemoryCrystalItem.playbackTicks(recordingId);
        for (String line : LINES[recordingId]) {
            for (String w : line.split(" ")) {
                if (!w.isBlank()) words.add(w);
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        ticksOpen = 0;
        soundInstance = SimpleSoundInstance.forUI(TimeWarpSounds.recordingFor(recordingId), 1.0f, 1.0f);
        Minecraft.getInstance().getSoundManager().play(soundInstance);
    }

    @Override
    public void onClose() {
        if (soundInstance != null) {
            Minecraft.getInstance().getSoundManager().stop(soundInstance);
        }
        super.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        ticksOpen++;
    }

    private int currentWordsRevealed() {
        if (words.isEmpty()) return 0;
        double progress = Math.min(1.0, (double) ticksOpen / durationTicks);
        return Math.min(words.size(), (int) Math.ceil(progress * words.size()));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        int x = (width - TEX_W) / 2;
        int y = (height - TEX_H) / 2;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);

        renderCrystalPortrait(guiGraphics, x, y);
        renderText(guiGraphics, x, y);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderCrystalPortrait(GuiGraphics guiGraphics, int panelX, int panelY) {
        // Portrait box interior is roughly (5,5)-(51,51) within the 360x64 texture.
        int boxCenterX = panelX + 28;
        int boxCenterY = panelY + 28;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(boxCenterX - 8, boxCenterY - 8, 0);
        guiGraphics.pose().scale(2.2f, 2.2f, 1.0f);
        guiGraphics.renderItem(crystalStack, 0, 0);
        guiGraphics.pose().popPose();
    }

    private void renderText(GuiGraphics guiGraphics, int panelX, int panelY) {
        Font font = this.font;
        int textX = panelX + 62;
        int textRight = panelX + TEX_W - 12;
        int maxWidth = textRight - textX;

        guiGraphics.drawString(font, title, textX, panelY + 6, 0xE8E8E8, false);

        boolean finished = currentWordsRevealed() >= words.size();
        boolean blinkOn = finished || (ticksOpen / 10) % 2 == 0;
        Component rec = Component.translatable("gui.timewarp.memory_crystal.rec");
        int recWidth = font.width(rec);
        if (blinkOn) {
            guiGraphics.fill(textRight - recWidth - 10, panelY + 6, textRight - recWidth - 4, panelY + 12, 0xFFE23A3A);
        }
        guiGraphics.drawString(font, rec, textRight - recWidth, panelY + 5, 0xE23A3A, false);

        // Progress bar
        int barY = panelY + TEX_H - 8;
        int barW = maxWidth;
        int filled = words.isEmpty() ? barW : (int) ((long) currentWordsRevealed() * barW / Math.max(1, words.size()));
        guiGraphics.fill(textX, barY, textX + barW, barY + 2, 0x552B2B2B);
        guiGraphics.fill(textX, barY, textX + filled, barY + 2, 0xFF35E4E0);

        // Subtitles — rolling window: wrap everything revealed so far, show only the
        // last couple of lines (older lines scroll off), since the panel is short.
        String revealedText = String.join(" ", words.subList(0, currentWordsRevealed()));
        List<FormattedText> wrapped = font.getSplitter().splitLines(revealedText, maxWidth, net.minecraft.network.chat.Style.EMPTY);
        int maxLines = 2;
        int startLine = Math.max(0, wrapped.size() - maxLines);
        int lineY = panelY + 20;
        for (int i = startLine; i < wrapped.size(); i++) {
            guiGraphics.drawString(font, Component.literal(wrapped.get(i).getString()), textX, lineY, 0xCFCFCF, false);
            lineY += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
