package com.onxon.race1b;

import com.mojang.blaze3d.platform.InputConstants;
import com.onxon.race1b.balance.BalanceTracker;
import com.onxon.race1b.config.ModConfig;
import com.onxon.race1b.data.PaymentStore;
import com.onxon.race1b.data.Stopwatch;
import com.onxon.race1b.fx.Celebrations;
import com.onxon.race1b.fx.Notifier;
import com.onxon.race1b.payments.PaymentDetector;
import com.onxon.race1b.ui.DashboardScreen;
import com.onxon.race1b.ui.StopwatchHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for Onxon's Race to 1B.
 * Everything runs on the client; no packets are sent and no server data is modified.
 */
public final class RaceTo1BMod implements ClientModInitializer {
	public static final String MOD_ID = "onxons_race_to_1b";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		PaymentStore.get().load();
		Stopwatch.get().load();
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Stopwatch.get().save());

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key." + MOD_ID + ".open",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_RSHIFT,
				category));

		// Celebrations and notifications stay visible during normal gameplay.
		HudElementRegistry.addLast(id("overlay"), (graphics, tickCounter) -> {
			Minecraft mc = Minecraft.getInstance();
			int w = mc.getWindow().getGuiScaledWidth();
			int h = mc.getWindow().getGuiScaledHeight();
			if (ModConfig.get().stopwatchHud) {
				StopwatchHud.draw(graphics, w - StopwatchHud.WIDTH - 6, 6);
			}
			Celebrations.get().render(graphics, w, h);
			Notifier.get().render(graphics, w, h);
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.consumeClick()) {
				if (mc.player != null && mc.screen == null) {
					mc.setScreen(new DashboardScreen());
				}
			}
		});

		ClientSendMessageEvents.COMMAND.register(command -> {
			String name = command.trim().replaceFirst("^/", "").trim();
			if (name.equalsIgnoreCase("bal")) {
				BalanceTracker.get().armBalanceCheck();
			}
		});

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				PaymentDetector.onGameMessage(message);
			}
		});

		LOGGER.info("Onxon's Race to 1B loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
