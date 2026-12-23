package com.onxon.race1b.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.onxon.race1b.RaceTo1BMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** User settings, saved as JSON in the Fabric config directory. */
public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance = new ModConfig();

	/** Default for the payment chat pattern. Matches "NAME paid you $AMOUNT" anywhere in a server message. */
	static final String DEFAULT_PAYMENT_PATTERN =
			"(?<player>[A-Za-z0-9_]{3,16})[\\]})]? paid you \\$\\s*(?<amount>[\\d,.]+)(?<suffix>[kKmMbB])?";
	/** Patterns shipped in earlier builds. Saved configs still holding one are upgraded on load. */
	private static final String[] OLD_PAYMENT_PATTERNS = {
			"^(?<player>\\w{3,16}) paid you \\$?(?<amount>[\\d,.]+)(?<suffix>[kKmMbB])?",
			"(?<player>[A-Za-z0-9_]{3,16}) paid you \\$(?<amount>[\\d,.]+)(?<suffix>[kKmMbB])?"
	};

	// Text
	public String title = "ONXON'S RACE TO 1B";
	public String subtitle = "DONUTSMP • THE ROAD TO ONE BILLION";

	// Balance: set by /bal, increased by payments. -1 means not set yet.
	public long balance = -1L;

	// Goal and progress
	public long goal = 1_000_000_000L;
	public boolean progressBar = true;

	// Snow background
	public float snowDensity = 1.0F;
	public float snowSpeed = 1.0F;

	// Celebrations
	public boolean celebrations = true;
	public boolean celebrationSounds = true;
	public boolean celebrationParticles = true;
	public boolean screenEffects = true;
	/** Index matches Tier ordinal: 100k, 500k, 1M, 5M, 10M, 50M, 100M, 500M, 1B. */
	public boolean[] enabledTiers = defaultTiers();

	// Notifications
	public String notificationPosition = "TOP_CENTER";
	public int notificationDurationMs = 4000;

	// Panels and data
	public boolean balanceDisplay = true;
	public boolean leaderboard = true;
	public boolean paymentHistory = true;

	// Payment detection
	public boolean chatDetection = true;
	/** Regex with named groups: player, amount, and optionally suffix (k, m, b). */
	public String paymentPattern = DEFAULT_PAYMENT_PATTERN;

	// Stopwatch
	public boolean stopwatchHud = true;
	public long stopwatchElapsedMs = 0L;
	public boolean stopwatchRunning = false;

	public static ModConfig get() {
		return instance;
	}

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(RaceTo1BMod.MOD_ID + ".json");
	}

	public static void load() {
		Path path = file();
		if (!Files.exists(path)) {
			instance = new ModConfig();
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
			instance = loaded != null ? loaded : new ModConfig();
		} catch (IOException | JsonParseException e) {
			RaceTo1BMod.LOGGER.error("Could not read config, using defaults", e);
			instance = new ModConfig();
		}
		if (instance.enabledTiers == null || instance.enabledTiers.length != 9) {
			instance.enabledTiers = defaultTiers();
		}
		if (isOldPattern(instance.paymentPattern)) {
			instance.paymentPattern = DEFAULT_PAYMENT_PATTERN;
			instance.save();
		}
	}

	public void save() {
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			RaceTo1BMod.LOGGER.error("Could not save config", e);
		}
	}

	private static boolean isOldPattern(String pattern) {
		for (String old : OLD_PAYMENT_PATTERNS) {
			if (old.equals(pattern)) {
				return true;
			}
		}
		return false;
	}

	private static boolean[] defaultTiers() {
		return new boolean[]{true, true, true, true, true, true, true, true, true};
	}
}
