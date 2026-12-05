package me.jellysquid.mods.sodium.client.world;

import com.mojang.blaze3d.systems.RenderSystem;
import me.jellysquid.mods.sodium.client.SodiumClientMod;
import net.minecraft.network.FriendlyByteBuf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SectionSharing {
    private static final Logger LOGGER = LoggerFactory.getLogger("Embeddium");
    public static volatile boolean enabled = fromOptions();
    public static long adopted;
    public static long declined;

    private static Capture capturing;
    private static Thread captureThread;

    private static FriendlyByteBuf offeredBuffer;
    private static Capture offered;
    private static FriendlyByteBuf activeBuffer;
    private static Capture active;
    private static int cursor;
    private static int currentIndex = -1;

    private SectionSharing() {
    }

    private static boolean fromOptions() {
        try {
            return SodiumClientMod.options().advanced.shareChunkSectionsInSingleplayer;
        } catch (Throwable e) {
            return false;
        }
    }

    public static final class Capture {
        final Object[] data;
        final int[] start;
        final int[] length;
        int count;

        Capture(int sections) {
            this.data = new Object[sections];
            this.start = new int[sections];
            this.length = new int[sections];
        }
    }

    public static void beginCapture(int sections) {
        captureThread = Thread.currentThread();
        capturing = new Capture(sections);
    }

    public static boolean capturing() {
        return capturing != null && Thread.currentThread() == captureThread;
    }

    public static void captured(Object data, int start, int length) {
        Capture capture = capturing;
        if (capture == null || Thread.currentThread() != captureThread) {
            return;
        }
        if (capture.count >= capture.data.length) {
            capturing = null;
            return;
        }
        int i = capture.count++;
        capture.data[i] = data;
        capture.start[i] = start;
        capture.length[i] = length;
    }

    public static Capture endCapture() {
        if (Thread.currentThread() != captureThread) {
            return null;
        }
        Capture capture = capturing;
        capturing = null;
        captureThread = null;
        return capture != null && capture.count == capture.data.length ? capture : null;
    }

    public static void offer(FriendlyByteBuf buffer, Capture capture) {
        offeredBuffer = buffer;
        offered = capture;
    }

    public static void begin(FriendlyByteBuf buffer) {
        boolean match = enabled && buffer != null && buffer == offeredBuffer && RenderSystem.isOnRenderThread();
        activeBuffer = match ? buffer : null;
        active = match ? offered : null;
        cursor = 0;
        currentIndex = -1;
        offeredBuffer = null;
        offered = null;
    }

    public static void end() {
        activeBuffer = null;
        active = null;
        currentIndex = -1;
    }

    public static void nextSection(FriendlyByteBuf buffer) {
        Capture capture = active;
        if (capture == null || buffer != activeBuffer || !RenderSystem.isOnRenderThread()) {
            currentIndex = -1;
            return;
        }
        currentIndex = cursor < capture.count ? cursor++ : -1;
    }

    public static Object take(FriendlyByteBuf buffer, int bits) {
        int i = currentIndex;
        currentIndex = -1;
        Capture capture = active;
        if (i < 0 || capture == null || buffer != activeBuffer || !RenderSystem.isOnRenderThread()) {
            return null;
        }
        int length = capture.length[i];
        int reader = buffer.readerIndex();
        if (reader != capture.start[i] || buffer.readableBytes() < length || length < 1 || buffer.getUnsignedByte(reader) != bits) {
            declined(i, reader, capture.start[i], length);
            return null;
        }
        buffer.skipBytes(length);
        adopted();
        return capture.data[i];
    }

    public static Object peek() {
        Capture capture = active;
        int i = currentIndex;
        return capture != null && i >= 0 ? capture.data[i] : null;
    }

    private static void adopted() {
        if (adopted++ == 0) {
            LOGGER.info("Chunk sections now share block storage with the integrated server");
        } else if (adopted % 20000 == 0) {
            LOGGER.debug("Shared chunk sections: {} adopted, {} declined", adopted, declined);
        }
    }

    private static void declined(int section, int reader, int start, int length) {
        if (declined++ == 0) {
            LOGGER.warn("Chunk section sharing declined section {} (reader {} vs {}, length {}), reading it from the packet", section, reader, start, length);
        }
    }
}
