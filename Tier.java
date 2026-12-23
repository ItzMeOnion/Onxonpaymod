package com.onxon.race1b.model;

/** Payment size tiers. Ordinal order matches ModConfig.enabledTiers. */
public enum Tier {
	GOLD("GOLD PAYMENT", 100_000L, 0xFFFFD35A),
	GOLDEN_RUSH("GOLDEN RUSH", 500_000L, 0xFFFFB02E),
	DIAMOND("DIAMOND DROP", 1_000_000L, 0xFF7FE9FF),
	THUNDER("THUNDER PAYMENT", 5_000_000L, 0xFFFFF07A),
	TITAN("TITAN PAYMENT", 10_000_000L, 0xFF8EF3FF),
	LEGENDARY("LEGENDARY PAYMENT", 50_000_000L, 0xFFFF8A3D),
	MYTHIC("MYTHIC PAYMENT", 100_000_000L, 0xFFFF5FA2),
	MYTHICAL("MYTHICAL PAYMENT", 500_000_000L, 0xFFB98CFF),
	ONE_BILLION("ONE BILLION MILESTONE", 1_000_000_000L, 0xFFFFFFFF);

	private final String label;
	private final long threshold;
	private final int color;

	Tier(String label, long threshold, int color) {
		this.label = label;
		this.threshold = threshold;
		this.color = color;
	}

	/** Highest tier whose threshold the amount reaches, or null below the first tier. */
	public static Tier forAmount(long amount) {
		Tier best = null;
		for (Tier tier : values()) {
			if (amount >= tier.threshold) {
				best = tier;
			}
		}
		return best;
	}

	public String label() {
		return label;
	}

	public long threshold() {
		return threshold;
	}

	public int color() {
		return color;
	}
}
