package dev.streammoney;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

final class Sounds {
    static void play(SoundEvent sound, float pitch, float loudness) {
        float volume = StreamMoney.config.volume / 100f * loudness;
        if (volume <= 0) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    static void coin(float pitch) { play(SoundEvents.EXPERIENCE_ORB_PICKUP, pitch, 0.8f); }

    static void bell(float pitch) { play(SoundEvents.NOTE_BLOCK_BELL.value(), pitch, 0.9f); }

    static void bid() {
        coin(1.2f);
        play(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, 1f);
    }

    static void tick(int secondsLeft) {
        play(SoundEvents.NOTE_BLOCK_HAT.value(), 1f + (10 - secondsLeft) * 0.08f, 1f);
    }

    static void levelUp() { play(SoundEvents.PLAYER_LEVELUP, 1f, 0.9f); }

    static void fanfare() { play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f); }

    static void boom() {
        play(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1f, 1f);
        play(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1f, 0.8f);
    }
}
