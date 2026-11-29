package com.timewarp.timewarp.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.timewarp.timewarp.blockentity.TemporalGateBlockEntity;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Draws the Temporal Fracture as procedural, untextured, vertex-colored geometry —
 * a small cluster of jagged overlapping triangles rather than a flat rectangle, so it
 * reads as "torn open" rather than as a portal. No PNG involved anywhere in this class
 * (per the "don't create textures this phase" rule); the cyan/blue palette comes purely
 * from per-vertex color. Swapping in real shader/particle-heavy art later doesn't
 * require touching the block or BlockEntity, only this renderer.
 */
public class TemporalGateRenderer implements BlockEntityRenderer<TemporalGateBlockEntity> {

    private static final RenderType FRACTURE_RENDER_TYPE = RenderType.create(
            "timewarp:temporal_fracture",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES,
            256,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .createCompositeState(false)
    );
    // NOTE: translucency/no-cull/write-mask are intentionally left at their defaults
    // (opaque, back-face culled) — the equivalent RenderStateShard constants
    // (TRANSLUCENT_TRANSPARENCY, NO_CULL, COLOR_WRITE) are declared `protected` in
    // this Forge version and aren't accessible from outside net.minecraft.client.renderer.
    // Back-face culling is harmless here since putTriangle()/putTriangleReversed()
    // already emit both winding orders by hand. The one real visual cost is that the
    // fracture renders fully opaque instead of soft-translucent — acceptable for now;
    // revisit with a proper custom RenderType (or Forge's IRenderTypeBuffer helpers)
    // if the opaque look isn't good enough once you can see it in-game.

    // A handful of hand-picked offsets (within the 0..1 block space) so the crack reads
    // as an irregular cluster of shards rather than a single flat plane.
    private static final float[][] SHARDS = {
            {0.5f, 0.3f, 0.5f, 0.35f, 0.75f, 0.4f, 0.65f, 0.55f, 0.6f},
            {0.45f, 0.35f, 0.55f, 0.55f, 0.65f, 0.5f, 0.5f, 0.85f, 0.45f},
            {0.55f, 0.4f, 0.45f, 0.4f, 0.6f, 0.6f, 0.6f, 0.5f, 0.35f},
    };

    public TemporalGateRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TemporalGateBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
                        int packedLight, int packedOverlay) {
        // Skip entirely while fully collapsed (growth == 0) -- covers both the very
        // first tick after FRACTURE_APPEARING places the block and the last tick of
        // FRACTURE_COLLAPSING before the Core removes it, so nothing flashes at full
        // size for a single frame at either end of the sequence.
        float growth = be.getGrowth();
        if (growth <= 0.0f) return;

        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float pulse = 0.6f + 0.4f * Mth.sin((time + partialTick) * 0.1f);

        poseStack.pushPose();

        // Scale the whole shard cluster from its centre (0.5, 0.5, 0.5) by the Core's
        // growth factor -- this is what makes FRACTURE_EXPANDING actually read as the
        // Fracture growing outward instead of the block just switching visibility on.
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(growth, growth, growth);
        poseStack.translate(-0.5, -0.5, -0.5);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = bufferSource.getBuffer(FRACTURE_RENDER_TYPE);

        float r = 0.35f, g = 0.85f + 0.15f * pulse, b = 1.0f;
        // Alpha still pulses on top of the growth-driven scale, but is also capped by
        // growth so a half-formed Fracture reads as faint as well as small.
        float alpha = (0.55f + 0.35f * pulse) * growth;

        for (float[] tri : SHARDS) {
            putTriangle(consumer, matrix, tri, r, g, b, alpha);
            // Back face too, since this render type has no culling but we want both
            // winding orders lit consistently from any viewing angle.
            putTriangleReversed(consumer, matrix, tri, r, g, b, alpha);
        }

        poseStack.popPose();
    }

    private void putTriangle(VertexConsumer consumer, Matrix4f matrix, float[] tri, float r, float g, float b, float a) {
        consumer.vertex(matrix, tri[0], tri[1], tri[2]).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, tri[3], tri[4], tri[5]).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, tri[6], tri[7], tri[8]).color(r, g, b, a).endVertex();
    }

    private void putTriangleReversed(VertexConsumer consumer, Matrix4f matrix, float[] tri, float r, float g, float b, float a) {
        consumer.vertex(matrix, tri[6], tri[7], tri[8]).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, tri[3], tri[4], tri[5]).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, tri[0], tri[1], tri[2]).color(r, g, b, a).endVertex();
    }
}
