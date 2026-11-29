package com.timewarp.timewarp.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.timewarp.timewarp.blockentity.ForgeAnimationState;
import com.timewarp.timewarp.blockentity.TemporalForgeBlockEntity;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Rotates the forge's oxidized rings during their corresponding processing stages. */
public final class TemporalForgeRenderer implements BlockEntityRenderer<TemporalForgeBlockEntity> {
    private static final int SIDES = 12;
    private static final float ANGLE = Mth.TWO_PI / SIDES;
    private static final RenderType RING = RenderType.create(
            "timewarp:forge_ring", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256,
            false, false, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .createCompositeState(false));

    public TemporalForgeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TemporalForgeBlockEntity forge, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light, int overlay) {
        ForgeAnimationState state = forge.getState();
        if (state.ordinal() < ForgeAnimationState.INNER_RING.ordinal() || forge.getLevel() == null) return;
        float time = (forge.getLevel().getGameTime() % 1200 + partialTick) * Mth.TWO_PI / 120f;
        var matrix = stack.last().pose();
        var consumer = buffers.getBuffer(RING);
        float pulse = 0.82f + 0.18f * Mth.sin(time * 5f);
        float power = state.ordinal() >= ForgeAnimationState.CONVERGENCE.ordinal() ? 1f : 0.72f;
        drawRing(consumer, matrix, 0.29f, 0.86f, time * 2, power * pulse);
        if (state.ordinal() >= ForgeAnimationState.OUTER_RING.ordinal()) {
            drawRing(consumer, matrix, 0.43f, 0.98f, -time, power * (1.3f - pulse));
        }
    }

    private static void drawRing(VertexConsumer consumer, Matrix4f matrix, float radius,
                                 float y, float rotation, float intensity) {
        for (int side = 0; side < SIDES; side++) {
            float start = rotation + side * ANGLE;
            float end = start + ANGLE * 0.79f;
            float tint = side % 3 == 0 ? intensity : intensity * 0.59f;
            float inner = radius - 0.041f;
            vertex(consumer, matrix, inner, start, y, tint);
            vertex(consumer, matrix, inner, end, y, tint);
            vertex(consumer, matrix, radius, end, y, tint);
            vertex(consumer, matrix, radius, start, y, tint);
            vertex(consumer, matrix, radius, start, y, tint * 0.55f);
            vertex(consumer, matrix, radius, end, y, tint * 0.55f);
            vertex(consumer, matrix, inner, end, y, tint * 0.55f);
            vertex(consumer, matrix, inner, start, y, tint * 0.55f);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float radius, float angle,
                               float y, float tint) {
        consumer.vertex(matrix, 0.5f + radius * Mth.cos(angle), y, 0.5f + radius * Mth.sin(angle))
                .color(tint * 0.54f, tint, tint * 0.88f, 1.0f).endVertex();
    }
}
