package com.onxon.race1b.fx;

import com.onxon.race1b.model.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** UI sounds for celebrations. Louder and layered for higher tiers. */
public final class Sounds {
	private Sounds() {
	}

	public static void payment(Tier tier) {
		int i = tier.ordinal();
		if (i < 2) {
			play(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
		} else if (i < 5) {
			play(SoundEvents.PLAYER_LEVELUP, 1.0F);
		} else {
			play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
			play(SoundEvents.PLAYER_LEVELUP, 0.7F);
		}
		if (i >= 6) {
			play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6F);
		}
		if (i >= 8) {
			play(SoundEvents.PLAYER_LEVELUP, 0.5F);
		}
	}

	public static void milestone() {
		play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8F);
		play(SoundEvents.PLAYER_LEVELUP, 0.6F);
	}

	private static void play(SoundEvent event, float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch));
	}
}
