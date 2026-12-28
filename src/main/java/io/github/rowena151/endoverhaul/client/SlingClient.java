package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.sling.PithSlingshotItem;
import io.github.rowena151.endoverhaul.sling.SlingAmmo;
import io.github.rowena151.endoverhaul.sling.SlingshotItem;
import io.github.rowena151.endoverhaul.sling.SlungMob;
import javax.annotation.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The slingshots in the hand: the band stretches as you draw (models made by {@code scripts/slingshot.py}), and the ball in
 * the pouch has the colour of what is in it: the potion's, the creature's.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SlingClient {
    private SlingClient() {}

    /** The ball's colour for the stack about to be drawn: a colour handler isn't told who holds the stack, a property is, and is asked first. */
    private static int ball = -1;

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            for (Item sling : new Item[] {ModSling.SLINGSHOT.get(), ModSling.PITH_SLINGSHOT.get()}) {
                ItemProperties.register(sling, EndOverhaul.id("pull"), (stack, level, holder, seed) -> {
                    if (holder == null || holder.getUseItem() != stack) return 0;
                    return Math.max(0.01F, SlingshotItem.draw(holder.getTicksUsingItem()));
                });
                ItemProperties.register(sling, EndOverhaul.id("ball"), (stack, level, holder, seed) -> {
                    ball = colour(stack, holder);
                    return PithSlingshotItem.loaded(stack) ? 1 : 0;
                });
            }
        });
    }

    private static int colour(ItemStack stack, @Nullable LivingEntity holder) {
        var mob = SlungMob.typeOf(stack.get(ModSling.LOADED.get()));
        if (mob != null) {
            SpawnEggItem egg = SpawnEggItem.byId(mob);
            return egg == null ? 0xA77FA7 : egg.getColor(0);
        }
        if (!(holder instanceof Player p)) return 0x4A4A4A;
        ItemStack ammo = SlingshotItem.ammo(p, p.getMainHandItem() == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        return SlingAmmo.colour(ammo.isEmpty() ? new ItemStack(Items.FLINT) : ammo); // nobody sees into another player's pockets: flint, then
    }

    @SubscribeEvent
    static void colours(RegisterColorHandlersEvent.Item e) {
        e.register((stack, layer) -> layer == 1 ? 0xFF000000 | ball : -1, ModSling.SLINGSHOT.get(), ModSling.PITH_SLINGSHOT.get());
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModSling.PELLET.get(), c -> new ThrownItemRenderer<>(c, 0.7F, false));
        e.registerEntityRenderer(ModSling.THROWN_MOTE.get(), c -> new ThrownItemRenderer<>(c, 1.0F, true));
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModShells.BULLET.get(), SeekingBulletRenderer::new);
        e.registerEntityRenderer(ModSling.SLUNG_MOB.get(), NoopRenderer::new); // what it carries is what you see
    }

    @SubscribeEvent
    static void hands(RegisterClientExtensionsEvent e) {
        e.registerItem(new IClientItemExtensions() {
            /** Drawing, both arms are up, one holding the frame out and one at the pouch. */
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity who, InteractionHand hand, ItemStack stack) {
                return who.isUsingItem() && who.getUsedItemHand() == hand ? HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }

            /** First person: brought up before the eye as it is drawn and tipped so that you look down on the bands and see the pouch come back to you, trembling a little once it is at its full stretch. */
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer p, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
                if (!p.isUsingItem() || p.getUseItem() != stack) return false;
                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                float ticks = p.getTicksUsingItem() + partial, draw = SlingshotItem.draw((int) ticks);
                float up = Mth.clamp(ticks / 5, 0, 1);
                up = up * up * (3 - 2 * up);
                pose.translate(side * Mth.lerp(up, 0.56F, 0.3F), Mth.lerp(up, -0.52F, -0.46F), Mth.lerp(up, -0.72F, -0.76F));
                if (draw >= 1) pose.translate(0, Mth.sin(ticks * 1.3F) * 0.004F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * -16 * up));
                pose.mulPose(Axis.XP.rotationDegrees(14 * up));
                return true;
            }
        }, ModSling.SLINGSHOT.get(), ModSling.PITH_SLINGSHOT.get());
    }
}
