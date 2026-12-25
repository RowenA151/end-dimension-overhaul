package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a wild End Brewer does all day (2026-12-24; it held one potion for good and stood about): it goes to something that
 * grows, picks at it, brews what it picked, carries that about for a while, drinks it and starts over. Nothing is taken
 * from the plant. One whose brew a player takes brews nothing for {@code brewer.wildBrewRest} ticks, so none is a farm.
 */
final class WildBrew extends Goal {
    /** What it picks at. */
    static final TagKey<Block> PICKS = TagKey.create(Registries.BLOCK, EndOverhaul.id("brewer_picks"));
    private static final int REACH = 7, WALK = 360, PICK = 44, DRINK = 44, SWALLOW = 11, UP = 24;

    private final EndBrewer me;
    /** The plant it goes to; null while it drinks. */
    @Nullable private BlockPos plant;
    /** Ticks it has been on its way, and at it. */
    private int walked, at;
    private boolean done, asked;

    WildBrew(EndBrewer me) {
        this.me = me;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean fit() {
        return me.brewsWild() && me.hurtTime == 0 && me.state() != EndBrewer.BREWING;
    }

    @Override
    public boolean canUse() {
        if (asked) {
            asked = false;
            return fit() && find();
        }
        int every = EndOverhaulConfig.brewerWildBrewInterval();
        return every > 0 && me.getRandom().nextInt(reducedTickDelay(every)) == 0 && me.onGround() && fit() && find();
    }

    /** As soon as it is asked again, for tests and films; false if it can't. */
    boolean now() {
        return asked = fit() && find();
    }

    private boolean find() {
        plant = null;
        if (me.state() == EndBrewer.READY) return true;
        Optional<BlockPos> near = BlockPos.findClosestMatch(me.blockPosition(), REACH, 2, p -> me.level().getBlockState(p).is(PICKS) && me.level().getBlockState(p.above()).getCollisionShape(me.level(), p.above()).isEmpty());
        near.ifPresent(p -> plant = p.immutable());
        return plant != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && fit() && walked < WALK;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        walked = at = 0;
        done = false;
        me.getNavigation().stop();
    }

    @Override
    public void stop() {
        me.getNavigation().stop();
        plant = null;
    }

    @Override
    public void tick() {
        if (done || !(me.level() instanceof ServerLevel level)) return;
        if (plant == null) {
            drink(level);
            return;
        }
        Vec3 to = Vec3.atCenterOf(plant);
        me.getLookControl().setLookAt(to.x, to.y, to.z);
        if (at == 0 && me.position().distanceToSqr(to.x, me.getY(), to.z) > 1.7 * 1.7) {
            walked++;
            if (me.getNavigation().isDone() && !me.getNavigation().moveTo(to.x, to.y, to.z, 0.7)) done = true;
            return;
        }
        me.getNavigation().stop();
        BlockState what = level.getBlockState(plant);
        if (!what.is(PICKS)) {
            done = true;
            return;
        }
        if (at++ == 0) me.playAction("pick_plant");
        if (at == 11 || at == 18 || at == 27) { // its three tugs
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, what), to.x, to.y + 0.2, to.z, at == 27 ? 12 : 5, 0.2, 0.15, 0.2, 0.05);
            level.playSound(null, plant, what.getSoundType(level, plant, me).getHitSound(), SoundSource.NEUTRAL, 0.4F, 1.3F);
        }
        if (at < PICK) return;
        me.brewWild();
        done = true;
    }

    private void drink(ServerLevel level) {
        if (at++ == 0) me.playAction("drink_up");
        if (at == SWALLOW) level.playSound(null, me.blockPosition(), ModSounds.END_BREWER_DRINK.get(), SoundSource.NEUTRAL, 1.0F, 0.9F);
        if (at > UP && at % 3 == 0)
            level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | me.liquidColor()), me.getX(), me.getY() + me.getBbHeight(), me.getZ(), 2, 0.2, 0.1, 0.2, 1.0);
        if (at < DRINK) return;
        me.drinkWild();
        done = true;
    }
}
