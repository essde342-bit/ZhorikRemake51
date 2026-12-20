package dev.aether.panel;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Independent UI typography rendered with Java's SansSerif family, not Minecraft's bitmap font.
 * Glyphs are rasterized at 4x resolution and downsampled to produce smooth, antialiased edges.
 */
public final class AetherText {
    private static final String FONT_FAMILY = Font.SANS_SERIF;
    private static final int SUPERSAMPLE = 3;
    private static final int MAX_CACHE_ENTRIES = 256;
    private static final Map<TextKey, TextTexture> CACHE = new LinkedHashMap<>(64, 0.75f, true);
    private static final AtomicInteger TEXTURE_IDS = new AtomicInteger();
    private static final Identifier LOGO_TEXTURE = Identifier.of("aetherpanel", "textures/gui/zhorik_logo.png");
    private static final FontRenderContext FONT_CONTEXT = new FontRenderContext(null, true, true);

    // Bundled UI font (Liberation Sans, SIL OFL): the same glyph outlines on every device,
    // instead of whatever the platform's generic SansSerif maps to.
    private static final Font REGULAR_BASE = loadFont("/assets/aetherpanel/fonts/ui-regular.ttf");
    private static final Font BOLD_BASE = loadFont("/assets/aetherpanel/fonts/ui-bold.ttf");

    private static Font loadFont(String path) {
        try (InputStream in = AetherText.class.getResourceAsStream(path)) {
            return in == null ? null : Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception ignored) {
            return null;
        }
    }

    /** Font at an exact pixel size with kerning; characters the bundled font lacks use the platform font. */
    private static Font uiFont(boolean bold, String text, float pixelSize) {
        Font base = bold ? BOLD_BASE : REGULAR_BASE;
        if (base == null || base.canDisplayUpTo(text) != -1) {
            base = new Font(FONT_FAMILY, bold ? Font.BOLD : Font.PLAIN, 1);
        }
        return base.deriveFont(java.util.Map.of(
                TextAttribute.SIZE, Float.valueOf(pixelSize),
                TextAttribute.KERNING, TextAttribute.KERNING_ON));
    }

    private AetherText() {
    }

    public static int width(String value, int size, boolean bold) {
        if (value == null || value.isEmpty()) return 0;
        Font font = uiFont(bold, value, (float) size);
        Rectangle2D bounds = font.getStringBounds(value, FONT_CONTEXT);
        return (int) Math.ceil(bounds.getWidth());
    }

