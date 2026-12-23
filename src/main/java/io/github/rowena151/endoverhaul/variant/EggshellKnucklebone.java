package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Eggshell Knucklebone (2026-12-23): the Knucklebone of the Wyrm Cradle, a pale crab on long legs in the half of a hatched Wyrm Egg.
 * Shut in it is one more egg, to the Wyrms as well: they come to circle it, and whoever strikes it has them to deal with. In every other way
 * it is a Knucklebone, and moves out for a better house; then it is nobody's egg any more.
 */
public class EggshellKnucklebone extends Knucklebone {
    public EggshellKnucklebone(EntityType<? extends Knucklebone> type, Level level) {
        super(type, level);
    }

    /** Still in its egg (the slot of a Knucklebone's knuckle). */
    public boolean inEgg() {
        return isAlive() && house() == House.KNUCKLE;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        setHouse(House.KNUCKLE);
        return out;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean egg = inEgg(), hit = super.hurt(source, amount);
        if (hit && egg && level() instanceof ServerLevel sl && source.getEntity() instanceof Player p) WyrmEggBlock.defend(sl, blockPosition(), p);
        return hit;
    }

    @Override
    protected BlockState dust() {
        return house() == House.KNUCKLE ? ModWyrms.WYRM_EGG.get().defaultBlockState() : super.dust();
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Voice.of(this, sound), volume, pitch);
    }
}
