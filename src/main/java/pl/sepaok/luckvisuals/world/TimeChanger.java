package pl.sepaok.luckvisuals.world;

import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.module.Modules;

/** Własna pora dnia, tylko na twoim ekranie. Po wyłączeniu serwer sam przywraca swoją. */
public final class TimeChanger {
    private TimeChanger() {}

    public static final String[] PRESETS = {"Zachód", "Noc", "Dzień", "Wschód", "Własna"};
    private static final long[] TICKS = {12500, 18000, 6000, 23200};

    public static boolean on() { return Modules.TIME_CHANGER.on(); }

    public static long ticks() {
        int p = Modules.TIME_CHANGER.m("preset").index;
        if (p < TICKS.length) return TICKS[p];
        return Math.floorMod(Math.round((Modules.TIME_CHANGER.n("hour").value - 6) * 1000), 24000L);
    }

    public static void tick(Minecraft mc) {
        if (on() && mc.level != null) mc.level.setTimeFromServer(mc.level.getGameTime(), ticks(), false);
    }
}
