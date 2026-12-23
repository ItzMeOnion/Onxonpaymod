package com.onxon.race1b.ui;

import com.onxon.race1b.data.Stopwatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Small stopwatch box, drawn in the top right of the dashboard and optionally in-game. */
public final class StopwatchHud {
	public static final int WIDTH = 112;
	public static final int HEIGHT = 30;

	private StopwatchHud() {
	}

	public static void draw(GuiGraphics g, int x, int y) {
		Stopwatch stopwatch = Stopwatch.get();
		Font font = Minecraft.getInstance().font;
		Draw.glow(g, x, y, WIDTH, HEIGHT, 0xFFFFB02E, 2, 0.4F);
		Draw.panel(g, x, y, WIDTH, HEIGHT, 0xE6100D08, 0xE6060504, 0xFFB8860B);
		int dot = stopwatch.running() ? 0xFF5CFF7A : 0xFFFF6B6B;
		g.fill(x + 7, y + 8, x + 12, y + 13, dot);
		Draw.text(g, font, "STOPWATCH", x + 16, y + 4, 0xFF8A8F9C);
		Draw.text(g, font, Stopwatch.format(stopwatch.elapsedMs()), x + 16, y + 15, 0xFFFFD35A);
	}
}
