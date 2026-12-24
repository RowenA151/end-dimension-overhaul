package io.github.rowena151.endfilm;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** A player on the client only: the traveler. Real player model, so the game poses its hands and Fresh Moves animates it. */
final class Stand extends RemotePlayer {
    private final PlayerSkin skin;

    Stand(ClientLevel level, String name, String called, ResourceLocation texture, boolean slim) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(("endfilm:" + name).getBytes()), called));
        skin = new PlayerSkin(texture, null, null, null, slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, true);
        getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F);
    }

    @Override
    public PlayerSkin getSkin() {
        return skin;
    }

    /** Wings open (it wears an Elytra), lying on the air. */
    void glide(boolean on) {
        setSharedFlag(7, on);
    }

    /** Swimming along, whatever its speed: a player on the client alone never starts by itself. */
    boolean swims;

    @Override
    public boolean isSwimming() {
        return swims || super.isSwimming();
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }
}
