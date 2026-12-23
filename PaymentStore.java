package com.onxon.race1b.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.onxon.race1b.RaceTo1BMod;
import com.onxon.race1b.config.ModConfig;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Payment history and reached milestones, persisted as JSON in the config directory. */
public final class PaymentStore {
	private static final PaymentStore INSTANCE = new PaymentStore();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private Data data = new Data();

	private static final class Data {
		List<Payment> payments = new ArrayList<>();
		List<Long> milestones = new ArrayList<>();
	}

	private PaymentStore() {
	}

	public static PaymentStore get() {
		return INSTANCE;
	}

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(RaceTo1BMod.MOD_ID + "_payments.json");
	}

	public void load() {
		Path path = file();
		if (!Files.exists(path)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			Data loaded = GSON.fromJson(reader, Data.class);
			if (loaded != null) {
				if (loaded.payments == null) {
					loaded.payments = new ArrayList<>();
				}
				if (loaded.milestones == null) {
					loaded.milestones = new ArrayList<>();
				}
				data = loaded;
			}
		} catch (IOException | JsonParseException e) {
			RaceTo1BMod.LOGGER.error("Could not read payment history", e);
		}
	}

	/** Every payment, newest first. */
	public List<Payment> all() {
		return recent(Integer.MAX_VALUE);
	}

	/** Removes one payment and saves the history. */
	public void remove(Payment payment) {
		data.payments.remove(payment);
		persist();
	}

	public void add(Payment payment) {
		data.payments.add(payment);
		persist();
	}

	public boolean milestoneReached(long milestone) {
		return data.milestones.contains(milestone);
	}

	public void markMilestone(long milestone) {
		if (!milestoneReached(milestone)) {
			data.milestones.add(milestone);
			persist();
		}
	}

	/** Largest payments first. */
	public List<Payment> top(int limit) {
		List<Payment> copy = new ArrayList<>(data.payments);
		copy.sort(Comparator.comparingLong((Payment p) -> p.amount).reversed());
		return new ArrayList<>(copy.subList(0, Math.min(limit, copy.size())));
	}

	/** Newest payments first. */
	public List<Payment> recent(int limit) {
		List<Payment> copy = new ArrayList<>(data.payments);
		copy.sort(Comparator.comparingLong((Payment p) -> p.timestampMs).reversed());
		return new ArrayList<>(copy.subList(0, Math.min(limit, copy.size())));
	}

	private void persist() {
		if (!ModConfig.get().paymentHistory) {
			return;
		}
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(data), StandardCharsets.UTF_8);
		} catch (IOException e) {
			RaceTo1BMod.LOGGER.error("Could not save payment history", e);
		}
	}
}
