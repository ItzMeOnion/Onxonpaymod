package com.onxon.race1b.fx;

import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.data.Payment;
import com.onxon.race1b.model.Tier;
import com.onxon.race1b.ui.Draw;
import com.onxon.race1b.util.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Full-screen payment celebrations, one at a time, in arrival order.
 * Each tier plays its own scene: coin fountain, fireworks, lightning storm, confetti cannons,
 * treasure chest, jackpot reels, orbital laser, meteor shower, then a black hole that collapses into a supernova.
 * Payments of $1M and up fade to black, stay black for the whole scene, then fade out at the end.
 */
public final class Celebrations {
	private static final Celebrations INSTANCE = new Celebrations();
	private static final float BLACKOUT_SECONDS = 0.6F;
	private static final float BLACKOUT_FADE_IN = 0.75F;
	private static final float BLACKOUT_FADE_OUT = 0.9F;
	private static final long BLACKOUT_MIN_AMOUNT = 1_000_000L;
	private static final float[] DURATIONS = {3.5F, 4.5F, 4.5F, 5.0F, 6.0F, 6.5F, 6.5F, 7.0F, 8.5F};
	private static final float[] STRIKES = {0.5F, 1.3F, 1.9F, 2.6F, 3.2F, 3.7F, 4.1F};
	private static final float[] REEL_STOP = {1.5F, 2.0F, 2.5F};
	private static final int[] REEL_TARGET = {30, 40, 50};
	private static final String[] SYMBOLS = {"$", "7", "*", "+", "%"};
	private static final int[] SYMBOL_COLORS = {0xFFFFD35A, 0xFFFF5F5F, 0xFF8EF3FF, 0xFF7CFF8E, 0xFFFFB02E};
	private static final int[] PALETTE = {
			0xFFFFD35A, 0xFFFFB02E, 0xFFFFFFFF, 0xFF8EF3FF, 0xFFFFF4C2, 0xFFFF8A3D, 0xFFB98CFF, 0xFFFF5FA2
	};
	private static final float DRAG = 1.6F;
	private static final float GIANT_BIRTH = 3.4F;
	private static final float GIANT_IMPACT = 4.1F;

	private final List<Effect> effects = new ArrayList<>();
	private final Random random = new Random();

	private Celebrations() {
	}

	public static Celebrations get() {
		return INSTANCE;
	}

	public void onPayment(Payment payment) {
		ModConfig config = ModConfig.get();
		if (!config.celebrations) {
			return;
		}
		Tier tier = Tier.forAmount(payment.amount);
		if (tier == null || !config.enabledTiers[tier.ordinal()]) {
			return;
		}
		int scene = tier.ordinal();
		boolean blackout = payment.amount >= BLACKOUT_MIN_AMOUNT;
		Effect effect = new Effect(random, tier.label(), "+" + Text.money(payment.amount), payment.player,
				tier.color(), scene, DURATIONS[scene], config.celebrationParticles, config.screenEffects, blackout);
		if (config.celebrationSounds) {
			effect.onStart = () -> Sounds.payment(tier);
		}
		effects.add(effect);
	}

	public void milestone(long target) {
		ModConfig config = ModConfig.get();
		if (!config.celebrations) {
			return;
		}
		Effect effect = new Effect(random, "MILESTONE REACHED", Text.money(target), null,
				0xFFFFD35A, 1, 6.0F, config.celebrationParticles, config.screenEffects, false);
		if (config.celebrationSounds) {
			effect.onStart = Sounds::milestone;
		}
		effects.add(effect);
	}

	public void render(GuiGraphics g, int width, int height) {
		if (effects.isEmpty()) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		long now = System.currentTimeMillis();
		Effect e = effects.get(0);
		if (e.start < 0L) {
			e.start = now;
		}
		float elapsed = (now - e.start) / 1000F;
		if (elapsed >= e.totalDuration()) {
			effects.remove(0);
			return;
		}
		if (!e.started && elapsed >= e.preDelay) {
			e.started = true;
			if (e.onStart != null) {
				e.onStart.run();
			}
		}
		e.draw(g, font, width, height, elapsed);
	}

	/* ---------- shared helpers ---------- */

	private static float scale(int w, int h) {
		return Math.max(1F, Math.min(w, h) / 420F);
	}

	private static int r(float v) {
		return Math.round(v);
	}

	/** Filled dot of the given size, snapped to whole pixels. */
	private static void dot(GuiGraphics g, float x, float y, float size, int color) {
		int px = r(x);
		int py = r(y);
		int s = Math.max(1, r(size));
		g.fill(px, py, px + s, py + s, color);
	}

	/** Filled circle built from horizontal spans. */
	private static void disc(GuiGraphics g, float cx, float cy, float radius, int color) {
		if (radius < 0.5F) {
			return;
		}
		int y0 = r(cy - radius);
		int y1 = r(cy + radius);
		for (int y = y0; y <= y1; y++) {
			float dy = y - cy;
			float half = (float) Math.sqrt(Math.max(0F, radius * radius - dy * dy));
			g.fill(r(cx - half), y, r(cx + half), y + 1, color);
		}
	}

