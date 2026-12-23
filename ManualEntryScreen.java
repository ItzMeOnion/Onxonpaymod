package com.onxon.race1b.ui;

import com.onxon.race1b.payments.PaymentRecorder;
import com.onxon.race1b.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Manual fallback for logging a payment when chat detection cannot see it. */
public final class ManualEntryScreen extends Screen {
	private final Screen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private EditBox playerBox;
	private EditBox amountBox;
	private String error = "";

	public ManualEntryScreen(Screen parent) {
		super(Component.literal("Log a payment"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.clearWidgets();
		widgets.clear();
		int x = this.width / 2 - 120;
		int y = this.height / 2;
		playerBox = track(new EditBox(this.font, x, y - 14, 240, 20, Component.literal("Player")));
		playerBox.setMaxLength(32);
		amountBox = track(new EditBox(this.font, x, y + 26, 240, 20, Component.literal("Amount")));
		amountBox.setMaxLength(20);
		track(Button.builder(Component.literal("Add payment"), b -> submit())
				.bounds(x, y + 56, 116, 20).build());
		track(Button.builder(Component.literal("Cancel"), b -> onClose())
				.bounds(x + 124, y + 56, 116, 20).build());
	}

	private <T extends AbstractWidget> T track(T widget) {
		addRenderableWidget(widget);
		widgets.add(widget);
		return widget;
	}

	private void submit() {
		String name = playerBox.getValue().trim();
		long amount = Text.parse(amountBox.getValue());
		if (name.isEmpty()) {
			error = "Enter the player's name.";
			return;
		}
		if (amount <= 0L) {
			error = "Enter an amount like 250000, 5m or 1.2b.";
			return;
		}
		PaymentRecorder.record(name, amount);
		this.minecraft.setScreen(parent);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fillGradient(0, 0, this.width, this.height, 0xD0050610, 0xD00A0C16);
		int px = this.width / 2 - 150;
		int py = this.height / 2 - 70;
		int pw = 300;
		int ph = 170;
		Draw.glow(g, px, py, pw, ph, 0xFFFFB02E, 3, 0.5F);
		Draw.panel(g, px, py, pw, ph, 0xF0100D08, 0xF0060504, 0xFFB8860B);
		Draw.textCenter(g, this.font, "LOG A PAYMENT", this.width / 2, py + 12, 0xFFFFD35A);
		Draw.text(g, this.font, "Player name", playerBox.getX(), playerBox.getY() - 11, 0xFFB7BCC8);
		Draw.text(g, this.font, "Amount (250000, 5m, 1.2b)", amountBox.getX(), amountBox.getY() - 11, 0xFFB7BCC8);
		if (!error.isEmpty()) {
			Draw.textCenter(g, this.font, error, this.width / 2, this.height / 2 + 84, 0xFFFF6B6B);
		}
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
