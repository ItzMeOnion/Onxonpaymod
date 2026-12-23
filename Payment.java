package com.onxon.race1b.data;

/** One received payment. Public fields so Gson can serialise it. */
public final class Payment {
	public String player = "Unknown";
	public long amount;
	public long timestampMs;

	public Payment() {
	}

	public Payment(String player, long amount, long timestampMs) {
		this.player = player;
		this.amount = amount;
		this.timestampMs = timestampMs;
	}
}