	/** Ring of dots around an ellipse. */
	private static void ringDots(GuiGraphics g, float cx, float cy, float rx, float ry, int segments,
			float size, int color) {
		for (int i = 0; i < segments; i++) {
			double a = i * Math.PI * 2D / segments;
			dot(g, cx + (float) Math.cos(a) * rx, cy + (float) Math.sin(a) * ry, size, color);
		}
	}

	/** Thick-ish line made of dots. */
	private static void segment(GuiGraphics g, float x1, float y1, float x2, float y2, float size, int color) {
		float len = Math.max(1F, (float) Math.hypot(x2 - x1, y2 - y1));
		int steps = Math.max(1, (int) (len / 2F));
		for (int i = 0; i <= steps; i++) {
			float k = i / (float) steps;
			dot(g, x1 + (x2 - x1) * k, y1 + (y2 - y1) * k, size, color);
		}
	}

	/** Coins as [vxFrac, vyFrac, birth, phase]; velocities are fractions of screen height per second. */
	private static float[][] coinSpray(Random rnd, int count, float from, float to, float minUp, float maxUp,
			float xMin, float xMax) {
		float[][] out = new float[count][4];
		for (float[] c : out) {
			c[0] = xMin + rnd.nextFloat() * (xMax - xMin);
			c[1] = minUp + rnd.nextFloat() * (maxUp - minUp);
			c[2] = from + rnd.nextFloat() * (to - from);
			c[3] = rnd.nextFloat() * (float) (Math.PI * 2D);
		}
		return out;
	}

	/** Sparks as [ox, oy, vxFrac, vyFrac, birth, life, size, colour]. */
	private static float[][] burstSparks(Random rnd, float ox, float oy, float spread, int bursts, int per,
			float first, float gap, float speedMin, float speedMax) {
		float[][] out = new float[bursts * per][8];
		for (int b = 0; b < bursts; b++) {
			float birth = first + b * gap + rnd.nextFloat() * gap * 0.4F;
			float bx = ox + (rnd.nextFloat() - 0.5F) * spread;
			float by = oy + (rnd.nextFloat() - 0.5F) * spread * 0.6F;
			int col = rnd.nextInt(PALETTE.length);
			for (int k = 0; k < per; k++) {
				float[] s = out[b * per + k];
				double a = rnd.nextDouble() * Math.PI * 2D;
				float sp = speedMin + rnd.nextFloat() * (speedMax - speedMin);
				s[0] = bx;
				s[1] = by;
				s[2] = (float) Math.cos(a) * sp;
				s[3] = (float) Math.sin(a) * sp;
				s[4] = birth;
				s[5] = 1.1F + rnd.nextFloat() * 1.5F;
				s[6] = 1.5F + rnd.nextFloat() * 2.2F;
				s[7] = col;
			}
		}
		return out;
	}

	/* ---------- one payment or milestone ---------- */

	private static final class Effect {
		private final String title;
		private final String subtitle;
		private final String player;
		private final int color;
		private final int scene;
		private final float duration;
		private final boolean screen;
		/** Seconds of black before the scene starts. Zero when there is no blackout. */
		private final float preDelay;
		private final long seed;

		private float[][] sparks = new float[0][];
		private float[][] coinsA = new float[0][];
		private float[][] coinsB = new float[0][];
		private float[][] pieces = new float[0][];
		private float[][] streaks = new float[0][];
		private float[][] meteors = new float[0][];
		private float[][] stars = new float[0][];
		private float[][] orbiters = new float[0][];

		long start = -1L;
		boolean started;
		Runnable onStart;

		Effect(Random rnd, String title, String subtitle, String player, int color, int scene,
				float duration, boolean particles, boolean screen, boolean blackout) {
			this.title = title;
			this.subtitle = subtitle;
			this.player = player;
			this.color = color;
			this.scene = scene;
			this.duration = duration;
			this.screen = screen;
			this.preDelay = blackout ? BLACKOUT_SECONDS : 0F;
			this.seed = rnd.nextLong();
			build(rnd, particles, duration);
		}

