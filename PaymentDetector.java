package com.onxon.race1b.payments;

import com.onxon.race1b.RaceTo1BMod;
import com.onxon.race1b.balance.BalanceTracker;
import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.util.Text;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Reads server chat lines (system messages) for:
 * - the reply to /bal, which sets the balance, and
 * - "NAME paid you $AMOUNT" lines, which are recorded as payments.
 * Whispers and player-typed chat are ignored, because anyone can type text that looks like a payment.
 */
public final class PaymentDetector {
	private static final int MAX_RECENT = 4;
	/** The server's balance reply: "You have $ AMOUNT". */
	private static final Pattern BALANCE_LINE =
			Pattern.compile("You have \\$\\s*(?<amount>[\\d,.]+)(?<suffix>[kKmMbB])?");

	private static String patternSource = "";
	private static Pattern pattern;
	private static String lastMessage = "";
	private static long lastMessageAt;
	private static final List<String> recentChat = new ArrayList<>();

	private PaymentDetector() {
	}

	/** Recent server lines that contain a number, shown in Settings to help check the pattern. */
	public static List<String> recentChat() {
		return recentChat;
	}

	public static void onGameMessage(Component message) {
		String text = message.getString();
		if (isWhisper(text)) {
			return;
		}
		if (text.matches(".*\\d.*")) {
			recentChat.add(text);
			while (recentChat.size() > MAX_RECENT) {
				recentChat.remove(0);
			}
		}

		Matcher bm = BALANCE_LINE.matcher(text);
		if (bm.find()) {
			long value = Text.fromGroups(Text.group(bm, "amount"), Text.group(bm, "suffix"));
			if (value >= 0L) {
				BalanceTracker.get().setFromChat(value);
				return;
			}
		}

		ModConfig config = ModConfig.get();
		if (!config.chatDetection) {
			return;
		}
		long now = System.currentTimeMillis();
		if (text.equals(lastMessage) && now - lastMessageAt < 1500L) {
			return;
		}
		Pattern p = pattern(config.paymentPattern);
		if (p == null) {
			return;
		}
		Matcher m = p.matcher(text);
		if (!m.find()) {
			return;
		}
		String player = Text.group(m, "player");
		long amount = Text.fromGroups(Text.group(m, "amount"), Text.group(m, "suffix"));
		if (player == null || player.isBlank() || amount <= 0L) {
			return;
		}
		lastMessage = text;
		lastMessageAt = now;
		PaymentRecorder.record(player.trim(), amount);
	}

	/** Vanilla whisper formats: "[Name -> me] text" and "Name whispers to you: text". */
	static boolean isWhisper(String text) {
		String t = text.toLowerCase(Locale.ROOT);
		return t.contains("whisper") || t.contains("-> me") || t.contains("-> you") || t.contains("to you:");
	}

	private static Pattern pattern(String source) {
		if (!source.equals(patternSource)) {
			patternSource = source;
			try {
				pattern = Pattern.compile(source);
			} catch (PatternSyntaxException e) {
				RaceTo1BMod.LOGGER.warn("Invalid payment pattern, chat detection paused: {}", e.getDescription());
				pattern = null;
			}
		}
		return pattern;
	}
}
