package dev.aether.panel.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Antialiased 2D primitives for Minecraft 1.21.4.
 * Shapes are rasterized with Java2D at 4x resolution and downsampled before
 * being uploaded as GUI textures. This avoids the stair-stepped edges produced
 * by filling integer rectangles one scanline at a time.
 */
public final class GuiRender {
    private static final int SUPERSAMPLE = 4;
    private static final int MAX_SHAPE_CACHE_ENTRIES = 512;
    private static final AtomicInteger TEXTURE_IDS = new AtomicInteger();
    private static final Map<ShapeKey, Identifier> SHAPES =
            new LinkedHashMap<>(128, 0.75f, true);

    private static final int MAX_GLASS_CACHE_ENTRIES = 256;
    private static final Map<GlassKey, Identifier> GLASS =
            new LinkedHashMap<>(64, 0.75f, true);

    private static float alpha = 1.0f;

    private GuiRender() {
    }

    public static void setAlpha(float value) {
        alpha = Math.max(0.0f, Math.min(1.0f, value));
    }

    public static int fade(int color) {
        return GuiTheme.alpha(color, alpha);
    }

    public static void rect(DrawContext context, float x, float y, float width, float height,
                            float radius, int color) {
        rounded(context, x, y, width, height, radius, fade(color));
    }

    public static void shadow(DrawContext context, float x, float y, float width, float height,
                              float radius, float blur, int color) {
        int layers = Math.max(2, Math.min(5, Math.round(blur / 3.0f)));
        for (int i = layers; i >= 1; i--) {
            float spread = i * 0.75f;
            float strength = 0.035f + (layers - i) * 0.018f;
            rounded(context, x - spread, y - spread / 2.0f,
                    width + spread * 2.0f, height + spread,
                    radius + spread, fade(GuiTheme.alpha(color, strength)));
        }
    }

