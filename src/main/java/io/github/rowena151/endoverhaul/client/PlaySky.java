package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scenes {@code fightveilwing}, {@code fightwyrms} and {@code fightelder}: one of the sky's dragonkind
 * shot at from an island up there until one of the two is dead. A SKYFOE line says what it is doing whenever that changes, how hurt both are and where they stand.
 */
final class PlaySky {
    private PlaySky() {}

    private static volatile boolean on;
    private static Mob[] foes = {};
    private static String last = "";
    private static float health;
    private static int ticks;

    static void reset() {
        on = false;
        foes = new Mob[0];
        last = "";
        health = -1;
        ticks = 0;
    }

    static boolean on() {
        return on;
    }

    static void place(String scene) {
        PlayTour.biome(scene.equals("fightwyrms") ? "wyrm_cradle" : "starward_shoals");
        PlayTour.home = PlayTour.player().position();
        on = true;
        foes = switch (scene) {
            case "fightwyrms" -> new Mob[] {ModWyrms.WYRM.get().create(PlayTour.end), ModWyrms.WYRM.get().create(PlayTour.end)};
            case "fightelder" -> new Mob[] {ModElderWyrms.ELDER_WYRM.get().create(PlayTour.end), ModWyrms.WYRM.get().create(PlayTour.end), ModWyrms.WYRM.get().create(PlayTour.end)};
            default -> new Mob[] {ModSkyLife.SKY_DRAGON.get().create(PlayTour.end)};
        };
    }

    static void serverTick() {
        if (!on || PlayTour.bot != PlayTour.Bot.USES) return;
        ServerPlayer p = PlayTour.player();
        ServerLevel end = PlayTour.end;
        if (ticks++ == 0)
            for (int i = 0; i < foes.length; i++) {
                foes[i].moveTo(PlayTour.home.x + 18 + i * 5, PlayTour.home.y + 14, PlayTour.home.z + 10, 180, 0);
                foes[i].setPersistenceRequired();
                end.addFreshEntity(foes[i]);
            }
        StringBuilder b = new StringBuilder();
        float left = 0;
        for (Mob m : foes) {
            left += Math.max(0, m.getHealth());
            b.append(m instanceof SkyDragon d ? "mode " + d.mode() : m instanceof ElderWyrm ? "elder" : "wyrm").append(m.isAlive() ? "" : " dead").append(m.getTarget() == null ? "; " : " after one; ");
        }
        if (b.toString().equals(last) && left == health && ticks % 100 != 0) return;
        last = b.toString();
        health = left;
        for (Mob m : foes) b.append(String.format("[%.0f of %.0f, %.0f off, %+.0f up] ", m.getHealth(), m.getMaxHealth(), m.distanceTo(p), m.getY() - p.getY()));
        PlayTour.note("SKYFOE", b + String.format("player %.1f at %.0f %.0f %.0f", p.getHealth(), p.getX(), p.getY(), p.getZ()));
        if (left == 0)
            for (ItemEntity i : end.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(48))) PlayTour.note("DROP", i.getItem() + " " + (int) i.distanceTo(p) + " off");
    }

    private static boolean foe(Entity e) {
        for (Mob m : foes) if (m != null && m.getType() == e.getType()) return e.isAlive();
        return false;
    }

    /** The bow at the nearest in sight, the sword at one in reach, and always on the move, as far as the island goes. */
    static void tick(Minecraft mc, LocalPlayer me) {
        Entity mark = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (foe(e) && !(e instanceof Player) && e.distanceTo(me) < 70 && (mark == null || e.distanceTo(me) < mark.distanceTo(me)) && me.hasLineOfSight(e)) mark = e;
        if (mark != null && mark.distanceTo(me) < 3 + mark.getBbWidth() / 2) {
            mc.options.keyUse.setDown(false);
            PlayTour.swing(mc, me, mark);
            return;
        }
        if (mark != null) {
            Vec3 at = mark.getBoundingBox().getCenter();
            PlayTour.shootAt(mc, me, at.add(mark.position().subtract(mark.xo, mark.yo, mark.zo).scale(at.distanceTo(me.getEyePosition()) / 2.7)));
        } else mc.options.keyUse.setDown(false);
        Vec3 home = PlayTour.home;
        float yaw = home != null && me.position().distanceTo(home) > 6 ? PlayTour.yawTo(me, home) : Mth.wrapDegrees(me.tickCount * 2F);
        PlayTour.walk(mc, me, yaw);
        if (mark == null) PlayTour.aim(me, yaw, -20, 0.15F);
    }
}
