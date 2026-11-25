package me.jellysquid.mods.sodium.client.render.texture;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.embeddedt.embeddium.impl.render.chunk.compile.GlobalChunkBuildContext;
import org.jetbrains.annotations.Nullable;

public class SpriteUtil {
    public static void markSpriteActive(@Nullable TextureAtlasSprite sprite) {
        if (sprite == null) {
            // Can happen in some cases, for example if a mod passes a BakedQuad with a null sprite
            // to a VertexConsumer that does not have a texture element.
            return;
        }

        SpriteContentsExtended contents = (SpriteContentsExtended) sprite.contents();

        if (!contents.sodium$isActive()) {
            contents.sodium$setActive(true);
        }

        if(contents.sodium$hasAnimation()) {
            var context = GlobalChunkBuildContext.get();

            if (context != null) {
                context.captureAdditionalSprite(sprite);
            }
        }
    }

    public static void markSpriteActiveForFrame(@Nullable TextureAtlasSprite sprite) {
        if (sprite == null) {
            return;
        }

        SpriteContentsExtended contents = (SpriteContentsExtended) sprite.contents();

        if (!contents.sodium$isActive()) {
            contents.sodium$setActive(true);
        }
    }

    public static boolean hasAnimation(TextureAtlasSprite sprite) {
        return ((SpriteContentsExtended) sprite.contents()).sodium$hasAnimation();
    }
}
