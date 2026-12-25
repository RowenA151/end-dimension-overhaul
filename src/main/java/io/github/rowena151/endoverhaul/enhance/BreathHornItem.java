package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * The Breath Horn (Rowen, 2026-12-23): a goat's horn that holds a dragon's breath. While it is blown the breath rolls out of
 * it, through armor, and pushes back whatever it meets; everything for a long way round hears it. A bottle of Dragon's
 * Breath fills it, taken from the inventory as an arrow is.
 */
public class BreathHornItem extends TooltipItem {
    /** Ticks its sound lasts before it is heard again. */
    private static final int BLOW_TICKS = 60;

    public BreathHornItem(Properties props) {
        super(props);
    }

    public static int breaths(ItemStack horn) {
        return horn.getOrDefault(ModEnhance.BREATHS.get(), 0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack horn = p.getItemInHand(hand);
        if (breaths(horn) <= 0 && !p.getAbilities().instabuild && !fill(p, horn)) {
            if (!level.isClientSide) level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.BREATH_HORN_EMPTY.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            p.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.fail(horn);
        }
        p.startUsingItem(hand);
        p.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(horn);
    }

    /** A bottle of Dragon's Breath from {@code p}'s inventory into the horn; the bottle is theirs again. */
    private static boolean fill(Player p, ItemStack horn) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(Items.DRAGON_BREATH)) continue;
            if (!p.level().isClientSide) {
                s.shrink(1);
                horn.set(ModEnhance.BREATHS.get(), EnhanceConfig.HORN_BREATHS.i());
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!p.getInventory().add(bottle)) p.drop(bottle, false);
            }
            return true;
        }
        return false;
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack horn, int left) {
        if (!(level instanceof ServerLevel sl)) return;
        int blown = getUseDuration(horn, who) - left;
        if (blown % BLOW_TICKS == 0) {
            sl.playSound(null, who.getX(), who.getY(), who.getZ(), ModSounds.BREATH_HORN_BLOW.get(), who.getSoundSource(), 4.0F, 1.0F); // heard 64 blocks off
            sl.gameEvent(GameEvent.INSTRUMENT_PLAY, who.position(), GameEvent.Context.of(who));
        }
        if (blown % 2 == 0) smoke(sl, who);
        if (blown == io.github.rowena151.endoverhaul.boss.BossCalls.SOUNDS && who instanceof Player p) io.github.rowena151.endoverhaul.boss.BossCalls.horn(sl, p);
        if (blown == 0 || blown % EnhanceConfig.HORN_EVERY.i() != 0) return;
        boolean free = who instanceof Player p && p.getAbilities().instabuild;
        if (!free) {
            int n = breaths(horn);
            if (n <= 0) {
                who.stopUsingItem();
                return;
            }
            horn.set(ModEnhance.BREATHS.get(), n - 1);
        }
        breathe(sl, who);
    }

    /** One breath over everything before {@code who}. Public for tests. */
    public static void breathe(ServerLevel level, LivingEntity who) {
        double r = EnhanceConfig.HORN_REACH.get(), edge = Math.cos(Math.toRadians(EnhanceConfig.HORN_ARC.get() / 2));
        Vec3 eye = who.getEyePosition(), look = who.getLookAngle();
        var breath = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.DRAGON_BREATH), who);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(r), e -> e != who && e.isAlive() && !e.isAlliedTo(who) && !e.isPassengerOfSameVehicle(who))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > r + e.getBbWidth() / 2 || to.normalize().dot(look) < edge || !who.hasLineOfSight(e)) continue;
            if (!e.hurt(breath, EnhanceConfig.HORN_DAMAGE.f()) || !Blows.moves(e)) continue;
            Vec3 off = new Vec3(to.x, 0, to.z).normalize().scale(0.35);
            e.push(off.x, 0.05, off.z);
            e.hurtMarked = true;
        }
    }

    private static void smoke(ServerLevel level, LivingEntity who) {
        Vec3 look = who.getLookAngle(), mouth = who.getEyePosition().add(look.scale(0.7)).add(0, -0.15, 0);
        var random = who.getRandom();
        for (int i = 0; i < 5; i++) {
            Vec3 way = look.add(random.nextGaussian() * 0.17, random.nextGaussian() * 0.12, random.nextGaussian() * 0.17).normalize().scale(0.25 + random.nextDouble() * 0.25);
            level.sendParticles(i == 0 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get(), mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 1);
        }
    }

    @Override
    public int getUseDuration(ItemStack horn, LivingEntity who) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack horn) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public boolean isBarVisible(ItemStack horn) {
        return breaths(horn) > 0;
    }

    @Override
    public int getBarWidth(ItemStack horn) {
        return Math.min(13, Math.round(13F * breaths(horn) / EnhanceConfig.HORN_BREATHS.i()));
    }

    @Override
    public int getBarColor(ItemStack horn) {
        return 0xB58CE0;
    }
}
