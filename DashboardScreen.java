package com.onxon.race1b.ui;

import com.onxon.race1b.balance.BalanceTracker;
import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.data.Payment;
import com.onxon.race1b.data.PaymentStore;
import com.onxon.race1b.fx.Celebrations;
import com.onxon.race1b.fx.Notifier;
import com.onxon.race1b.fx.SnowField;
import com.onxon.race1b.model.Tier;
import com.onxon.race1b.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Full-screen race dashboard, opened with Right Shift. Game keeps running behind it. */
public final class DashboardScreen extends Screen {
	private static final int MARGIN = 24;
	private static final int GOLD = 0xFFFFD35A;
	private static final int DIM = 0xFF8A8F9C;

	private final SnowField snow = new SnowField();
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private Button stopwatchButton;
	private Button stopwatchResetButton;
	private boolean resetArmed;

	public DashboardScreen() {
		super(Component.literal("Onxon's Race to 1B"));
	}

	@Override
	protected void init() {
		this.clearWidgets();
		widgets.clear();
		int y = this.height - 26;
		widgets.add(addRenderableWidget(Button.builder(Component.literal("+ Log Payment"),
				b -> this.minecraft.setScreen(new ManualEntryScreen(this)))
				.bounds(this.width / 2 - 230, y, 150, 20).build()));
		widgets.add(addRenderableWidget(Button.builder(Component.literal("Manage Payments"),
				b -> this.minecraft.setScreen(new PaymentsScreen(this)))
				.bounds(this.width / 2 - 75, y, 150, 20).build()));
		stopwatchButton = addRenderableWidget(Button.builder(Component.literal("Start"),
				b -> com.onxon.race1b.data.Stopwatch.get().toggle())
				.bounds(this.width - StopwatchHud.WIDTH - 10, 46, 58, 18).build());
		widgets.add(stopwatchButton);
		stopwatchResetButton = addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
			if (!resetArmed) {
				resetArmed = true;
			} else {
				com.onxon.race1b.data.Stopwatch.get().reset();
				resetArmed = false;
			}
		}).bounds(this.width - 48, 46, 38, 18).build());
		widgets.add(stopwatchResetButton);
		widgets.add(addRenderableWidget(Button.builder(Component.literal("Settings"),
				b -> this.minecraft.setScreen(new ConfigScreen(this)))
				.bounds(this.width / 2 + 80, y, 150, 20).build()));
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		ModConfig c = ModConfig.get();
		BalanceTracker balance = BalanceTracker.get();
		balance.animate();

		drawBackground(g);
		if (c.snowDensity > 0F) {
			snow.render(g, this.width, this.height, c.snowDensity, c.snowSpeed);
		}

		drawTitle(g, c.title);
		Draw.textCenter(g, this.font, c.subtitle, this.width / 2, 40, 0xFFD8C27A);
		g.fill(this.width / 2 - 160, 52, this.width / 2 + 160, 53, 0x66D4AF37);

		drawBalance(g, balance, c.balanceDisplay);
		if (c.balanceDisplay && !balance.isAvailable()) {
			Draw.textCenter(g, this.font, "Type /bal in chat to set your balance", this.width / 2, 98, DIM);
		}

		int top = 118;
		int listTop = top;
		if (c.progressBar) {
			drawProgress(g, balance, c.goal, top);
			listTop = top + 70;
		}

		int bottom = this.height - 40;
		int available = this.width - MARGIN * 2;
		int leftW = c.leaderboard ? (int) ((available - 14) * 0.6F) : 0;
		if (c.leaderboard) {
			drawLeaderboard(g, MARGIN, listTop, leftW, bottom - listTop);
		}
		int rightX = c.leaderboard ? MARGIN + leftW + 14 : MARGIN;
		drawRecent(g, rightX, listTop, this.width - MARGIN - rightX, bottom - listTop);

		StopwatchHud.draw(g, this.width - StopwatchHud.WIDTH - 10, 10);
		stopwatchButton.setMessage(Component.literal(com.onxon.race1b.data.Stopwatch.get().running() ? "Pause" : "Start"));
		stopwatchResetButton.setMessage(Component.literal(resetArmed ? "Sure?" : "Reset"));

		for (AbstractWidget w : widgets) {
			w.render(g, mouseX, mouseY, partialTick);
		}
		Celebrations.get().render(g, this.width, this.height);
		Notifier.get().render(g, this.width, this.height);
	}

	private void drawBackground(GuiGraphics g) {
		g.fillGradient(0, 0, this.width, this.height, 0xFF03040A, 0xFF0A0D18);
		for (int x = 0; x < this.width; x += 32) {
			g.fill(x, 0, x + 1, this.height, 0x10D4AF37);
		}
		for (int y = 0; y < this.height; y += 32) {
			g.fill(0, y, this.width, y + 1, 0x10D4AF37);
		}
		g.fillGradient(0, 0, this.width, 60, 0xCC000000, 0x00000000);
		g.fillGradient(0, this.height - 60, this.width, this.height, 0x00000000, 0xCC000000);
	}

	/** Gold title with a shine that sweeps left to right. */
	private void drawTitle(GuiGraphics g, String title) {
		float scale = 2.2F;
		int unscaled = this.font.width(title);
		float x0 = this.width / 2F - unscaled * scale / 2F;
		float shine = (System.currentTimeMillis() % 3200L) / 3200F;
		float shineX = -0.25F + shine * 1.5F;

		g.pose().pushMatrix();
		g.pose().translate(x0, 14F);
		g.pose().scale(scale, scale);
		int offset = 0;
		for (int i = 0; i < title.length(); i++) {
			String ch = String.valueOf(title.charAt(i));
			float frac = offset / (float) Math.max(1, unscaled);
			float k = Draw.clamp01(1F - Math.abs(frac - shineX) / 0.14F);
			int color = Draw.lerp(0xFFB8860B, 0xFFFFF6CC, k);
			g.drawString(this.font, ch, offset, 0, color, true);
			offset += this.font.width(ch);
		}
		g.pose().popMatrix();
	}

	private void drawBalance(GuiGraphics g, BalanceTracker balance, boolean enabled) {
		if (!enabled) {
			return;
		}
		if (!balance.isAvailable()) {
			String msg = "Balance unavailable";
			float scale = 2.0F;
			Draw.scaledText(g, this.font, msg, this.width / 2F - this.font.width(msg) * scale / 2F, 66F,
					scale, DIM, true);
			return;
		}
		String text = Text.money(Math.round(balance.displayValue()));
		float scale = 3.4F;
		float x = this.width / 2F - this.font.width(text) * scale / 2F;
		float y = 60F;
		float flash = balance.flash();
		int glowColor = Draw.withAlpha(0xFFFFB02E, 0.18F + 0.3F * flash);
		Draw.scaledText(g, this.font, text, x - 2F, y, scale, glowColor, false);
		Draw.scaledText(g, this.font, text, x + 2F, y, scale, glowColor, false);
		Draw.scaledText(g, this.font, text, x, y - 2F, scale, glowColor, false);
		Draw.scaledText(g, this.font, text, x, y + 2F, scale, glowColor, false);
		Draw.scaledText(g, this.font, text, x, y, scale, Draw.lerp(GOLD, 0xFFFFFFFF, flash), true);
	}

	private void drawProgress(GuiGraphics g, BalanceTracker balance, long goal, int top) {
		int pw = Math.min(this.width - MARGIN * 2, 640);
		int x = this.width / 2 - pw / 2;
		int h = 60;
		Draw.glow(g, x, top, pw, h, 0xFFFFB02E, 3, 0.5F);
		Draw.panel(g, x, top, pw, h, 0xE6120E08, 0xE6080705, 0xFFB8860B);
		Draw.text(g, this.font, "YOUR JOURNEY TO ONE BILLION", x + 12, top + 8, GOLD);

		double ratio = balance.isAvailable() && goal > 0 ? Math.min(1D, balance.displayValue() / goal) : 0D;
		String pct = balance.isAvailable() ? String.format(Locale.US, "%.1f%%", ratio * 100D) : "--";
		Draw.textRight(g, this.font, pct, x + pw - 12, top + 8, GOLD);

		int bx = x + 12;
		int by = top + 28;
		int bw = pw - 24;
		int bh = 12;
		g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF3A2F12);
		g.fill(bx, by, bx + bw, by + bh, 0xFF0A0A0A);
		int filled = (int) Math.round(bw * ratio);
		if (filled > 0) {
			g.fillGradient(bx, by, bx + filled, by + bh, 0xFFFFE27A, 0xFFB8860B);
			float sweep = (System.currentTimeMillis() % 2400L) / 2400F;
			int sx = bx + Math.round(sweep * filled);
			if (sx < bx + filled) {
				g.fill(sx, by, Math.min(bx + filled, sx + 6), by + bh, 0x55FFFFFF);
			}
		}
		if (goal > 0) {
			for (long m : BalanceTracker.MILESTONES) {
				int mx = bx + (int) Math.round(bw * Math.min(1D, m / (double) goal));
				g.fill(mx, by - 2, mx + 1, by + bh + 2, 0x66FFFFFF);
			}
		}

		String amounts = balance.isAvailable()
				? Text.money(Math.round(balance.displayValue())) + " / " + Text.money(goal)
				: "Balance unavailable";
		Draw.text(g, this.font, amounts, bx, by + bh + 6, 0xFFD8C27A);
	}

	private void drawLeaderboard(GuiGraphics g, int x, int y, int w, int h) {
		Draw.panel(g, x, y, w, h, 0xE60B0D15, 0xE6060710, 0xFF3A2F12);
		Draw.text(g, this.font, "TOP 10 PAYMENTS:", x + 12, y + 9, GOLD);
		List<Payment> top = PaymentStore.get().top(10);
		int rowH = Math.max(14, Math.min(22, (h - 34) / 10));
		for (int i = 0; i < 10; i++) {
			Payment p = i < top.size() ? top.get(i) : null;
			drawRow(g, i, p, x + 8, y + 28 + i * rowH, w - 16, rowH - 3);
		}
	}

	private void drawRow(GuiGraphics g, int index, Payment p, int x, int y, int w, int h) {
		int textY = y + (h - 9) / 2;
		int accent = DIM;
		int nameColor = 0xFFFFFFFF;
		int amountColor = 0xFFD8C27A;
		int rankX = x + 8;

		if (index < 3) {
			int top;
			int bottom;
			int border;
			switch (index) {
				case 0 -> {
					top = 0xFF5C4208;
					bottom = 0xFF2A1D04;
					border = 0xFFFFD35A;
				}
				case 1 -> {
					top = 0xFF4B515E;
					bottom = 0xFF1E222A;
					border = 0xFFDDE3EE;
				}
				default -> {
					top = 0xFF4E2C14;
					bottom = 0xFF230F06;
					border = 0xFFCD7F32;
				}
			}
			accent = border;
			nameColor = 0xFFFFF6CC;
			amountColor = border;
			Draw.glow(g, x, y, w, h, border, 2, index == 0 ? 0.55F : 0.3F);
			Draw.panel(g, x, y, w, h, top, bottom, border);
			if (index == 0) {
				float sweep = (System.currentTimeMillis() % 2400L) / 2400F;
				int sx = x + Math.round(sweep * (w + 40)) - 20;
				int left = Math.max(x + 1, sx);
				int right = Math.min(x + w - 1, sx + 10);
				if (right > left) {
					g.fill(left, y + 1, right, y + h - 1, 0x33FFFFFF);
				}
				Draw.crown(g, x + 8, y + (h - 10) / 2, 0xFFFFE27A);
				rankX = x + 28;
			}
		} else {
			Draw.panel(g, x, y, w, h, 0xFF0F1219, 0xFF0A0C12, 0xFF262B36);
		}

		Draw.text(g, this.font, "#" + (index + 1), rankX, textY, accent);
		int nameX = rankX + 28;
		if (p == null) {
			Draw.text(g, this.font, "-", nameX, textY, 0xFF4A4F5C);
			return;
		}
		int dateRight = x + w - 8;
		String dateText = Text.dateTime(p.timestampMs);
		Draw.textRight(g, this.font, dateText, dateRight, textY, DIM);
		Draw.textRight(g, this.font, Text.money(p.amount), dateRight - this.font.width(dateText) - 12, textY,
				amountColor);
		Draw.text(g, this.font, p.player, nameX, textY, nameColor);
	}

	private void drawRecent(GuiGraphics g, int x, int y, int w, int h) {
		Draw.panel(g, x, y, w, h, 0xE60B0D15, 0xE6060710, 0xFF3A2F12);
		Draw.text(g, this.font, "RECENT PAYMENTS", x + 12, y + 9, GOLD);
		List<Payment> recent = PaymentStore.get().recent(5);
		if (recent.isEmpty()) {
			Draw.textCenter(g, this.font, "No payments yet", x + w / 2, y + 60, DIM);
			return;
		}
		long now = System.currentTimeMillis();
		int rowH = Math.max(34, Math.min(44, (h - 34) / 5));
		for (int i = 0; i < recent.size(); i++) {
			Payment p = recent.get(i);
			int ry = y + 28 + i * rowH;
			int rw = w - 16;
			int rh = rowH - 6;
			float age = (now - p.timestampMs) / 1000F;
			float enter = Draw.clamp01(age / 0.45F);
			float ease = 1F - (1F - enter) * (1F - enter);
			int ox = x + 8 + Math.round((1F - ease) * rw * 0.6F);
			float a = Math.max(0.25F, ease);
			Tier tier = Tier.forAmount(p.amount);
			int accent = tier == null ? DIM : tier.color();

			Draw.panel(g, ox, ry, rw, rh, Draw.withAlpha(0xFF141826, a), Draw.withAlpha(0xFF0B0D14, a),
					Draw.withAlpha(accent, a));
			Draw.text(g, this.font, p.player, ox + 8, ry + 5, Draw.withAlpha(0xFFFFFFFF, a));
			Draw.text(g, this.font, Text.money(p.amount), ox + 8, ry + 16, Draw.withAlpha(accent, a));
			Draw.textRight(g, this.font, Text.dateTime(p.timestampMs), ox + rw - 8, ry + (rh - 9) / 2,
					Draw.withAlpha(DIM, a));
		}
	}
}