		private void build(Random rnd, boolean particles, float duration) {
			int many = particles ? 1 : 0;
			switch (scene) {
				case 0 -> {
					coinsA = coinSpray(rnd, 60 * many, 0.2F, 2.4F, 0.9F, 1.4F, 0.05F, 0.3F);
					coinsB = coinSpray(rnd, 60 * many, 0.4F, 2.6F, 0.9F, 1.4F, -0.3F, -0.05F);
				}
				case 1 -> sparks = burstSparks(rnd, 0.5F, 0.35F, 0.7F, 5 * many, 30, 0.3F, 0.6F, 0.25F, 0.55F);
				case 2 -> {
					streaks = new float[110 * many][3];
					for (float[] st : streaks) {
						st[0] = rnd.nextFloat();
						st[1] = 0.9F + rnd.nextFloat() * 0.6F;
						st[2] = rnd.nextFloat();
					}
				}
				case 3 -> {
					pieces = new float[140 * many][6];
					for (int i = 0; i < pieces.length; i++) {
						float[] p = pieces[i];
						float side = i % 2;
						float ang = side == 0
								? (float) (-Math.PI / 2 + rnd.nextFloat() * 0.9D)
								: (float) (-Math.PI / 2 - rnd.nextFloat() * 0.9D);
						p[0] = side;
						p[1] = ang;
						p[2] = 0.55F + rnd.nextFloat() * 0.5F;
						p[3] = 0.05F + rnd.nextFloat() * 1.0F;
						p[4] = rnd.nextFloat() * 6.28F;
						p[5] = rnd.nextInt(PALETTE.length);
					}
				}
				case 4 -> coinsA = coinSpray(rnd, 70 * many, 1.5F, 3.4F, 0.7F, 1.3F, -0.3F, 0.3F);
				case 5 -> {
					coinsA = coinSpray(rnd, 60 * many, 2.8F, 4.6F, 0.8F, 1.3F, 0.05F, 0.3F);
					coinsB = coinSpray(rnd, 60 * many, 2.9F, 4.8F, 0.8F, 1.3F, -0.3F, -0.05F);
				}
				case 6 -> sparks = burstSparks(rnd, 0.5F, 0.74F, 0.12F, 3 * many, 30, 2.8F, 0.12F, 0.3F, 0.7F);
				case 7 -> {
					meteors = new float[26 * many][6];
					for (float[] m : meteors) {
						m[0] = -0.1F + rnd.nextFloat() * 1.2F;
						m[1] = -0.35F + rnd.nextFloat() * 0.5F;
						m[2] = 0.9F + rnd.nextFloat() * 0.5F;
						m[3] = 0.2F + rnd.nextFloat() * Math.max(0.5F, duration - 2.6F);
						m[4] = 2F + rnd.nextFloat() * 2F;
						m[5] = rnd.nextInt(PALETTE.length);
					}
				}
				default -> {
					stars = new float[150 * many][3];
					for (float[] st : stars) {
						st[0] = rnd.nextFloat() * 6.28F;
						st[1] = (float) Math.sqrt(rnd.nextFloat());
						st[2] = 1F + rnd.nextFloat() * 2F;
					}
					orbiters = new float[160 * many][4];
					for (float[] o : orbiters) {
						o[0] = rnd.nextFloat() * 6.28F;
						o[1] = 0.45F + rnd.nextFloat() * 0.55F;
						o[2] = 0.6F + rnd.nextFloat() * 0.6F;
						o[3] = rnd.nextFloat();
					}
					sparks = burstSparks(rnd, 0.5F, 0.5F, 0F, 5 * many, 36, 2.9F, 0.1F, 0.35F, 0.8F);
				}
			}
		}

		float totalDuration() {
			return preDelay + duration;
		}

		/** Black fade-in, black held for the whole scene, then the scene itself. */
		void draw(GuiGraphics g, Font font, int w, int h, float elapsed) {
			if (preDelay > 0F && elapsed < preDelay) {
				float a = Draw.clamp01(elapsed / (preDelay * BLACKOUT_FADE_IN));
				g.fill(0, 0, w, h, Draw.withAlpha(0xFF000000, a));
				return;
			}
			float t = elapsed - preDelay;
			if (preDelay > 0F) {
				float cover = Draw.clamp01((duration - t) / BLACKOUT_FADE_OUT);
				g.fill(0, 0, w, h, Draw.withAlpha(0xFF000000, cover));
			}
			drawScene(g, font, w, h, t);
		}

		private void drawScene(GuiGraphics g, Font font, int w, int h, float t) {
			float fade = Draw.clamp01(Math.min(t * 4F, (duration - t) * 2.2F));
			float shake = screen && scene >= 4 ? 5F * (scene / 8F) * fade : 0F;
			g.pose().pushMatrix();
			if (shake > 0F) {
				g.pose().translate((float) Math.sin(t * 47F) * shake, (float) Math.cos(t * 53F) * shake);
			}
			if (screen && scene >= 2) {
				vignette(g, w, h, fade);
			}
			switch (scene) {
				case 0 -> coinFountain(g, w, h, t, fade);
				case 1 -> fireworks(g, w, h, t, fade);
				case 2 -> lightning(g, w, h, t, fade);
				case 3 -> confetti(g, w, h, t, fade);
				case 4 -> treasureChest(g, w, h, t, fade);
				case 5 -> jackpot(g, font, w, h, t, fade);
				case 6 -> orbitalLaser(g, w, h, t, fade);
				case 7 -> meteorShower(g, w, h, t, fade);
				default -> blackHole(g, w, h, t, fade);
			}
			drawTitle(g, font, w, h, t, fade);
			g.pose().popMatrix();
		}

