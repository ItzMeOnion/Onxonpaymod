package com.onxon.race1b.payments;

import com.onxon.race1b.balance.BalanceTracker;
import com.onxon.race1b.data.Payment;
import com.onxon.race1b.data.PaymentStore;
import com.onxon.race1b.fx.Celebrations;
import com.onxon.race1b.fx.Notifier;

/** Single entry point for a new payment, whether detected from chat or entered by hand. */
public final class PaymentRecorder {
	private PaymentRecorder() {
	}

	public static void record(String player, long amount) {
		Payment payment = new Payment(player, amount, System.currentTimeMillis());
		PaymentStore.get().add(payment);
		BalanceTracker.get().addPayment(amount);
		Celebrations.get().onPayment(payment);
		Notifier.get().push(payment);
	}
}
