package io.github.rowena151.endfilm;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;

/** Better Combat's blows on a player actor (-PwithFilmPacks), by its own classes looked up by name: the stage also runs without it, with the game's plain swing. */
final class Blows {
    private Blows() {}

    static boolean here() {
        return ModList.get().isLoaded("bettercombat");
    }

    /** {@code {"do": "wind", "by": actor, "move": name, "ticks": whole length, "lands": part of it before the blow lands}}. Client thread. */
    static void wind(JsonObject o) {
        if (!here()) return;
        Actor a = Director.cast.get(o.get("by").getAsString());
        if (a == null) return;
        String move = o.get("move").getAsString();
        try {
            Class<?> can = Class.forName("net.bettercombat.client.animation.PlayerAttackAnimatable"), hands = Class.forName("net.bettercombat.logic.AnimatedHand");
            Object hand = hands.getMethod("valueOf", String.class).invoke(null, move.startsWith("two") ? "TWO_HANDED" : move.startsWith("dual") ? "TWO_HANDED" : "MAIN_HAND");
            Entity e = a.entity;
            can.getMethod("playAttackAnimation", String.class, hands, float.class, float.class)
                    .invoke(e, "bettercombat:" + move, hand, o.get("ticks").getAsFloat(), o.get("lands").getAsFloat());
        } catch (ReflectiveOperationException x) {
            LogUtils.getLogger().error("FILM no blow {}", move, x);
        }
        if (Minecraft.getInstance().level != null && o.has("sound")) {
            var at = a.entity.position();
            Minecraft.getInstance().level.playLocalSound(at.x, at.y + 1, at.z, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.parse(o.get("sound").getAsString())),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1, false);
        }
    }
}
