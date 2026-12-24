package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.GearKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * What an enhancement looks like: a small thing of its material set into the gear, one for each it has, drawn over whatever
 * model the item has, so other mods' gear and resource packs show it too ({@code mixin/ItemRendererEnhanceMixin}). On worn
 * armor it sits on the body; a trim hides it there, so the wearer chooses (Rowen, 2026-12-23).
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EnhanceLook {
    private EnhanceLook() {}

    private static final Map<Enhancement, ModelResourceLocation> DETAILS = new EnumMap<>(Enhancement.class);

    static {
        for (Enhancement e : Enhancement.values()) DETAILS.put(e, ModelResourceLocation.standalone(EndOverhaul.id("enhancement/" + e.getSerializedName())));
    }

    /** Where the details go on an item's picture, in pixels from its lower left corner. */
    private static final float[][] SWORD = {{4.6F, 4.6F}, {8.2F, 8.2F}, {1.9F, 1.9F}}, TOOL = {{4.4F, 4.4F}, {7.4F, 7.4F}, {2.2F, 2.2F}}, BOW = {{11.2F, 11.4F}, {5.2F, 13.6F}, {13.6F, 5.2F}},
            CROSSBOW = {{8, 8}, {4.2F, 4.2F}, {11, 11}}, MACE = {{10.6F, 10.6F}, {5, 5}, {2.4F, 2.4F}}, ARMOR = {{8, 7.5F}};
    /** On a shield's face and a trident's shaft, which are drawn as models: pixels from the middle of the item. */
    private static final float[][] SHIELD = {{0, 6}, {-3.6F, -5}, {3.6F, -5}}, TRIDENT = {{0, -3}, {0, -9}, {0, -15}};

    @SubscribeEvent
    static void models(ModelEvent.RegisterAdditional e) {
        DETAILS.values().forEach(e::register);
    }

    /** Draws {@code stack}'s details; the pose is that of the item's model, its corner at the origin. */
    public static void onItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean custom) {
        Enhancements on = Enhancements.on(stack);
        GearKind kind = on.all().isEmpty() ? null : GearKind.of(stack);
        if (kind == null) return;
        float[][] at = kind == GearKind.SHIELD ? SHIELD : kind == GearKind.ARMOR ? ARMOR : stack.getItem() instanceof TridentItem ? custom ? TRIDENT : TOOL
                : stack.getItem() instanceof SwordItem ? SWORD : stack.getItem() instanceof MaceItem ? MACE : stack.getItem() instanceof CrossbowItem ? CROSSBOW : stack.getItem() instanceof BowItem ? BOW : TOOL;
        boolean model = at == SHIELD || at == TRIDENT;
        for (int i = 0; i < on.all().size() && i < at.length; i++) {
            pose.pushPose();
            pose.translate(at[i][0] / 16, at[i][1] / 16, at == SHIELD ? 1.7F / 16 : model ? 0 : 0.5F);
            if (kind == GearKind.ARMOR) pose.scale(1.3F, 1.3F, 1.3F);
            draw(on.all().get(i), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    /** One detail, its middle at the origin. */
    private static void draw(Enhancement e, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (e == Enhancement.DRIFT && mc.level != null) { // never quite still
            float now = mc.level.getGameTime() % 24_000L + mc.getTimer().getGameTimeDeltaPartialTick(false);
            pose.translate(0, Mth.sin(now * 0.08F) * 0.02F, 0);
            pose.mulPose(Axis.YP.rotation(now * 0.04F % Mth.TWO_PI));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        int lit = e == Enhancement.DRIFT || e == Enhancement.UPFALL ? LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light)) : light;
        mc.getItemRenderer().renderModelLists(mc.getModelManager().getModel(DETAILS.get(e)), ItemStack.EMPTY, lit, overlay, pose, buffers.getBuffer(Sheets.cutoutBlockSheet()));
    }

    // ---- worn

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void layers(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) if (e.getSkin(skin) instanceof LivingEntityRenderer r) r.addLayer(new Worn(r));
        for (var type : e.getEntityTypes()) if (e.getRenderer(type) instanceof LivingEntityRenderer r && r.getModel() instanceof HumanoidModel) r.addLayer(new Worn(r));
    }

    private static final class Worn<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
        Worn(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T who, float swing, float amount, float partial, float age, float yaw, float pitch) {
            if (who.isInvisible()) return;
            M m = getParentModel();
            at(pose, buffers, light, who, EquipmentSlot.HEAD, m.head, 0, -6.6F, -5);
            at(pose, buffers, light, who, EquipmentSlot.CHEST, m.body, 0, 3.4F, -3.1F);
            at(pose, buffers, light, who, EquipmentSlot.LEGS, m.rightLeg, -0.2F, 2.6F, -2.6F);
            at(pose, buffers, light, who, EquipmentSlot.FEET, m.rightLeg, 0, 9.8F, -3.1F);
            at(pose, buffers, light, who, EquipmentSlot.FEET, m.leftLeg, 0, 9.8F, -3.1F);
        }

        private void at(PoseStack pose, MultiBufferSource buffers, int light, T who, EquipmentSlot slot, ModelPart part, float x, float y, float z) {
            ItemStack worn = who.getItemBySlot(slot);
            Enhancements on = Enhancements.on(worn);
            if (on.all().isEmpty() || worn.has(DataComponents.TRIM) || GearKind.of(worn) != GearKind.ARMOR) return;
            pose.pushPose();
            part.translateAndRotate(pose);
            pose.translate(x / 16, y / 16, z / 16);
            pose.scale(0.8F, -0.8F, -0.8F);
            draw(on.all().getLast(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
