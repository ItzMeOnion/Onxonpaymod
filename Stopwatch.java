package com.onxon.race1b.data;

import com.onxon.race1b.config.ModConfig;

import java.util.Locale;

/**
 * Manual stopwatch. Time only counts while it is running, and the total is saved in the config,
 * so it carries over between game sessions. Time while the game is closed is not counted.
 */
public final class Stopwatch {
	private static final Stopwatch INSTANCE = new Stopwatch();

	private long accumulatedMs;
	private boolean running;
	private long runStartedAt;

	private Stopwatch() {
	}

	public static Stopwatch get() {
		return INSTANCE;
	}

	public static String format(long ms) {
		long totalSeconds = Math.max(0L, ms) / 1000L;
		long hours = totalSeconds / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;
		return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
	}

	/** Restores the saved total. A stopwatch that was running resumes from that total. */
	public void load() {
		ModConfig config = ModConfig.get();
		accumulatedMs = Math.max(0L, config.stopwatchElapsedMs);
		running = config.stopwatchRunning;
		runStartedAt = System.currentTimeMillis();
	}

	public long elapsedMs() {
		return accumulatedMs + (running ? System.currentTimeMillis() - runStartedAt : 0L);
	}

	public boolean running() {
		return running;
	}

	public void toggle() {
		long now = System.currentTimeMillis();
		if (running) {
			accumulatedMs += now - runStartedAt;
			running = false;
		} else {
			runStartedAt = now;
			running = true;
		}
		save();
	}

	public void reset() {
		accumulatedMs = 0L;
		runStartedAt = System.currentTimeMillis();
		save();
	}

	/** Writes the current total and running state to the config. */
	public void save() {
		ModConfig config = ModConfig.get();
		config.stopwatchElapsedMs = elapsedMs();
		config.stopwatchRunning = running;
		config.save();
	}
}