		private void vignette(GuiGraphics g, int w, int h, float fade) {
			int band = Math.max(12, h / 6);
			g.fillGradient(0, 0, w, band, Draw.withAlpha(color, 0.45F * fade), Draw.withAlpha(color, 0F));
			g.fillGradient(0, h - band, w, h, Draw.withAlpha(color, 0F), Draw.withAlpha(color, 0.45F * fade));
		}

		/** Rotating sunburst that grows out from a point. */
		private void sunburst(GuiGraphics g, float cx, float cy, float t, float fade, int count, int col) {
			float maxLen = Math.max(cx, cy) * 2.2F;
			float grow = Draw.clamp01(t / 0.6F);
			for (int i = 0; i < count; i++) {
				double a = t * 0.35D + i * Math.PI * 2D / count;
				float dx = (float) Math.cos(a);
				float dy = (float) Math.sin(a);
				for (int st = 1; st <= 24; st++) {
					float rr = 60F + (maxLen * grow - 60F) * (st / 24F);
					if (rr <= 60F) {
						continue;
					}
					dot(g, cx + dx * rr, cy + dy * rr, 2F, Draw.withAlpha(col, fade * 0.35F * (1F - st / 24F)));
				}
			}
		}

		/** Sparks with short trails, gravity pulling them down. */
		private void drawSparks(GuiGraphics g, int w, int h, float t, float fade) {
			for (float[] s : sparks) {
				float age = t - s[4];
				if (age < 0F || age > s[5]) {
					continue;
				}
				int c = PALETTE[(int) s[7]];
				float a = fade * (1F - age / s[5]);
				for (int k = 4; k >= 1; k--) {
					float ta = age - k * 0.03F;
					if (ta < 0F) {
						continue;
					}
					float tx = s[0] * w + s[2] * h * ta;
					float ty = s[1] * h + s[3] * h * ta + 0.25F * h * ta * ta;
					dot(g, tx, ty, s[6] * 0.8F, Draw.withAlpha(c, a * (0.45F - k * 0.09F)));
				}
				float x = s[0] * w + s[2] * h * age;
				float y = s[1] * h + s[3] * h * age + 0.25F * h * age * age;
				dot(g, x, y, s[6], Draw.withAlpha(c, a));
			}
		}

		/** Coins launched from (ox, oy), with gravity. Layout is [vxFrac, vyFrac, birth, phase]. */
		private void drawCoins(GuiGraphics g, float[][] arr, float ox, float oy, int h, float t, float fade) {
			for (float[] c : arr) {
				float age = t - c[2];
				if (age < 0F || age > 3.2F) {
					continue;
				}
				float x = ox + c[0] * h * age;
				float y = oy - c[1] * h * age + 0.75F * h * age * age;
				if (y > h + 6F) {
					continue;
				}
				float cw = Math.max(1F, Math.abs((float) Math.cos(c[3] + age * 9F)) * 9F);
				int col = Draw.lerp(0xFFFFC93C, 0xFFFFFFFF, 0.25F + 0.25F * (float) Math.sin(age * 12F + c[3]));
				g.fill(r(x), r(y), r(x + cw), r(y + 5F), Draw.withAlpha(col, fade));
				g.fill(r(x), r(y + 4F), r(x + cw), r(y + 5F), Draw.withAlpha(0xFF9A6B12, fade));
			}
		}

		/* ----- scene 0: coin fountain from both bottom corners ----- */
		private void coinFountain(GuiGraphics g, int w, int h, float t, float fade) {
			drawCoins(g, coinsA, 0.08F * w, h, h, t, fade);
			drawCoins(g, coinsB, 0.92F * w, h, h, t, fade);
			float pulse = 0.5F + 0.5F * (float) Math.sin(t * 6F);
			g.fill(0, 0, w, h, Draw.withAlpha(color, 0.04F * fade * pulse));
		}

		/* ----- scene 1: fireworks bursts with trails ----- */
		private void fireworks(GuiGraphics g, int w, int h, float t, float fade) {
			float pulse = 0.5F + 0.5F * (float) Math.sin(t * 9F);
			g.fill(0, 0, w, h, Draw.withAlpha(color, 0.05F * fade * pulse));
			drawSparks(g, w, h, t, fade);
		}

		/* ----- scene 2: lightning storm ----- */
		private void lightning(GuiGraphics g, int w, int h, float t, float fade) {
			g.fill(0, 0, w, h, Draw.withAlpha(0xFF0B1630, 0.35F * fade));
			for (float[] rd : streaks) {
				float y = ((rd[2] + t * rd[1]) % 1F) * (h + 60F) - 30F;
				float x = rd[0] * w + y * 0.08F;
				segment(g, x, y, x - 3F, y + 12F, 1F, Draw.withAlpha(0xFFBFE6FF, 0.3F * fade));
			}
			for (int i = 0; i < STRIKES.length; i++) {
				float age = t - STRIKES[i];
				if (age < 0F || age > 0.45F) {
					continue;
				}
				float a = fade * (1F - age / 0.45F);
				g.fill(0, 0, w, h, Draw.withAlpha(0xFFFFFFFF, 0.22F * a));
				drawBolt(g, w, h, i, a);
			}
		}

