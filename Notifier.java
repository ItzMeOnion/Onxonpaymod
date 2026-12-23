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

/** Payment notification cards with slide-in and fade-out, placed where the config says. */
public final class Notifier {
	private static final Notifier INSTANCE = new Notifier();
	private static final int GOLD = 0xFFFFD35A;

	private final List<Note> notes = new ArrayList<>();

	private Notifier() {
	}

	public static Notifier get() {
		return INSTANCE;
	}

	public void push(Payment payment) {
		notes.add(new Note(payment, System.currentTimeMillis()));
		while (notes.size() > 4) {
			notes.remove(0);
		}
	}

	public void render(GuiGraphics g, int screenW, int screenH) {
		if (notes.isEmpty()) {
			return;
		}
		ModConfig config = ModConfig.get();
		long now = System.currentTimeMillis();
		long duration = Math.max(1000L, config.notificationDurationMs);
		notes.removeIf(n -> now - n.start > duration);

		Font font = Minecraft.getInstance().font;
		int bw = Math.min(300, screenW - 20);
		int bh = 52;
		String position = config.notificationPosition;
		float total = duration / 1000F;

		for (int i = 0; i < notes.size(); i++) {
			Note n = notes.get(i);
			float age = (now - n.start) / 1000F;
			float enter = Draw.clamp01(age / 0.35F);
			float ease = 1F - (1F - enter) * (1F - enter);
			float exit = Draw.clamp01((total - age) / 0.45F);
			float alpha = ease * exit;
			int slide = Math.round((1F - ease) * 40F);
			int stack = i * (bh + 6);

			int x;
			int y;
			if ("TOP_RIGHT".equals(position)) {
				x = screenW - bw - 10 + slide;
				y = 10 + stack;
			} else if ("BOTTOM_CENTER".equals(position)) {
				x = (screenW - bw) / 2;
				y = screenH - 96 - stack - slide;
			} else {
				x = (screenW - bw) / 2;
				y = 36 + stack - slide;
			}

			Tier tier = Tier.forAmount(n.payment.amount);
			int accent = tier == null ? GOLD : tier.color();
			Draw.glow(g, x, y, bw, bh, accent, 3, alpha);
			Draw.panel(g, x, y, bw, bh,
					Draw.withAlpha(0xFF0E0F16, alpha * 0.95F),
					Draw.withAlpha(0xFF1A1620, alpha * 0.95F),
					Draw.withAlpha(accent, alpha));
			Draw.textCenter(g, font, "NEW PAYMENT RECEIVED!", x + bw / 2, y + 6, Draw.withAlpha(GOLD, alpha));
			Draw.textCenter(g, font, n.payment.player, x + bw / 2, y + 18, Draw.withAlpha(0xFFFFFFFF, alpha));
			Draw.textCenter(g, font, "+" + Text.money(n.payment.amount), x + bw / 2, y + 30,
					Draw.withAlpha(accent, alpha));
			if (tier != null) {
				Draw.textRight(g, font, tier.label(), x + bw - 8, y + bh - 12, Draw.withAlpha(accent, alpha));
			}
		}
	}

	private static final class Note {
		final Payment payment;
		final long start;

		Note(Payment payment, long start) {
			this.payment = payment;
			this.start = start;
		}
	}
}
