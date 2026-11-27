package org.embeddedt.embeddium.render.chunk;

import me.jellysquid.mods.sodium.client.SodiumClientMod;
import org.embeddedt.embeddium.render.ShaderModBridge;

public final class ChunkFadeIn {
    public static final int MIN_DURATION_MILLIS = 100;
    public static final int MAX_DURATION_MILLIS = 2000;

    private ChunkFadeIn() {
    }

    public static int now() {
        return (int) (System.nanoTime() / 1_000_000L);
    }

    public static int duration() {
        return Math.max(MIN_DURATION_MILLIS, Math.min(SodiumClientMod.options().quality.chunkFadeInDuration, MAX_DURATION_MILLIS));
    }

    public static boolean enabled() {
        return SodiumClientMod.options().quality.enableChunkFadeIn;
    }

    public static boolean active() {
        return enabled() && !ShaderModBridge.areShadersEnabled();
    }

    public static float progress(int start, int now, int duration) {
        float t = Math.max(0.0f, Math.min((now - start) / (float) duration, 1.0f));
        return t * t * (3.0f - 2.0f * t);
    }
}
