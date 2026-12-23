package com.onxon.race1b.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Drawing helpers: layered panels, glows, scaled text and a crown icon built from rectangles. */
public final class Draw {
	private Draw() {
	}

	public static float clamp01(float v) {
		return Math.max(0F, Math.min(1F, v));
	}

	/** Replaces the alpha channel of an ARGB colour. */
	public static int withAlpha(int color, float alpha) {
		int a = Math.round(clamp01(alpha) * 255F);
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static int lerp(int from, int to, float t) {
		float k = clamp01(t);
		int a = mix((from >>> 24) & 0xFF, (to >>> 24) & 0xFF, k);
		int r = mix((from >>> 16) & 0xFF, (to >>> 16) & 0xFF, k);
		int g = mix((from >>> 8) & 0xFF, (to >>> 8) & 0xFF, k);
		int b = mix(from & 0xFF, to & 0xFF, k);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static int mix(int a, int b, float k) {
		return Math.round(a + (b - a) * k);
	}

	/** Shadowed gradient panel with a 1 px border. */
	public static void panel(GuiGraphics g, int x, int y, int w, int h, int top, int bottom, int border) {
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x66000000);
		g.fillGradient(x, y, x + w, y + h, top, bottom);
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);
	}

	/** Soft outer glow, drawn before the panel it surrounds. */
	public static void glow(GuiGraphics g, int x, int y, int w, int h, int color, int layers, float alpha) {
		for (int i = layers; i >= 1; i--) {
			float a = alpha * (0.10F / i);
			g.fill(x - i * 2, y - i * 2, x + w + i * 2, y + h + i * 2, withAlpha(color, a));
		}
	}

	public static void text(GuiGraphics g, Font font, String s, int x, int y, int color) {
		g.drawString(font, s, x, y, color, true);
	}

	public static void textRight(GuiGraphics g, Font font, String s, int rightX, int y, int color) {
		g.drawString(font, s, rightX - font.width(s), y, color, true);
	}

	public static void textCenter(GuiGraphics g, Font font, String s, int centerX, int y, int color) {
		g.drawString(font, s, centerX - font.width(s) / 2, y, color, true);
	}

	/** Draws text scaled around its top-left corner using the pose stack. */
	public static void scaledText(GuiGraphics g, Font font, String s, float x, float y, float scale,
			int color, boolean shadow) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font, s, 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	/** Small crown made of rectangles, about 14 by 10 px. */
	public static void crown(GuiGraphics g, int x, int y, int color) {
		g.fill(x, y + 6, x + 14, y + 9, color);
		g.fill(x, y + 1, x + 3, y + 6, color);
		g.fill(x + 5, y, x + 9, y + 6, color);
		g.fill(x + 11, y + 1, x + 14, y + 6, color);
		g.fill(x + 1, y + 9, x + 13, y + 10, withAlpha(color, 0.6F));
	}
}
