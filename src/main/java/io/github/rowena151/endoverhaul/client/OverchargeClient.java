package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.Charge;
import io.github.rowena151.endoverhaul.overcharge.GoldenChorus;
import io.github.rowena151.endoverhaul.overcharge.Overcharge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Overcharge on the client (T16): the shimmer's buffers, a violet-to-gold charge bar under an overcharged item's
 * durability bar (a gold pip on an overcharged food or potion), and now and then a gold or violet mote at the hand
 * that holds one.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OverchargeClient {
    private OverchargeClient() {}

    private static final int VIOLET = 0xFF9A48E6, GOLD = 0xFFFFC83C;

    @SubscribeEvent
    static void buffers(RegisterRenderBuffersEvent e) {
        e.registerRenderBuffer(OverchargeRenderTypes.GLINT);
        e.registerRenderBuffer(OverchargeRenderTypes.GLINT_TRANSLUCENT);
        e.registerRenderBuffer(OverchargeRenderTypes.ARMOR_GLINT);
    }

    @SubscribeEvent
    static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener(OverchargeClient::motes);
    }

    @SubscribeEvent
    static void decorations(RegisterItemDecorationsEvent e) {
        IItemDecorator bar = OverchargeClient::decorate;
        for (Item item : BuiltInRegistries.ITEM) e.register(item, bar);
    }

    private static boolean decorate(GuiGraphics g, net.minecraft.client.gui.Font font, ItemStack stack, int x, int y) {
        Charge c = Overcharge.charge(stack);
        if (c != null && c.uses() > 0 && c.full() > 0) {
            float share = Mth.clamp(c.uses() / (float) c.full(), 0, 1);
            int w = Math.max(1, Math.round(13 * share));
            int top = y + (stack.isBarVisible() ? 11 : 13);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(RenderType.guiOverlay(), x + 2, top, x + 15, top + 2, 0xFF000000);
            // Full is gold, nearly spent is violet.
            g.fill(RenderType.guiOverlay(), x + 2, top, x + 2 + w, top + 1, lerp(share, VIOLET, GOLD));
            g.pose().popPose();
            return false;
        }
        if (GoldenChorus.overcharged(stack)) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(RenderType.guiOverlay(), x + 1, y + 1, x + 4, y + 4, 0xFF2A0E4A);
            g.fill(RenderType.guiOverlay(), x + 1, y + 1, x + 3, y + 3, GOLD);
            g.pose().popPose();
        }
        return false;
    }

    private static int lerp(float t, int a, int b) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), gr = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), bl = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }

    /** Now and then a mote at the hand of each nearby player holding an overcharged item. */
    private static void motes(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        double chance = EndOverhaulConfig.overchargeParticleChance();
        if (chance <= 0) return;
        RandomSource r = mc.level.random;
        for (Player p : mc.level.players()) {
            if (p.distanceToSqr(mc.player) > 32 * 32 || p.isInvisible()) continue;
            for (InteractionHand hand : InteractionHand.values()) {
                if (!OverchargeRenderTypes.shimmers(p.getItemInHand(hand)) || r.nextDouble() >= chance) continue;
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
                double side = arm == HumanoidArm.RIGHT ? -1 : 1;
                float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
                // Body-relative: sideways to the hand, a little forward, at hand height.
                double sx = Mth.cos(yaw) * side * 0.4 - Mth.sin(yaw) * 0.25, sz = Mth.sin(yaw) * side * 0.4 + Mth.cos(yaw) * 0.25;
                double hy = p.getY() + p.getBbHeight() * (p.isCrouching() ? 0.45 : 0.5);
                mc.level.addParticle(r.nextBoolean() ? GoldenChorus.GOLD : GoldenChorus.VIOLET,
                        p.getX() + sx + (r.nextDouble() - 0.5) * 0.15, hy + (r.nextDouble() - 0.5) * 0.2, p.getZ() + sz + (r.nextDouble() - 0.5) * 0.15,
                        0, 0.02, 0);
            }
        }
    }
}
