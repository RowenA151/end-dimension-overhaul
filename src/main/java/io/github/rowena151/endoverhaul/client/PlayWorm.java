package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scene {@code voidworm}, with {@code -PwithAlexsMobs}: a Mysterious Worm thrown into the tear
 * sea by a player on a living domain's land, and the Void Worm that comes fought with bow and sword until it is dead and its
 * drops are picked up. A WORM line a second says where its heads are, how hurt they are, how many segments follow and whom they are after.
 */
final class PlayWorm {
    private PlayWorm() {}

    private static volatile boolean on;
    private static BlockPos sea;
    private static ItemEntity bait;
    private static int ticks, killed;
    private static float dragonHealth;

    static void reset() {
        on = false;
        sea = null;
        ticks = killed = 0;
        dragonHealth = -1;
    }

    static boolean on() {
        return on;
    }

    static void place(double x, double z) {
        if (!AlexsMobsCompat.loaded()) {
            EndOverhaul.LOGGER.warn("PLAY no Alex's Mobs here: add -PwithAlexsMobs");
            return;
        }
        PlayTour.stand(x, z);
        PlayTour.home = PlayTour.player().position();
        sea = openSea(PlayTour.end, PlayTour.player().blockPosition());
        on = true;
    }

    /** The open tears nearest {@code from}, straight down from the islands' height. */
    private static BlockPos openSea(ServerLevel level, BlockPos from) {
        for (int r = 8; r < 160; r += 8)
            for (int k = 0; k < 16; k++) {
                BlockPos at = new BlockPos(from.getX() + (int) (Math.cos(k * Math.PI / 8) * r), VoidTearsBlock.SEA_LEVEL - 1, from.getZ() + (int) (Math.sin(k * Math.PI / 8) * r));
                level.getChunk(at);
                boolean open = level.getBlockState(at).getBlock() instanceof VoidTearsBlock;
                for (int y = at.getY() + 1; open && y < from.getY(); y += 1) open = level.isEmptyBlock(at.atY(y));
                if (open) return at.atY(from.getY());
            }
        EndOverhaul.LOGGER.warn("PLAY no open tears near {}", from);
        return null;
    }

    private static boolean worm(Entity e, boolean head) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
        return AlexsMobsCompat.isTheirs(e.getType()) && id.equals(head ? "void_worm" : "void_worm_part");
    }

    static void serverTick() {
        if (!on || sea == null || PlayTour.bot != PlayTour.Bot.USES) return;
        ServerPlayer p = PlayTour.player();
        ServerLevel end = PlayTour.end;
        if (ticks++ == 0) {
            bait = new ItemEntity(end, sea.getX() + 0.5, sea.getY(), sea.getZ() + 0.5, new ItemStack(BuiltInRegistries.ITEM.get(AlexsMobsCompat.id("mysterious_worm"))));
            bait.setThrower(p);
            end.addFreshEntity(bait);
            PlayTour.note("BAIT", "a Mysterious Worm over the tears at " + sea.toShortString() + ", the player at " + p.blockPosition().toShortString());
        }
        if (ticks % 20 != 0) return;
        List<LivingEntity> heads = new ArrayList<>();
        int parts = 0;
        for (Entity e : end.getAllEntities()) {
            if (worm(e, true)) heads.add((LivingEntity) e);
            if (worm(e, false)) parts++;
            if (e instanceof ClusterDragon d && d.distanceTo(p) < 400) {
                if (dragonHealth >= 0 && d.getHealth() < dragonHealth) PlayTour.note("DRAGONHURT", dragonHealth + " to " + d.getHealth() + " by " + d.getLastDamageSource());
                dragonHealth = d.getHealth();
            }
        }
        StringBuilder b = new StringBuilder(heads.size() + " heads, " + parts + " parts;");
        for (LivingEntity w : heads) {
            LivingEntity t = ((Mob) w).getTarget();
            b.append(String.format(" [%.0f of %.0f at %.0f %.0f %.0f, %.0f from the player, after %s]", w.getHealth(), w.getMaxHealth(), w.getX(), w.getY(), w.getZ(), w.distanceTo(p),
                    t == null ? "nobody" : BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).getPath()));
        }
        if (heads.isEmpty() && ticks < 600) b.append(" the bait at ").append(bait.position()).append(' ').append(bait.isRemoved() ? "gone: " + bait.getRemovalReason() : end.getBlockState(bait.blockPosition()).toString());
        PlayTour.note("WORM", b + String.format(" player %.0f at %s", p.getHealth(), p.blockPosition().toShortString()));
        if (killed == 0 && ticks > 600 && heads.isEmpty()) {
            killed = ticks;
            for (Entity e : end.getAllEntities())
                if (e instanceof ItemEntity i && AlexsMobsCompat.id("").getNamespace().equals(BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getNamespace()))
                    PlayTour.note("DROP", i.getItem() + " at " + i.blockPosition().toShortString() + (end.isEmptyBlock(i.blockPosition()) ? "" : " in " + end.getBlockState(i.blockPosition())));
        }
    }

    /** The bow at the nearest piece of it in sight, the sword at one in reach, and always moving. */
    static void tick(Minecraft mc, LocalPlayer me) {
        Entity mark = null;
        for (Entity e : mc.level.entitiesForRendering())
            if ((worm(e, true) || worm(e, false)) && e.isAlive() && e.distanceTo(me) < 70 && (mark == null || rank(me, e) < rank(me, mark)) && me.hasLineOfSight(e)) mark = e;
        if (mark != null && mark.distanceTo(me) < 3.5 + mark.getBbWidth() / 2) {
            PlayTour.swing(mc, me, mark);
            return;
        }
        if (mark != null) {
            Vec3 at = mark.getBoundingBox().getCenter();
            PlayTour.shootAt(mc, me, at.add(mark.position().subtract(mark.xo, mark.yo, mark.zo).scale(at.distanceTo(me.getEyePosition()) / 2.7)));
        } else mc.options.keyUse.setDown(false);
        Vec3 home = PlayTour.home;
        float yaw = home != null && me.position().distanceTo(home) > 12 ? PlayTour.yawTo(me, home) : Mth.wrapDegrees(me.tickCount * 2F);
        PlayTour.walk(mc, me, yaw);
        if (mark == null) PlayTour.aim(me, yaw, 0, 0.15F);
    }

    /** The head before the body, else the nearest. */
    private static double rank(LocalPlayer me, Entity e) {
        return e.distanceTo(me) + (worm(e, true) ? 0 : 25);
    }
}
