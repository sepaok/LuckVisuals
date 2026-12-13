package pl.sepaok.luckvisuals.fx;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/** Fałszywy gracz z własnym skinem i pełną fizyką po stronie klienta. */
public class GhostPlayer extends RemotePlayer {
    private static final PlayerSkin SKIN = new PlayerSkin(
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("luckvisuals", "entity/ghost"),
                    Identifier.fromNamespaceAndPath("luckvisuals", "textures/entity/ghost.png")),
            null, null, PlayerModelType.SLIM, true);

    public GhostPlayer(ClientLevel level, GameProfile profile) { super(level, profile); }

    @Override
    public PlayerSkin getSkin() { return SKIN; }

    /** Klient zwykle nie liczy fizyki zdalnych bytów – tu włączamy ją (grawitacja, kolizje, woda, tarcie). */
    @Override
    public boolean isEffectiveAi() { return true; }
}
