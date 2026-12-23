package com.onxon.race1b.ui;

import com.onxon.race1b.RaceTo1BMod;
import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.payments.PaymentDetector;
import com.onxon.race1b.util.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Settings screen. Values are saved when the screen closes. */
public final class ConfigScreen extends Screen {
	private static final float[] DENSITIES = {0F, 0.5F, 1F, 1.5F, 2F};
	private static final float[] SPEEDS = {0.5F, 1F, 1.5F, 2F};
	private static final int[] DURATIONS = {2000, 4000, 6000, 8000};
	private static final long[] GOALS = {1_000_000_000L, 5_000_000_000L, 10_000_000_000L};
	private static final String[] POSITIONS = {"TOP_CENTER", "TOP_RIGHT", "BOTTOM_CENTER"};

	private final Screen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private EditBox titleBox;
	private EditBox subtitleBox;
	private EditBox paymentBox;

	private record Row(Button button, Supplier<String> label) {
	}

	public ConfigScreen(Screen parent) {
		super(Component.literal("Onxon's Race to 1B settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.clearWidgets();
		widgets.clear();
		rows.clear();
		ModConfig c = ModConfig.get();

		int left = this.width / 2 - 210;
		int right = this.width / 2 + 10;
		int step = 24;
		int colW = 200;

		titleBox = track(new EditBox(this.font, left, 46, 420, 18, Component.literal("Title")));
		titleBox.setMaxLength(60);
		titleBox.setValue(c.title);
		subtitleBox = track(new EditBox(this.font, left, 84, 420, 18, Component.literal("Subtitle")));
		subtitleBox.setMaxLength(90);
		subtitleBox.setValue(c.subtitle);

		int y = 112;
		row(left, y, colW, () -> "Snow density: " + Math.round(c.snowDensity * 100F) + "%",
				() -> c.snowDensity = nextFloat(DENSITIES, c.snowDensity));
		y += step;
		row(left, y, colW, () -> "Snow speed: " + Math.round(c.snowSpeed * 100F) + "%",
				() -> c.snowSpeed = nextFloat(SPEEDS, c.snowSpeed));
		y += step;
		row(left, y, colW, () -> "Notice: " + c.notificationPosition,
				() -> c.notificationPosition = nextString(POSITIONS, c.notificationPosition));
		y += step;
		row(left, y, colW, () -> "Notice time: " + c.notificationDurationMs / 1000 + "s",
				() -> c.notificationDurationMs = nextInt(DURATIONS, c.notificationDurationMs));
		y += step;
		row(left, y, colW, () -> "Goal: " + Text.money(c.goal),
				() -> c.goal = nextLong(GOALS, c.goal));
		y += step;
		toggle(left, y, colW, "Payment history", () -> c.paymentHistory, v -> c.paymentHistory = v);
		y += step;
		toggle(left, y, colW, "Balance display", () -> c.balanceDisplay, v -> c.balanceDisplay = v);
		y += step;
		toggle(left, y, colW, "Progress bar", () -> c.progressBar, v -> c.progressBar = v);
		y += step;
		toggle(left, y, colW, "Leaderboard", () -> c.leaderboard, v -> c.leaderboard = v);

		y = 112;
		toggle(right, y, colW, "Celebrations", () -> c.celebrations, v -> c.celebrations = v);
		y += step;
		toggle(right, y, colW, "Celebration sounds", () -> c.celebrationSounds, v -> c.celebrationSounds = v);
		y += step;
		toggle(right, y, colW, "Celebration particles", () -> c.celebrationParticles,
				v -> c.celebrationParticles = v);
		y += step;
		toggle(right, y, colW, "Screen effects", () -> c.screenEffects, v -> c.screenEffects = v);
		y += step;
		toggle(right, y, colW, "Chat detection", () -> c.chatDetection, v -> c.chatDetection = v);

		toggle(right, 112 + 5 * step, colW, "Stopwatch in game", () -> c.stopwatchHud, v -> c.stopwatchHud = v);

		int tierY = 112 + 6 * step + 10;
		for (int i = 0; i < 9; i++) {
			final int idx = i;
			toggle(right + (i % 3) * 68, tierY + (i / 3) * 24, 64, "T" + (i + 1),
					() -> c.enabledTiers[idx], v -> c.enabledTiers[idx] = v);
		}

		paymentBox = track(new EditBox(this.font, left, 360, 420, 18, Component.literal("Payment pattern")));
		paymentBox.setMaxLength(300);
		paymentBox.setValue(c.paymentPattern);

		track(Button.builder(Component.literal("Done"), b -> onClose())
				.bounds(this.width / 2 - 60, this.height - 28, 120, 20).build());
	}

	private <T extends AbstractWidget> T track(T widget) {
		addRenderableWidget(widget);
		widgets.add(widget);
		return widget;
	}

	private void row(int x, int y, int w, Supplier<String> label, Runnable action) {
		Button button = track(Button.builder(Component.literal(label.get()), b -> action.run())
				.bounds(x, y, w, 20).build());
		rows.add(new Row(button, label));
	}

	private void toggle(int x, int y, int w, String name, BooleanSupplier value, Consumer<Boolean> set) {
		row(x, y, w, () -> name + ": " + (value.getAsBoolean() ? "ON" : "OFF"),
				() -> set.accept(!value.getAsBoolean()));
	}

	private static float nextFloat(float[] values, float current) {
		int i = 0;
		for (int k = 0; k < values.length; k++) {
			if (Math.abs(values[k] - current) < 0.001F) {
				i = k;
				break;
			}
		}
		return values[(i + 1) % values.length];
	}

	private static int nextInt(int[] values, int current) {
		int i = 0;
		for (int k = 0; k < values.length; k++) {
			if (values[k] == current) {
				i = k;
				break;
			}
		}
		return values[(i + 1) % values.length];
	}

	private static long nextLong(long[] values, long current) {
		int i = 0;
		for (int k = 0; k < values.length; k++) {
			if (values[k] == current) {
				i = k;
				break;
			}
		}
		return values[(i + 1) % values.length];
	}

	private static String nextString(String[] values, String current) {
		int i = 0;
		for (int k = 0; k < values.length; k++) {
			if (values[k].equals(current)) {
				i = k;
				break;
			}
		}
		return values[(i + 1) % values.length];
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fillGradient(0, 0, this.width, this.height, 0xF2050610, 0xF20A0C16);
		Draw.textCenter(g, this.font, "CONFIGURATION", this.width / 2, 14, 0xFFFFD35A);
		Draw.text(g, this.font, "Main title", titleBox.getX(), titleBox.getY() - 11, 0xFFB7BCC8);
		Draw.text(g, this.font, "Subtitle", subtitleBox.getX(), subtitleBox.getY() - 11, 0xFFB7BCC8);
		Draw.text(g, this.font, "Payment chat pattern (groups: player, amount, suffix)",
				paymentBox.getX(), paymentBox.getY() - 11, 0xFFB7BCC8);

		int ly = paymentBox.getY() + 30;
		Draw.text(g, this.font, "Recent chat lines containing numbers (copy the payment line to set the pattern):",
				paymentBox.getX(), ly, 0xFFB7BCC8);
		ly += 11;
		for (String line : PaymentDetector.recentChat()) {
			Draw.text(g, this.font, this.font.plainSubstrByWidth(line, 420), paymentBox.getX(), ly, 0xFFD8C27A);
			ly += 11;
		}

		for (Row r : rows) {
			r.button().setMessage(Component.literal(r.label().get()));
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
		ModConfig c = ModConfig.get();
		String title = titleBox.getValue().trim();
		if (!title.isEmpty()) {
			c.title = title;
		}
		c.subtitle = subtitleBox.getValue().trim();
		c.paymentPattern = validPattern(paymentBox.getValue().trim(), c.paymentPattern);
		c.save();
		this.minecraft.setScreen(parent);
	}

	private static String validPattern(String candidate, String fallback) {
		if (candidate.isEmpty()) {
			return fallback;
		}
		try {
			Pattern.compile(candidate);
			return candidate;
		} catch (PatternSyntaxException e) {
			RaceTo1BMod.LOGGER.warn("Invalid pattern ignored: {}", e.getDescription());
			return fallback;
		}
	}
}