		private void drawBolt(GuiGraphics g, int w, int h, int idx, float a) {
			Random rnd = new Random(seed + idx * 131L);
			float x = (0.2F + rnd.nextFloat() * 0.6F) * w;
			float y = 0F;
			for (int i = 0; i < 14; i++) {
				float nx = x + (rnd.nextFloat() - 0.5F) * 0.06F * w;
				float ny = y + h * 0.75F / 14F;
				segment(g, x, y, nx, ny, 5F, Draw.withAlpha(color, 0.25F * a));
				segment(g, x, y, nx, ny, 1.5F, Draw.withAlpha(0xFFFFFFFF, a));
				x = nx;
				y = ny;
			}
		}

		/* ----- scene 3: confetti cannons from both bottom corners ----- */
		private void confetti(GuiGraphics g, int w, int h, float t, float fade) {
			float pulse = 0.5F + 0.5F * (float) Math.sin(t * 5F);
			g.fill(0, 0, w, h, Draw.withAlpha(color, 0.03F * fade * pulse));
			for (float[] p : pieces) {
				float age = t - p[3];
				if (age < 0F || age > 4.2F) {
					continue;
				}
				float e = (1F - (float) Math.exp(-DRAG * age)) / DRAG;
				float x = p[0] * w + (float) Math.cos(p[1]) * p[2] * h * e;
				float y = h + (float) Math.sin(p[1]) * p[2] * h * e + (0.9F * h / DRAG) * (age - e);
				if (y > h + 4F) {
					continue;
				}
				float a = fade * Draw.clamp01((4.2F - age) / 1F);
				float flutter = Math.abs((float) Math.cos(p[4] + age * 9F));
				int c = PALETTE[(int) p[5]];
				g.fill(r(x), r(y), r(x + 2F + 6F * flutter), r(y + 3F), Draw.withAlpha(c, a));
			}
		}

		/* ----- scene 4: treasure chest drops, rattles, opens, sprays coins ----- */
		private void treasureChest(GuiGraphics g, int w, int h, float t, float fade) {
			float s = scale(w, h);
			float cx = w * 0.5F;
			float top = h * 0.46F;
			float dropP = Draw.clamp01(t / 0.8F);
			float ease = 1F - (1F - dropP) * (1F - dropP) * (1F - dropP);
			float y = -90F * s + (top + 90F * s) * ease;
			float rattle = t > 0.8F && t < 1.4F ? (float) Math.sin(t * 60F) * 4F * s : 0F;
			float open = Draw.clamp01((t - 1.4F) / 0.4F);
			float x = cx + rattle;

			if (open > 0F) {
				g.fillGradient(r(x - 30F * s), r(y - 220F * s * open), r(x + 30F * s), r(y),
						Draw.withAlpha(color, 0F), Draw.withAlpha(color, 0.4F * open * fade));
			}

			int brown = 0xFF7A4520;
			int dark = 0xFF4A2A10;
			float bw = 48F * s;
			float lidTop = y - 18F * s - open * 22F * s;
			g.fill(r(x - bw), r(lidTop), r(x + bw), r(lidTop + 18F * s), Draw.withAlpha(brown, fade));
			g.fill(r(x - bw), r(lidTop + 8F * s), r(x + bw), r(lidTop + 11F * s), Draw.withAlpha(color, fade));
			if (open > 0F) {
				g.fill(r(x - bw + 4F * s), r(y - 2F * s), r(x + bw - 4F * s), r(y + 4F * s),
						Draw.withAlpha(0xFFFFF4C2, open * fade));
			}
			g.fill(r(x - bw), r(y), r(x + bw), r(y + 34F * s), Draw.withAlpha(brown, fade));
			g.fill(r(x - bw), r(y + 30F * s), r(x + bw), r(y + 34F * s), Draw.withAlpha(dark, fade));
			g.fill(r(x - 4F * s), r(y), r(x + 4F * s), r(y + 12F * s), Draw.withAlpha(color, fade));

			if (t >= 1.5F) {
				drawCoins(g, coinsA, x, y + 10F * s, h, t, fade);
			}
		}

