package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.under.MothLead;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A moth comes to the light a player carries, or to the fruit it is fed, and flutters round it for as long as it is held out; a few together lead the way ({@link MothLead}). */
final class MothLight extends Goal {
    private final PathfinderMob moth;
    @Nullable private Player bearer;
    private final float phase, height;
    private double angle;
    private boolean leading;
    /** Where it last had room, while it leads: it may cut through a corner, and must not be left in one. */
    private Vec3 free = Vec3.ZERO;

    MothLight(PathfinderMob moth) {
        this.moth = moth;
        phase = moth.getRandom().nextFloat() * Mth.TWO_PI;
        height = moth.getRandom().nextFloat();
        setFlags(EnumSet.of(Flag.MOVE));
    }

    static boolean lit(ItemStack s) {
        return s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() >= MobLifeConfig.mothLightLevel();
    }

    /** Whether {@code p} holds a light, not only a moth's food. */
    private static boolean lights(Player p) {
        return lit(p.getMainHandItem()) || lit(p.getOffhandItem());
    }

    static boolean draws(Player p) {
        return !p.isSpectator() && p.isAlive() && (draws(p.getMainHandItem()) || draws(p.getOffhandItem()));
    }

    private static boolean draws(ItemStack s) {
        return lit(s) || s.is(ChorusMoth.FOOD);
    }

    private boolean busy() {
        return moth.hurtTime > 0 || io.github.rowena151.endoverhaul.family.Family.of(moth) instanceof io.github.rowena151.endoverhaul.family.Family f && f.busy() || moth instanceof ChorusMoth m && m.resting(); // a full one comes too, until it sees a wall for its cocoon
    }

    @Override
    public boolean canUse() {
        int r = MobLifeConfig.mothLightRange();
        if (r <= 0 || moth.getRandom().nextInt(reducedTickDelay(20)) != 0 || busy()) return false;
        bearer = moth.level().getNearestPlayer(moth.getX(), moth.getY(), moth.getZ(), r, e -> e instanceof Player p && draws(p));
        return bearer != null && moth.hasLineOfSight(bearer)
                && (bearer instanceof ServerPlayer p && lights(p) && MothLead.leadsTo(p) != null ? MothLead.joins(p)
                : moth.level().getEntitiesOfClass(ChorusMoth.class, bearer.getBoundingBox().inflate(4), m -> m != moth).size() < MobLifeConfig.mothLightCap());
    }

    @Override
    public boolean canContinueToUse() {
        double r = (MobLifeConfig.mothLightRange() + 4) * (leading ? 2 : 1); // whoever they lead may run ahead of them
        return bearer != null && draws(bearer) && bearer.level() == moth.level() && !busy() && moth.distanceToSqr(bearer) < r * r;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        angle = Math.atan2(moth.getZ() - bearer.getZ(), moth.getX() - bearer.getX());
    }

    @Override
    public void tick() {
        if (bearer == null) return;
        Vec3 ahead = moth instanceof ChorusMoth m && bearer instanceof ServerPlayer p && lights(p) ? MothLead.spot(p, m) : null;
        if (ahead != null) {
            if (!leading || moth.level().noCollision(moth)) free = moth.position();
            leading = true;
            MothLead.fly((ChorusMoth) moth, (ServerPlayer) bearer, ahead);
            return;
        }
        settle();
        // Round and round, in and out, so no two of them keep the same ring.
        float t = moth.tickCount * 0.05F + phase;
        angle += 0.07 + 0.03 * Mth.sin(t * 0.7F);
        double r = 1.6 + 0.7 * Mth.sin(t * 1.3F);
        // about the light, held out ahead of the bearer and below their eyes, so most of each round is in their sight
        Vec3 light = bearer.getEyePosition().add(Vec3.directionFromRotation(0, bearer.getYRot()).scale(1.6));
        Vec3 at = light.add(Math.cos(angle) * r, -0.9 + height * 0.9 + 0.35 * Mth.sin(t * 2.1F), Math.sin(angle) * r);
        moth.getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.3);
    }

    @Override
    public void stop() {
        settle();
        bearer = null;
    }

    /** Done leading: solid again, out of any rock it was passing through. */
    private void settle() {
        if (!leading) return;
        moth.noPhysics = leading = false;
        if (moth.isAlive() && !moth.level().noCollision(moth)) moth.setPos(free);
    }
}
