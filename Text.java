package com.onxon.race1b.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Money formatting, amount parsing and small regex helpers. */
public final class Text {
	private static final Pattern AMOUNT = Pattern.compile("^\\$?\\s*(\\d[\\d,_]*(?:\\.\\d+)?)\\s*([kKmMbB])?$");
	private static final DateTimeFormatter DATE_TIME =
			DateTimeFormatter.ofPattern("MM/dd HH:mm", Locale.US).withZone(ZoneId.systemDefault());

	private Text() {
	}

	/** Formats with commas, for example $847,392,615. */
	public static String money(long value) {
		return String.format(Locale.US, "$%,d", value);
	}

	/** Parses user input such as 250000, $1,500, 5m or 1.2b. Returns -1 when invalid. */
	public static long parse(String text) {
		if (text == null) {
			return -1L;
		}
		Matcher m = AMOUNT.matcher(text.trim());
		return m.matches() ? fromGroups(m.group(1), m.group(2)) : -1L;
	}

	/** Converts a captured number and optional k/m/b suffix into whole dollars. Returns -1 when invalid. */
	public static long fromGroups(String number, String suffix) {
		if (number == null) {
			return -1L;
		}
		try {
			BigDecimal value = new BigDecimal(number.replaceAll("[,_]", ""));
			if (suffix != null && !suffix.isEmpty()) {
				value = value.multiply(BigDecimal.valueOf(multiplier(suffix.charAt(0))));
			}
			return value.setScale(0, RoundingMode.HALF_UP).longValueExact();
		} catch (ArithmeticException | NumberFormatException e) {
			return -1L;
		}
	}

	private static long multiplier(char c) {
		switch (Character.toLowerCase(c)) {
			case 'k':
				return 1_000L;
			case 'm':
				return 1_000_000L;
			case 'b':
				return 1_000_000_000L;
			default:
				return 1L;
		}
	}

	/** Returns a named group, or null if the pattern does not define it. */
	public static String group(Matcher m, String name) {
		try {
			return m.group(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	public static String dateTime(long epochMs) {
		return DATE_TIME.format(Instant.ofEpochMilli(epochMs));
	}
}