		/* ----- scene 5: jackpot reels spin, stop, then win with coins ----- */
		private void jackpot(GuiGraphics g, Font font, int w, int h, float t, float fade) {
			float s = scale(w, h);
			float cellW = 58F * s;
			float cellH = 42F * s;
			float frameW = 3F * cellW + 28F * s;
			float frameH = 3F * cellH + 24F * s;
			float cx = w * 0.5F;
			float cy = h * 0.5F;
			float fx = cx - frameW / 2F;
			float fy = cy - frameH / 2F;
			boolean win = t >= REEL_STOP[2] + 0.1F;
			float flash = win ? 0.5F + 0.5F * (float) Math.sin(t * 14F) : 0F;
			int frame = win ? Draw.lerp(0xFFFFD35A, 0xFFFFFFFF, flash) : 0xFFB98CFF;

			g.fill(r(fx - 6F * s), r(fy - 6F * s), r(fx + frameW + 6F * s), r(fy + frameH + 6F * s),
					Draw.withAlpha(frame, fade));
			g.fill(r(fx), r(fy), r(fx + frameW), r(fy + frameH), Draw.withAlpha(0xFF0A0712, fade));

			for (int i = 0; i < 3; i++) {
				float rx = fx + 14F * s + i * cellW;
				float stop = REEL_STOP[i];
				float p = t < stop ? 1F - (float) Math.pow(1F - Draw.clamp01(t / stop), 3D) : 1F;
				float pos = p * REEL_TARGET[i];
				int base = (int) Math.floor(pos);
				float frac = pos - base;
				for (int k = -2; k <= 2; k++) {
					float ry = cy + (k - frac) * cellH;
					if (Math.abs(ry - cy) > 1.5F * cellH) {
						continue;
					}
					int sym = Math.floorMod(base + k, SYMBOLS.length);
					g.fill(r(rx), r(ry - cellH / 2F + 2F * s), r(rx + cellW - 4F * s), r(ry + cellH / 2F - 2F * s),
							Draw.withAlpha(0xFF1B1430, fade));
					float sc = 2.2F * s;
					String text = SYMBOLS[sym];
					float sw = font.width(text) * sc;
					Draw.scaledText(g, font, text, rx + (cellW - 4F * s) / 2F - sw / 2F,
							ry - font.lineHeight * sc / 2F, sc, Draw.withAlpha(SYMBOL_COLORS[sym], fade), true);
				}
			}

			if (win) {
				float pl = 0.25F + 0.2F * flash;
				g.fill(r(fx), r(cy - cellH / 2F), r(fx + frameW), r(cy + cellH / 2F),
						Draw.withAlpha(0xFFFFD35A, pl * fade));
				drawCoins(g, coinsA, 0.08F * w, h, h, t, fade);
				drawCoins(g, coinsB, 0.92F * w, h, h, t, fade);
			}
		}

		/* ----- scene 6: orbital laser from a satellite onto a target, then a blast ----- */
		private void orbitalLaser(GuiGraphics g, int w, int h, float t, float fade) {
			float s = scale(w, h);
			float tx = w * 0.5F;
			float ty = h * 0.74F;
			float sx = w * 0.14F + (float) Math.sin(t * 0.6F) * 8F * s;
			float sy = h * 0.12F;
			float beamA = t < 2.8F ? 1F : Draw.clamp01(1F - (t - 2.8F) / 0.4F);

			disc(g, sx, sy, 14F * s, Draw.withAlpha(color, 0.25F * fade));
			disc(g, sx, sy, 6F * s, Draw.withAlpha(0xFFFFFFFF, fade));

			if (t < 1.4F) {
				float p = Draw.clamp01(t / 1.4F);
				float rad = (90F - 64F * p) * s;
				ringDots(g, tx, ty, rad, rad * 0.5F, 48, 2F * s, Draw.withAlpha(color, fade * (0.3F + 0.7F * p)));
				disc(g, sx, sy, (14F + 20F * p) * s, Draw.withAlpha(color, 0.12F * p * fade));
			} else {
				float f = Draw.clamp01((t - 1.4F) / 0.5F);
				float bx = sx + (tx - sx) * f;
				float by = sy + (ty - sy) * f;
				segment(g, sx, sy, bx, by, 18F * s, Draw.withAlpha(color, 0.16F * fade * beamA));
				segment(g, sx, sy, bx, by, 9F * s, Draw.withAlpha(color, 0.45F * fade * beamA));
				segment(g, sx, sy, bx, by, 3F * s, Draw.withAlpha(0xFFFFFFFF, fade * beamA));
				float lock = 0.5F + 0.5F * (float) Math.sin(t * 10F);
				ringDots(g, tx, ty, 28F * s, 14F * s, 40, 2F * s, Draw.withAlpha(color, fade * (0.5F + 0.5F * lock)));
			}

			if (t >= 2.8F) {
				float b = t - 2.8F;
				if (b < 0.25F) {
					g.fill(0, 0, w, h, Draw.withAlpha(0xFFFFFFFF, 0.5F * (1F - b / 0.25F) * fade));
				}
				float glow = Draw.clamp01(1F - b / 0.8F);
				disc(g, tx, ty, 30F * s * glow, Draw.withAlpha(color, 0.5F * glow * fade));
				if (b < 1.3F) {
					ringDots(g, tx, ty, b * w * 0.35F, b * h * 0.12F, 70, 3F * s,
							Draw.withAlpha(color, fade * (1F - b / 1.3F)));
				}
				drawSparks(g, w, h, t, fade);
			}
		}

