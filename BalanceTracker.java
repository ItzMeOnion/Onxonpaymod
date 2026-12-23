package com.onxon.race1b.balance;

import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.data.PaymentStore;
import com.onxon.race1b.fx.Celebrations;

/**
 * Your balance. Set exactly from the reply to /bal, then increased by each payment received.
 * It is saved in the config, so it survives restarts. Nothing is estimated.
 */
public final class BalanceTracker {
	public static final long[] MILESTONES = {
			100_000_000L, 250_000_000L, 500_000_000L, 750_000_000L, 900_000_000L, 999_000_000L, 1_000_000_000L
	};

	private static final BalanceTracker INSTANCE = new BalanceTracker();
	private static final long BAL_REPLY_WINDOW_MS = 10_000L;

	private double shown = -1D;
	private long flashUntil;
	private long lastAnimateNs = System.nanoTime();
	private long balCheckUntil;

	private BalanceTracker() {
	}

	public static BalanceTracker get() {
		return INSTANCE;
	}

	/** The saved balance, or -1 when it has not been set yet. */
	public long balance() {
		return ModConfig.get().balance;
	}

	public boolean isAvailable() {
		return balance() >= 0L;
	}

	/** Called when the player sends /bal. The next dollar amount from the server becomes the balance. */
	public void armBalanceCheck() {
		balCheckUntil = System.currentTimeMillis() + BAL_REPLY_WINDOW_MS;
	}

	public boolean isArmed() {
		return System.currentTimeMillis() < balCheckUntil;
	}

	/** Sets the balance from the /bal reply. */
	public void setFromChat(long value) {
		balCheckUntil = 0L;
		apply(value);
	}

	/** Adds the exact amount of a received payment. Ignored until the balance has been set. */
	public void addPayment(long amount) {
		if (!isAvailable()) {
			return;
		}
		apply(balance() + amount);
	}

	private void apply(long value) {
		long old = balance();
		ModConfig config = ModConfig.get();
		config.balance = value;
		config.save();

		PaymentStore store = PaymentStore.get();
		if (old < 0L) {
			// First time the balance is set: mark milestones already passed without celebrating them.
			for (long m : MILESTONES) {
				if (value >= m && !store.milestoneReached(m)) {
					store.markMilestone(m);
				}
			}
			return;
		}
		if (value > old) {
			flashUntil = System.currentTimeMillis() + 700L;
			for (long m : MILESTONES) {
				if (old < m && value >= m && !store.milestoneReached(m)) {
					store.markMilestone(m);
					Celebrations.get().milestone(m);
				}
			}
		}
	}

	/** Smoothly animated value for display. */
	public double displayValue() {
		return shown < 0D ? 0D : shown;
	}

	/** 1 right after an increase, fading to 0 over about 0.7 seconds. */
	public float flash() {
		long left = flashUntil - System.currentTimeMillis();
		return left <= 0L ? 0F : Math.min(1F, left / 700F);
	}

	/** Call once per frame to ease the displayed number toward the saved balance. */
	public void animate() {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - lastAnimateNs) / 1_000_000_000F);
		lastAnimateNs = now;
		long target = balance();
		if (target < 0L) {
			shown = -1D;
			return;
		}
		if (shown < 0D) {
			shown = target;
			return;
		}
		shown += (target - shown) * Math.min(1D, dt * 6D);
		if (Math.abs(target - shown) < 0.5D) {
			shown = target;
		}
	}
}
