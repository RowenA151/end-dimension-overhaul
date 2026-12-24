package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The Slingshot: hold to draw, let go to shoot. Flint, snowballs and eggs come out of the inventory; anything else you could
 * throw, and a few things you couldn't, goes in the other hand, as a rocket does for a crossbow ({@link SlingAmmo}). A
 * short draw is a short shot.
 */
public class SlingshotItem extends TooltipItem {
    public SlingshotItem(Properties props) {
        super(props);
    }

    /** What the slingshot in {@code hand} would shoot now, or nothing. */
    public static ItemStack ammo(Player p, InteractionHand hand) {
        ItemStack other = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (SlingAmmo.shoots(other)) return p.getCooldowns().isOnCooldown(other.getItem()) ? ItemStack.EMPTY : other;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ModSling.PLAIN_AMMO) && SlingAmmo.shoots(s) && !p.getCooldowns().isOnCooldown(s.getItem())) return s;
        }
        return p.getAbilities().instabuild ? new ItemStack(Items.FLINT) : ItemStack.EMPTY;
    }

    /** Whether there is something in the pouch, or something to put in it. */
    protected boolean ready(ItemStack stack, Player p, InteractionHand hand) {
        return !ammo(p, hand).isEmpty();
    }

    /** Times as fast its shots are as a plain slingshot's. */
    protected double reach() {
        return 1.0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!ready(stack, p, hand)) return InteractionResultHolder.fail(stack);
        p.startUsingItem(hand);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.SLINGSHOT_DRAW.get(), SoundSource.PLAYERS, 0.6F, 0.95F + level.random.nextFloat() * 0.1F);
        return InteractionResultHolder.consume(stack);
    }

    /** How far it is drawn after {@code ticks}, 0 to 1. */
    public static float draw(int ticks) {
        float f = Math.min(1.0F, ticks / (float) SlingConfig.drawTicks());
        return (f * f + f * 2.0F) / 3.0F;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!(user instanceof Player p)) return;
        float draw = draw(getUseDuration(stack, user) - left);
        InteractionHand hand = p.getUsedItemHand();
        if (draw < 0.15F || !ready(stack, p, hand)) return;
        if (level instanceof ServerLevel sl) {
            if (!shoot(sl, p, hand, stack, draw)) return;
            level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.SLINGSHOT_SHOOT.get(), SoundSource.PLAYERS, 0.8F, 0.85F + draw * 0.2F + level.random.nextFloat() * 0.1F);
            stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        p.awardStat(Stats.ITEM_USED.get(this));
    }

    /** Lets fly at {@code draw} (0 to 1). Returns whether anything did. Public for tests. */
    public boolean shoot(ServerLevel level, Player p, InteractionHand hand, ItemStack stack, float draw) {
        ItemStack ammo = ammo(p, hand);
        if (ammo.isEmpty()) return false;
        ItemStack one = ammo.copyWithCount(1);
        Projectile shot = SlingAmmo.load(level, p, one, draw);
        if (shot == null) return false;
        shot.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0F, (float) (SlingAmmo.speed(one) * reach() * draw), (float) SlingConfig.spread());
        SlingAmmo.afterAim(shot);
        io.github.rowena151.endoverhaul.enhance.ShotEffects.mark(shot, stack, draw >= 1);
        level.addFreshEntity(shot);
        SlingAmmo.rest(p, one);
        ammo.consume(1, p);
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    /** Its hands are its own, first person (client/SlingClient) and third; to vanilla it is held still. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(Items.STRING) || super.isValidRepairItem(stack, with);
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack was, ItemStack is, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(was, is);
    }
}