		/* ----- scene 7: meteor shower with a giant impact ----- */
		private void meteorShower(GuiGraphics g, int w, int h, float t, float fade) {
			float s = scale(w, h);
			float landY = 0.9F * h;
			for (float[] m : meteors) {
				float age = t - m[3];
				if (age < 0F) {
					continue;
				}
				float speed = m[2] * h;
				float y = -0.06F * h + speed * age;
				float x = m[0] * w + m[1] * y;
				float impactAge = (landY + 0.06F * h) / speed;
				int c = PALETTE[(int) m[5]];
				if (age <= impactAge) {
					for (int k = 1; k <= 12; k++) {
						float yk = y - k * 7F * s;
						float xk = m[0] * w + m[1] * yk;
						dot(g, xk, yk, (4F - k * 0.25F) * s, Draw.withAlpha(c, fade * 0.5F * (1F - k / 12F)));
					}
					dot(g, x, y, m[4] * s, Draw.withAlpha(0xFFFFFFFF, fade));
				} else if (age - impactAge < 0.5F) {
					float b = age - impactAge;
					float a = fade * (1F - b / 0.5F);
					float ix = m[0] * w + m[1] * landY;
					ringDots(g, ix, landY, (8F + b * 60F) * s, (4F + b * 24F) * s, 24, 2F * s,
							Draw.withAlpha(c, a));
				}
			}

			float gAge = t - GIANT_BIRTH;
			if (gAge >= 0F && t < GIANT_IMPACT) {
				float gy = -0.1F * h + (0.8F * h / 0.7F) * gAge;
				float gx = w * 0.5F;
				for (int k = 1; k <= 10; k++) {
					disc(g, gx, gy - k * 18F * s, (20F - k * 1.5F) * s, Draw.withAlpha(color, 0.12F * (1F - k / 10F) * fade));
				}
				disc(g, gx, gy, 26F * s, Draw.withAlpha(color, 0.25F * fade));
				disc(g, gx, gy, 16F * s, Draw.withAlpha(color, 0.9F * fade));
				disc(g, gx, gy, 8F * s, Draw.withAlpha(0xFFFFFFFF, fade));
			}

			float b = t - GIANT_IMPACT;
			if (b >= 0F) {
				float cx = w * 0.5F;
				if (b < 0.35F) {
					g.fill(0, 0, w, h, Draw.withAlpha(0xFFFFFFFF, 0.6F * (1F - b / 0.35F) * fade));
				}
				disc(g, cx, landY, 60F * s * Draw.clamp01(1F - b / 1.5F), Draw.withAlpha(0xFFFFF4C2, 0.3F * fade));
				if (b < 1.6F) {
					ringDots(g, cx, landY, b * w * 0.45F, b * h * 0.14F, 80, 3F * s,
							Draw.withAlpha(0xFFFFD35A, fade * (1F - b / 1.6F)));
				}
			}
		}

