/* 
package com.timewarp.timewarp.client;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.init.TimeWarpEffects;

@Mod.EventBusSubscriber(modid = TimeWarp.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class NostalgiaModelEvents {
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        for (Map.Entry<ResourceLocation, net.minecraft.client.resources.model.BakedModel> entry : event.getModels().entrySet()) {
            net.minecraft.client.resources.model.BakedModel model = entry.getValue();
            if (model == null) continue;
            entry.setValue(new NostalgiaBakedModel(model));
        }
    }

    private static final class NostalgiaBakedModel implements net.minecraft.client.resources.model.BakedModel {
        private static int debugLogCount = 0;
        private final net.minecraft.client.resources.model.BakedModel delegate;

        NostalgiaBakedModel(net.minecraft.client.resources.model.BakedModel delegate) {
            this.delegate = delegate;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
            List<BakedQuad> quads = delegate.getQuads(state, side, rand);
            if (!hasNostalgiaActive() || quads == null || quads.isEmpty()) {
                return quads;
            }
            // Only apply nostalgia remap for actual block models (state != null)
            if (state == null) {
                return quads;
            }
            List<BakedQuad> replaced = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                TextureAtlasSprite sprite = quad.getSprite();
                TextureAtlasSprite remapped = remapSprite(sprite);
                if (remapped == null || remapped == sprite) {
                    replaced.add(quad);
                } else {
                    replaced.add(new BakedQuad(quad.getVertices(), quad.getTintIndex(), quad.getDirection(), remapped, quad.isShade(), quad.hasAmbientOcclusion()));
                }
            }
            return replaced;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return delegate.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return delegate.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return delegate.usesBlockLight();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            // Keep particle icons unchanged to avoid unwanted UI/particles swap
            return delegate.getParticleIcon();
        }

        @Override
        public net.minecraft.client.renderer.block.model.ItemTransforms getTransforms() {
            return delegate.getTransforms();
        }

        @Override
        public net.minecraft.client.renderer.block.model.ItemOverrides getOverrides() {
            return delegate.getOverrides();
        }

        @Override
        public boolean isCustomRenderer() {
            return delegate.isCustomRenderer();
        }

        private static boolean hasNostalgiaActive() {
            // Nostalgia disabled. Keep code in place for future re-enable.
            return false;
        }

        private TextureAtlasSprite remapSprite(TextureAtlasSprite sprite) {
            if (sprite == null) {
                return null;
            }
            ResourceLocation name = sprite.contents().name();
            if (name == null) {
                return sprite;
            }
            if (!hasNostalgiaActive()) {
                return sprite;
            }
            String path = name.getPath();
            if (!path.startsWith("block/")) {
                return sprite;
            }
            ResourceLocation candidateBlock = new ResourceLocation(TimeWarp.MODID, path);
            ResourceLocation candidateNostalgia = new ResourceLocation(TimeWarp.MODID, "block/nostalgia");
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) {
                return sprite;
            }
            try {
                java.util.function.Function<ResourceLocation, TextureAtlasSprite> atlas = mc.getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
                if (atlas != null) {
                    TextureAtlasSprite candidateSprite = atlas.apply(candidateBlock);
                    if (candidateSprite != null && !isMissingSprite(candidateSprite)) {
                        return candidateSprite;
                    }
                    TextureAtlasSprite nostalgiaSprite = atlas.apply(candidateNostalgia);
                    if (nostalgiaSprite != null && !isMissingSprite(nostalgiaSprite)) {
                        return nostalgiaSprite;
                    }
                }
            } catch (Exception e) {
                TimeWarp.LOGGER.warn("nostalgia remap error for sprite {} candidate {}", name, candidateBlock, e);
            }
            return sprite;
        }

        private static boolean isMissingSprite(TextureAtlasSprite sprite) {
            if (sprite == null) {
                return true;
            }
            ResourceLocation spriteName = sprite.contents().name();
            if (spriteName == null) {
                return true;
            }
            return spriteName.getPath().contains("missing") || spriteName.getPath().contains("missingno");
        }
    }
}
*/