    /**
     * Frosted glass panel: translucent tint with a vertical gradient, a soft specular sheen
     * across the top half, and a light rim that fades toward the bottom. Rasterized once per
     * size and alpha step, like the other shapes.
     */
    public static void glass(DrawContext context, float x, float y, float width, float height,
                             float radius) {
        if (width <= 1.0f || height <= 1.0f) return;

        int left = (int) Math.floor(x);
        int top = (int) Math.floor(y);
        int right = (int) Math.ceil(x + width);
        int bottom = (int) Math.ceil(y + height);
        int actualWidth = right - left;
        int actualHeight = bottom - top;
        float actualRadius = Math.max(0.0f, Math.min(radius, Math.min(width, height) / 2.0f));

        int fillTop = quantizeColor(fade(GuiTheme.GLASS_TOP));
        if ((fillTop >>> 24) == 0) return;
        GlassKey key = new GlassKey(actualWidth, actualHeight,
                Math.round(actualRadius * 4.0f),
                fillTop,
                quantizeColor(fade(GuiTheme.GLASS_BOTTOM)),
                quantizeColor(fade(GuiTheme.GLASS_SHEEN)),
                quantizeColor(fade(GuiTheme.GLASS_EDGE_TOP)),
                quantizeColor(fade(GuiTheme.GLASS_EDGE_BOTTOM)));
        Identifier texture = GLASS.get(key);
        if (texture == null) {
            texture = createGlassTexture(key);
            GLASS.put(key, texture);
            trimGlassCache();
        }

        context.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,
                texture, left, top, 0.0f, 0.0f,
                actualWidth, actualHeight, actualWidth, actualHeight);
    }

    public static void circle(DrawContext context, float centerX, float centerY,
                              float radius, int color) {
        rect(context, centerX - radius, centerY - radius,
                radius * 2.0f, radius * 2.0f, radius, color);
    }

    public static void line(DrawContext context, float x1, float y1, float x2, float y2,
                            float width, int color) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(1, (int) Math.ceil(length * 1.5f));
        float half = width / 2.0f;
        int faded = fade(color);
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float x = x1 + (x2 - x1) * t;
            float y = y1 + (y2 - y1) * t;
            rounded(context, x - half, y - half, width, width, half, faded);
        }
    }

    private static void rounded(DrawContext context, float x, float y, float width,
                                float height, float radius, int color) {
        if (width <= 0.0f || height <= 0.0f || (color >>> 24) == 0) return;

        int left = (int) Math.floor(x);
        int top = (int) Math.floor(y);
        int right = (int) Math.ceil(x + width);
        int bottom = (int) Math.ceil(y + height);
        int actualWidth = right - left;
        int actualHeight = bottom - top;
        float actualRadius = Math.max(0.0f,
                Math.min(radius, Math.min(width, height) / 2.0f));

        int quantizedColor = quantizeColor(color);
        ShapeKey key = new ShapeKey(actualWidth, actualHeight,
                Math.round(actualRadius * 4.0f), quantizedColor);
        Identifier texture = SHAPES.get(key);
        if (texture == null) {
            texture = createShapeTexture(key);
            SHAPES.put(key, texture);
            trimShapeCache();
        }

        context.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,
                texture, left, top, 0.0f, 0.0f,
                actualWidth, actualHeight, actualWidth, actualHeight);
    }

    private static Identifier createShapeTexture(ShapeKey key) {
        MinecraftClient client = MinecraftClient.getInstance();
        int highWidth = key.width() * SUPERSAMPLE;
        int highHeight = key.height() * SUPERSAMPLE;
        BufferedImage high = new BufferedImage(highWidth, highHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = high.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(new Color(key.color(), true));
            float radius = key.radiusQuarterUnits() / 4.0f * SUPERSAMPLE;
            graphics.fill(new RoundRectangle2D.Float(0.0f, 0.0f,
                    highWidth, highHeight, radius * 2.0f, radius * 2.0f));
        } finally {
            graphics.dispose();
        }

        BufferedImage image = new BufferedImage(key.width(), key.height(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D downsample = image.createGraphics();
        try {
            downsample.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            downsample.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            downsample.drawImage(high, 0, 0, key.width(), key.height(), null);
        } finally {
            downsample.dispose();
        }

        NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA,
                key.width(), key.height(), false);
        for (int py = 0; py < key.height(); py++) {
            for (int px = 0; px < key.width(); px++) {
                nativeImage.setColorArgb(px, py, image.getRGB(px, py));
            }
        }

        NativeImageBackedTexture nativeTexture = new NativeImageBackedTexture(nativeImage);
        Identifier id = Identifier.of("aetherpanel", "gui/shapes/" + TEXTURE_IDS.incrementAndGet());
        client.getTextureManager().registerTexture(id, nativeTexture);
        nativeTexture.upload();
        return id;
    }

    private static Identifier createGlassTexture(GlassKey key) {
        MinecraftClient client = MinecraftClient.getInstance();
        int hw = key.width() * SUPERSAMPLE;
        int hh = key.height() * SUPERSAMPLE;
        float radius = key.radiusQuarterUnits() / 4.0f * SUPERSAMPLE;
        float stroke = SUPERSAMPLE; // one GUI pixel of rim

        BufferedImage high = new BufferedImage(hw, hh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = high.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);

            // Body: vertical tint gradient.
            graphics.setPaint(new GradientPaint(0.0f, 0.0f, new Color(key.fillTop(), true),
                    0.0f, hh, new Color(key.fillBottom(), true)));
            graphics.fill(new RoundRectangle2D.Float(0.0f, 0.0f, hw, hh, radius * 2.0f, radius * 2.0f));

            // Sheen: soft light across the upper half only.
            graphics.setPaint(new GradientPaint(0.0f, 0.0f, new Color(key.sheen(), true),
                    0.0f, hh * 0.5f, new Color(0x00FFFFFF, true)));
            graphics.fill(new RoundRectangle2D.Float(0.0f, 0.0f, hw, hh, radius * 2.0f, radius * 2.0f));

            // Rim: light at the top edge, fading out toward the bottom.
            float inset = stroke / 2.0f;
            graphics.setStroke(new BasicStroke(stroke));
            graphics.setPaint(new GradientPaint(0.0f, 0.0f, new Color(key.edgeTop(), true),
                    0.0f, hh, new Color(key.edgeBottom(), true)));
            graphics.draw(new RoundRectangle2D.Float(inset, inset,
                    hw - stroke, hh - stroke, radius * 2.0f, radius * 2.0f));
        } finally {
            graphics.dispose();
        }

        BufferedImage image = new BufferedImage(key.width(), key.height(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D downsample = image.createGraphics();
        try {
            downsample.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            downsample.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            downsample.drawImage(high, 0, 0, key.width(), key.height(), null);
        } finally {
            downsample.dispose();
        }

        NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA,
                key.width(), key.height(), false);
        for (int py = 0; py < key.height(); py++) {
            for (int px = 0; px < key.width(); px++) {
                nativeImage.setColorArgb(px, py, image.getRGB(px, py));
            }
        }

        NativeImageBackedTexture nativeTexture = new NativeImageBackedTexture(nativeImage);
        Identifier id = Identifier.of("aetherpanel", "gui/glass/" + TEXTURE_IDS.incrementAndGet());
        client.getTextureManager().registerTexture(id, nativeTexture);
        nativeTexture.upload();
        return id;
    }

    private static void trimGlassCache() {
        MinecraftClient client = MinecraftClient.getInstance();
        while (GLASS.size() > MAX_GLASS_CACHE_ENTRIES) {
            GlassKey oldest = GLASS.keySet().iterator().next();
            Identifier removed = GLASS.remove(oldest);
            if (removed != null) client.getTextureManager().destroyTexture(removed);
        }
    }

    private static void trimShapeCache() {
        MinecraftClient client = MinecraftClient.getInstance();
        while (SHAPES.size() > MAX_SHAPE_CACHE_ENTRIES) {
            ShapeKey oldest = SHAPES.keySet().iterator().next();
            Identifier removed = SHAPES.remove(oldest);
            if (removed != null) client.getTextureManager().destroyTexture(removed);
        }
    }

    /** Keep animated alpha changes smooth without creating a new GL texture every frame. */
    private static int quantizeColor(int color) {
        int alpha = quantize((color >>> 24) & 0xFF, 63);
        int red = quantize((color >>> 16) & 0xFF, 31);
        int green = quantize((color >>> 8) & 0xFF, 31);
        int blue = quantize(color & 0xFF, 31);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static int quantize(int channel, int levels) {
        return Math.round(Math.round(channel * levels / 255.0f) * 255.0f / levels);
    }

    private record ShapeKey(int width, int height, int radiusQuarterUnits, int color) {
    }

    private record GlassKey(int width, int height, int radiusQuarterUnits, int fillTop,
                            int fillBottom, int sheen, int edgeTop, int edgeBottom) {
    }
}
