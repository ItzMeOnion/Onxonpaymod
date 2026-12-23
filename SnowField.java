package com.onxon.race1b.fx;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Falling snow drawn with plain rectangles, so it needs no textures and stays cheap. */
public final class SnowField {
	private static final int BASE_COUNT = 320;
	private static final int GLOW_COLOR = 0xFFFFE7B8;

	private final List<Flake> flakes = new ArrayList<>();
	private final Random random = new Random();
	private long lastNanos = System.nanoTime();

	public void render(GuiGraphics g, int width, int height, float density, float speed) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - lastNanos) / 1_000_000_000F);
		lastNanos = now;

		int target = Math.round(BASE_COUNT * Math.max(0F, density));
		while (flakes.size() < target) {
			Flake f = new Flake();
			respawn(f, width, height, true);
			flakes.add(f);
		}
		while (flakes.size() > target) {
			flakes.remove(flakes.size() - 1);
		}

		for (Flake f : flakes) {
			f.phase += dt * f.wobble;
			f.x += (float) Math.sin(f.phase) * f.drift * dt;
			f.y += f.fall * speed * dt;
			if (f.y > height + 4F || f.x < -6F || f.x > width + 6F) {
				respawn(f, width, height, false);
			}
			draw(g, f);
		}
	}

	private void respawn(Flake f, int width, int height, boolean anywhere) {
		f.size = 1 + random.nextInt(3);
		f.fall = 22F + random.nextFloat() * 55F;
		f.drift = 6F + random.nextFloat() * 12F;
		f.wobble = 0.8F + random.nextFloat() * 1.2F;
		f.phase = random.nextFloat() * (float) (Math.PI * 2D);
		f.alpha = 0.35F + random.nextFloat() * 0.65F;
		f.glow = random.nextFloat() < 0.2F;
		f.x = random.nextFloat() * Math.max(1, width);
		f.y = anywhere ? random.nextFloat() * height : -4F - random.nextFloat() * 30F;
	}

	private static void draw(GuiGraphics g, Flake f) {
		int x = Math.round(f.x);
		int y = Math.round(f.y);
		int alpha = Math.round(f.alpha * 255F);
		if (f.glow) {
			int halo = (Math.round(alpha * 0.22F) << 24) | (GLOW_COLOR & 0x00FFFFFF);
			g.fill(x - 1, y - 1, x + f.size + 1, y + f.size + 1, halo);
		}
		g.fill(x, y, x + f.size, y + f.size, (alpha << 24) | 0x00FFFFFF);
	}

	private static final class Flake {
		int size;
		float x;
		float y;
		float fall;
		float drift;
		float wobble;
		float phase;
		float alpha;
		boolean glow;
	}
}