		/* ----- scene 8: black hole forms, collapses, then bangs into a supernova ----- */
		private void blackHole(GuiGraphics g, int w, int h, float t, float fade) {
			float s = scale(w, h);
			float cx = w * 0.5F;
			float cy = h * 0.5F;
			float formP = Draw.clamp01(t / 2.2F);
			float form = 1F - (1F - formP) * (1F - formP) * (1F - formP);
			float collapse = Draw.clamp01((t - 2.3F) / 0.6F);
			float bangAge = t - 2.9F;
			float bangP = bangAge >= 0F ? Draw.clamp01(bangAge / 0.4F) : 0F;
			float disk = 0.3F * h * form * (1F - collapse);
			float hole = (0.06F * h + 0.02F * h * form) * (1F - bangP);

			for (float[] st : stars) {
				float rr = st[1] * Math.max(w, h) * 0.55F * (1F - 0.6F * form) * (1F - collapse * 0.8F);
				float ang = st[0] + t * (0.15F + 0.5F / (st[1] + 0.2F));
				float x = cx + (float) Math.cos(ang) * rr;
				float y = cy + (float) Math.sin(ang) * rr * 0.6F;
				dot(g, x, y, st[2] * s, Draw.withAlpha(0xFFFFFFFF, fade * (0.3F + 0.5F * st[1])));
			}

			if (disk > 2F) {
				ringDots(g, cx, cy, disk, disk * 0.32F, 90, 2F * s, Draw.withAlpha(color, fade * 0.35F));
				ringDots(g, cx, cy, disk * 0.7F, disk * 0.7F * 0.32F, 70, 1.5F * s,
						Draw.withAlpha(0xFFFFFFFF, fade * 0.2F));
				for (float[] o : orbiters) {
					float rf = o[1];
					float rad = disk * rf;
					float speed = o[2] * (0.45F / (rf + 0.15F));
					float ang = o[0] + t * speed;
					float x = cx + (float) Math.cos(ang) * rad;
					float y = cy + (float) Math.sin(ang) * rad * 0.32F;
					int col = Draw.lerp(0xFFFFFFFF, color, o[3]);
					float size = (2F + (1F - rf) * 2.5F) * s;
					boolean behind = Math.sin(ang) < 0D;
					float a = fade * (behind ? 0.35F : 0.9F) * (1F - collapse * 0.5F);
					dot(g, x, y, size, Draw.withAlpha(col, a));
				}
			}

			disc(g, cx, cy, hole, Draw.withAlpha(0xFF000000, 0.97F * fade));
			if (hole > 1F) {
				float shimmer = 0.6F + 0.4F * (float) Math.sin(t * 5F);
				ringDots(g, cx, cy, hole * 1.12F, hole * 1.12F, 80, 1.5F * s,
						Draw.withAlpha(0xFFFFF4C2, fade * shimmer));
			}

			if (bangAge >= 0F) {
				float flashA = Draw.clamp01(1F - bangAge / 0.35F);
				if (flashA > 0F) {
					g.fill(0, 0, w, h, Draw.withAlpha(0xFFFFFFFF, 0.8F * flashA * fade));
				}
				drawSparks(g, w, h, t, fade);
				for (int k = 0; k < 2; k++) {
					float b = bangAge - k * 0.2F;
					if (b <= 0F || b > 1.8F) {
						continue;
					}
					float a = fade * (1F - b / 1.8F);
					ringDots(g, cx, cy, b * w * 0.42F, b * h * 0.25F, 80, 3F * s, Draw.withAlpha(color, a));
				}
				if (screen) {
					sunburst(g, cx, cy, bangAge, fade, 22, color);
				}
			}
		}

		/* ----- title, subtitle and payer name ----- */
		private void drawTitle(GuiGraphics g, Font font, int w, int h, float t, float fade) {
			float pop = Draw.clamp01(t * 5F);
			float ease = 1F - (1F - pop) * (1F - pop);
			float base = scene >= 8 ? 3.2F : 1.6F + scene * 0.22F;
			float tw = Math.max(1F, font.width(title));
			float ts = Math.min(base, w * 0.9F / tw) * (0.6F + 0.4F * ease);
			float x0 = w / 2F - tw * ts / 2F;
			float ty = h * 0.2F;

			int offset = 0;
			for (int i = 0; i < title.length(); i++) {
				String ch = String.valueOf(title.charAt(i));
				float wave = (float) Math.sin(t * 6F + i * 0.55F) * 3F * ts;
				float shimmer = 0.3F * (1F + (float) Math.sin(t * 8F + i * 0.7F));
				int col = Draw.lerp(color, 0xFFFFFFFF, shimmer);
				Draw.scaledText(g, font, ch, x0 + offset * ts, ty + wave, ts, Draw.withAlpha(col, fade), true);
				offset += font.width(ch);
			}

			float subScale = 1.2F + scene * 0.12F;
			float subW = font.width(subtitle) * subScale;
			float sy = ty + 10F * ts + 6F;
			Draw.scaledText(g, font, subtitle, w / 2F - subW / 2F, sy, subScale,
					Draw.withAlpha(0xFFFFFFFF, fade), true);

			if (player != null) {
				float labelScale = 1.4F + scene * 0.08F;
				float labelY = sy + 10F * subScale + 10F;
				String label = "PAID BY";
				float labelW = font.width(label) * labelScale;
				Draw.scaledText(g, font, label, w / 2F - labelW / 2F, labelY, labelScale,
						Draw.withAlpha(0xFFFFFFFF, fade), true);

				float grow = 0.6F + 0.4F * ease;
				float nameScale = Math.min(4.2F, w * 0.85F / Math.max(1F, font.width(player))) * grow;
				float nameW = font.width(player) * nameScale;
				float nameX = w / 2F - nameW / 2F;
				float nameY = labelY + 10F * labelScale + 8F;
				float shimmer = 0.5F + 0.5F * (float) Math.sin(t * 5F);
				int nameCol = Draw.lerp(0xFFFFD35A, 0xFFFFFFFF, shimmer * 0.4F);
				int outline = Draw.withAlpha(0xFF000000, fade);
				float o = 1.5F;
				Draw.scaledText(g, font, player, nameX - o, nameY, nameScale, outline, false);
				Draw.scaledText(g, font, player, nameX + o, nameY, nameScale, outline, false);
				Draw.scaledText(g, font, player, nameX, nameY - o, nameScale, outline, false);
				Draw.scaledText(g, font, player, nameX, nameY + o, nameScale, outline, false);
				Draw.scaledText(g, font, player, nameX, nameY, nameScale, Draw.withAlpha(nameCol, fade), false);
			}
		}
	}
}
