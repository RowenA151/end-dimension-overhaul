package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.alive.Keeping;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.GrindstoneEvent;

/**
 * The Slingshot's End upgrade: a frame of chorus pith and a pouch of Breath Gel, sticky enough to hold a small creature
 * ({@link SlungMob} says which and what each does). Crouch and use it on one to load it; it goes before any other shot.
 * Crouch and use it on a block to set the creature down again unharmed.
 */
public class PithSlingshotItem extends SlingshotItem {
    public PithSlingshotItem(Properties props) {
        super(props);
    }

    @Override
    protected double reach() {
        return SlingConfig.pithReach();
    }

    public static boolean loaded(ItemStack stack) {
        return stack.has(ModSling.LOADED.get());
    }

    /** Two worn ones make a new one in a crafting grid, and whoever sat in the pouch would be gone. */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return !loaded(stack) && super.isRepairable(stack);
    }

    /** An anvil and a grindstone use up the second one the same way, and don't ask. */
    public static void onAnvil(AnvilUpdateEvent e) {
        if (loaded(e.getRight())) e.setCanceled(true);
    }

    public static void onGrindstone(GrindstoneEvent.OnPlaceItem e) {
        if (!e.getTopItem().isEmpty() && !e.getBottomItem().isEmpty() && (loaded(e.getTopItem()) || loaded(e.getBottomItem()))) e.setCanceled(true);
    }

    @Override
    protected boolean ready(ItemStack stack, Player p, InteractionHand hand) {
        return loaded(stack) || super.ready(stack, p, hand);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack ignored, Player p, LivingEntity target, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand); // in creative the one handed over is a copy
        if (!p.isSecondaryUseActive() || loaded(stack) || !(target instanceof Mob m) || !SlungMob.fits(m, p)) return InteractionResult.PASS;
        if (!(p.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Keeping.keep(m); // carried about like one on a lead: it stays where it is let go
        stack.set(ModSling.LOADED.get(), SlungMob.pocket(m));
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.SLINGSHOT_LOAD.get(), p.getSoundSource(), 0.8F, 1.0F);
        m.gameEvent(GameEvent.ENTITY_INTERACT, p);
        m.discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        if (p == null || !p.isSecondaryUseActive() || !loaded(stack)) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Mob m = SlungMob.unpocket(level, stack.get(ModSling.LOADED.get()));
        if (m == null) {
            stack.remove(ModSling.LOADED.get());
            return InteractionResult.CONSUME;
        }
        Vec3 at = ctx.getClickLocation();
        double out = m.getBbWidth() / 2 + 0.05;
        var face = ctx.getClickedFace();
        m.moveTo(at.x + face.getStepX() * out, at.y + (face.getStepY() < 0 ? -m.getBbHeight() - 0.05 : 0), at.z + face.getStepZ() * out, p.getYRot() + 180, 0);
        if (!level.noCollision(m)) return InteractionResult.FAIL; // no room for it there
        if (!level.addFreshEntity(m)) return InteractionResult.FAIL;
        stack.remove(ModSling.LOADED.get());
        level.playSound(null, m.getX(), m.getY(), m.getZ(), ModSounds.SLINGSHOT_LOAD.get(), p.getSoundSource(), 0.6F, 0.8F);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean shoot(ServerLevel level, Player p, InteractionHand hand, ItemStack stack, float draw) {
        if (!loaded(stack)) return super.shoot(level, p, hand, stack, draw);
        Mob m = SlungMob.unpocket(level, stack.get(ModSling.LOADED.get()));
        if (m != null && SlungMob.shoot(level, p, m, draw, reach()) == null) return false; // something forbade it: it stays in
        stack.remove(ModSling.LOADED.get());
        return m != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, lines, flag);
        if (loaded(stack)) lines.add(Component.translatable("tooltip.endoverhaul.pith_slingshot.loaded", SlungMob.name(stack.get(ModSling.LOADED.get()), ctx.registries()))
                .withStyle(ChatFormatting.AQUA));
    }
}