    public static void draw(DrawContext context, String value, int x, int y,
                            int color, int size, boolean bold) {
        if (value == null || value.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        int scale100 = Math.round(Math.max(1.0f, (float) client.getWindow().getScaleFactor()) * 100.0f);
        TextKey key = new TextKey(value, color, size, bold, scale100);
        TextTexture texture = CACHE.get(key);
        if (texture == null) {
            texture = createTexture(client, key);
            CACHE.put(key, texture);
            trimCache(client);
        }

        context.drawTexture(RenderLayer::getGuiTextured, texture.id(), x, y, 0.0F, 0.0F,
                texture.guiWidth(), texture.guiHeight(),
                texture.width(), texture.height(), texture.width(), texture.height());
    }

    public static void drawLogo(DrawContext context, int x, int y, int width, int height) {
        context.drawTexture(RenderLayer::getGuiTextured, LOGO_TEXTURE,
                x, y, 0.0F, 0.0F, width, height, 256, 128, 256, 128);
    }

    private static TextTexture createTexture(MinecraftClient client, TextKey key) {
        // One GUI unit = renderScale real pixels. The glyphs are drawn at renderScale * SUPERSAMPLE,
        // then box-filtered down to exactly renderScale pixels per GUI unit, so every texel lands
        // on one screen pixel (1:1) and edges stay sharp and smooth at any GUI scale.
        double renderScale = Math.max(1.0, key.scale100() / 100.0);
        double highScale = renderScale * SUPERSAMPLE;
        Font font = uiFont(key.bold(), key.text(), (float) (Math.max(1, key.size()) * highScale));
        BufferedImage metricsImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D metricsGraphics = metricsImage.createGraphics();
        FontMetrics metrics;
        try {
            metricsGraphics.setFont(font);
            metrics = metricsGraphics.getFontMetrics();
        } finally {
            metricsGraphics.dispose();
        }

        int pad = (int) Math.round(highScale); // one GUI unit of padding, same offset as before
        int neededWidth = (int) Math.ceil(font.getStringBounds(key.text(), FONT_CONTEXT).getWidth()) + pad * 2;
        int neededHeight = metrics.getHeight() + pad * 2;
        int guiWidth = Math.max(1, (int) Math.ceil(neededWidth / highScale));
        int guiHeight = Math.max(1, (int) Math.ceil(neededHeight / highScale));
        int imageWidth = Math.max(1, (int) Math.round(guiWidth * renderScale));
        int imageHeight = Math.max(1, (int) Math.round(guiHeight * renderScale));
        int highWidth = imageWidth * SUPERSAMPLE;
        int highHeight = imageHeight * SUPERSAMPLE;

        BufferedImage high = new BufferedImage(highWidth, highHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = high.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setFont(font);
            graphics.setColor(new Color(key.color(), true));
            graphics.drawString(key.text(), pad, metrics.getAscent() + pad);
        } finally {
            graphics.dispose();
        }

        NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA,
                imageWidth, imageHeight, false);
        int samples = SUPERSAMPLE * SUPERSAMPLE;
        for (int py = 0; py < imageHeight; py++) {
            for (int px = 0; px < imageWidth; px++) {
                long alphaSum = 0;
                long redSum = 0;
                long greenSum = 0;
                long blueSum = 0;
                for (int sy = 0; sy < SUPERSAMPLE; sy++) {
                    for (int sx = 0; sx < SUPERSAMPLE; sx++) {
                        int argb = high.getRGB(px * SUPERSAMPLE + sx, py * SUPERSAMPLE + sy);
                        int alpha = (argb >>> 24) & 0xFF;
                        alphaSum += alpha;
                        redSum += (long) ((argb >> 16) & 0xFF) * alpha;
                        greenSum += (long) ((argb >> 8) & 0xFF) * alpha;
                        blueSum += (long) (argb & 0xFF) * alpha;
                    }
                }
                int outAlpha = (int) (alphaSum / samples);
                int outRed = alphaSum == 0 ? 0 : (int) (redSum / alphaSum);
                int outGreen = alphaSum == 0 ? 0 : (int) (greenSum / alphaSum);
                int outBlue = alphaSum == 0 ? 0 : (int) (blueSum / alphaSum);
                nativeImage.setColorArgb(px, py,
                        (outAlpha << 24) | (outRed << 16) | (outGreen << 8) | outBlue);
            }
        }

        NativeImageBackedTexture nativeTexture = new NativeImageBackedTexture(nativeImage);
        nativeTexture.setFilter(true, false);
        Identifier id = Identifier.of("aetherpanel", "ui_text/" + TEXTURE_IDS.incrementAndGet());
        client.getTextureManager().registerTexture(id, nativeTexture);
        nativeTexture.upload();
        return new TextTexture(id, imageWidth, imageHeight, guiWidth, guiHeight);
    }

    private static void trimCache(MinecraftClient client) {
        while (CACHE.size() > MAX_CACHE_ENTRIES) {
            TextKey oldest = CACHE.keySet().iterator().next();
            TextTexture removed = CACHE.remove(oldest);
            if (removed != null) client.getTextureManager().destroyTexture(removed.id());
        }
    }

    private record TextKey(String text, int color, int size, boolean bold, int scale100) {
    }

    private record TextTexture(Identifier id, int width, int height, int guiWidth, int guiHeight) {
    }
}
