package pl.sepaok.luckvisuals.net;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.UUID;

/** Koniczynka przy nicku graczy, którzy mają ten mod. */
public final class Badge {
    private Badge() {}

    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("luckvisuals", "badge"));

    /** Nick z koniczynką albo bez zmian, gdy gracz nie ma moda. */
    public static Component decorate(UUID id, Component name) {
        if (name == null || !Modules.BADGE.on()) return name;
        Minecraft mc = Minecraft.getInstance();
        boolean own = mc.player != null && mc.player.getUUID().equals(id);
        if (!own && !Sync.hasMod(id)) return name;
        MutableComponent icon = Component.literal("\uE0C1 ").withStyle(s -> s.withFont(FONT).withColor(0xFFFFFF));
        return Component.empty().append(icon).append(name);
    }
}
