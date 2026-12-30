package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class Sfx {
    private Sfx() {}

    /** Kolejność zgodna z opcją "Dźwięk" w Hit Sounds. */
    private static final Object[] HIT = {
            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.NOTE_BLOCK_PLING, SoundEvents.NOTE_BLOCK_BELL,
            SoundEvents.UI_BUTTON_CLICK, SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.ARROW_HIT_PLAYER,
            own("skeet"), own("bubble"), own("coin"), own("crystal"), own("punch"),
            own("laser"), own("wood"), own("pop"), own("metal"), own("drop")
    };

    /** Własne dźwięki moda (assets/luckvisuals/sounds.json). */
    private static SoundEvent own(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("luckvisuals", "hit." + name));
    }

    @SuppressWarnings("unchecked")
    private static SoundEvent se(Object o) {
        return o instanceof SoundEvent s ? s : ((Holder<SoundEvent>) o).value();
    }

    public static void play(Object sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(se(sound), pitch, volume));
    }

    public static Object hitSound(int index) { return HIT[Math.floorMod(index, HIT.length)]; }
}
