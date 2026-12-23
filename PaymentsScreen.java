package com.onxon.race1b.ui;

import com.onxon.race1b.data.Payment;
import com.onxon.race1b.data.PaymentStore;
import com.onxon.race1b.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Lists every recorded payment so one can be removed. Removal needs a second click to confirm. */
public final class PaymentsScreen extends Screen {
	private static final int PER_PAGE = 8;
	private static final int ROW_H = 26;
	private static final int MAX_LIST_W = 520;

	private final Screen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private int page;
	private Payment armed;

	public PaymentsScreen(Screen parent) {
		super(Component.literal("Manage payments"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		build();
	}

	private int listWidth() {
		return Math.min(MAX_LIST_W, this.width - 60);
	}

	private int listX() {
		return this.width / 2 - listWidth() / 2;
	}

	private void build() {
		this.clearWidgets();
		widgets.clear();

		List<Payment> all = PaymentStore.get().all();
		int pages = pageCount(all.size());
		if (page >= pages) {
			page = pages - 1;
		}
		if (page < 0) {
			page = 0;
		}

		int x = listX();
		int lw = listWidth();
		int from = page * PER_PAGE;
		int to = Math.min(all.size(), from + PER_PAGE);
		for (int i = from; i < to; i++) {
			Payment p = all.get(i);
			int y = 60 + (i - from) * ROW_H;
			String label = p == armed ? "Sure?" : "Remove";
			widgets.add(addRenderableWidget(Button.builder(Component.literal(label), b -> onRemove(p))
					.bounds(x + lw - 104, y, 100, 20).build()));
		}

		int navY = this.height - 40;
		widgets.add(addRenderableWidget(Button.builder(Component.literal("< Prev"), b -> {
			if (page > 0) {
				page--;
				build();
			}
		}).bounds(x, navY, 100, 20).build()));
		widgets.add(addRenderableWidget(Button.builder(Component.literal("Next >"), b -> {
			if (page < pageCount(PaymentStore.get().all().size()) - 1) {
				page++;
				build();
			}
		}).bounds(x + lw - 100, navY, 100, 20).build()));
		widgets.add(addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
				.bounds(this.width / 2 - 50, navY + 24, 100, 20).build()));
	}

	private void onRemove(Payment p) {
		if (p != armed) {
			armed = p;
			build();
			return;
		}
		PaymentStore.get().remove(p);
		armed = null;
		build();
	}

	private static int pageCount(int total) {
		return Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fillGradient(0, 0, this.width, this.height, 0xF2050610, 0xF20A0C16);
		int x = listX();
		int lw = listWidth();
		int ph = Math.max(200, this.height - 90);
		Draw.glow(g, x - 12, 36, lw + 24, ph, 0xFFFFB02E, 2, 0.4F);
		Draw.panel(g, x - 12, 36, lw + 24, ph, 0xE60B0D15, 0xE6060710, 0xFF3A2F12);
		Draw.textCenter(g, this.font, "MANAGE PAYMENTS", this.width / 2, 16, 0xFFFFD35A);
		Draw.text(g, this.font, "Player", x + 12, 44, 0xFF8A8F9C);
		Draw.text(g, this.font, "Amount", x + (int) (lw * 0.42F), 44, 0xFF8A8F9C);
		Draw.text(g, this.font, "Received", x + (int) (lw * 0.66F), 44, 0xFF8A8F9C);

		List<Payment> all = PaymentStore.get().all();
		if (all.isEmpty()) {
			Draw.textCenter(g, this.font, "No payments recorded.", this.width / 2, 70, 0xFF8A8F9C);
		}
		int from = page * PER_PAGE;
		int to = Math.min(all.size(), from + PER_PAGE);
		for (int i = from; i < to; i++) {
			Payment p = all.get(i);
			int y = 60 + (i - from) * ROW_H + 6;
			Draw.text(g, this.font, p.player, x + 12, y, 0xFFFFFFFF);
			Draw.text(g, this.font, Text.money(p.amount), x + (int) (lw * 0.42F), y, 0xFFD8C27A);
			Draw.text(g, this.font, Text.dateTime(p.timestampMs), x + (int) (lw * 0.66F), y, 0xFF8A8F9C);
		}

		Draw.textCenter(g, this.font, "Page " + (page + 1) + " of " + pageCount(all.size()),
				this.width / 2, this.height - 34, 0xFF8A8F9C);
		for (AbstractWidget w : widgets) {
			w.render(g, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}
}
