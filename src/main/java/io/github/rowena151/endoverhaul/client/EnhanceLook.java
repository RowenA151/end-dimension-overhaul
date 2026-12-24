package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.GearKind;
import io.github.rowena151.endoverhaul.sling.SlingshotItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * What an enhancement looks like. Every kind of gear has its own picture of each one ({@link EnhanceArt}): the first slot
 * changes the blade or head, the second the guard, the third the grip, so a level III covers the whole thing. It is drawn over
 * whatever model the item has ({@code mixin/ItemRendererEnhanceMixin}), so other mods' gear and resource packs show it too.
 * Worn armor is painted and has parts that stand off it. A trim on armor is then all there is to see of it (Rowen,
 * 2026-12-23), but its lines glimmer in the enhancement's colour now and then.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EnhanceLook {
    private EnhanceLook() {}

    private static final List<String> BOWS = List.of("bow", "bow_drawn", "bow_full"), CROSSBOWS = List.of("crossbow", "crossbow_loaded"),
            HELD = List.of("sword", "pickaxe", "axe", "shovel", "hoe", "mace", "trident", "bow", "crossbow", "slingshot");
    /** How much of an item's outline must be the one a picture was drawn for: gear whose class we know, and any other. */
    private static final float KNOWN = 0.55F, UNKNOWN = 0.75F;
    /** Half the thickness of a thing that draws itself, in pixels: a guess. */
    private static final float SOLID = 1;
    /** Added to a trim's own colours: a glimmer has no shape of its own. */
    private static final class Glimmer { // of its own, so that it is made at the first trim: Sheets must not load before the mods have registered theirs
        static final RenderType TYPE = RenderType.create("endoverhaul_trim_glimmer", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder().setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER).setTextureState(new RenderStateShard.TextureStateShard(Sheets.ARMOR_TRIMS_SHEET, false, false))
                        .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY).setCullState(RenderStateShard.NO_CULL).setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING).createCompositeState(false));
    }

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final double FAR = 40;

    @Nullable
    private static EnhanceArt art;
    /** Half the thickness of each model, in pixels. */
    private static final Map<BakedModel, Float> THICKNESS = new WeakHashMap<>();

    @SubscribeEvent
    static void reload(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) from -> {
            THICKNESS.clear();
            try {
                art = new EnhanceArt(from);
            } catch (Exception broken) { // a resource pack's doing: gear without the look beats no game
                EndOverhaul.LOGGER.error("The enhancements' pictures can't be read", broken);
                art = null;
            }
        });
    }

    // ---- items

    /** Draws {@code stack}'s enhancements; the pose is that of the item's model, its corner at the origin. */
    public static void onItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model) {
        Enhancements on = Enhancements.on(stack);
        GearKind gear = art == null || on.all().isEmpty() ? null : GearKind.of(stack);
        if (gear == null || gear == GearKind.ARMOR && stack.has(DataComponents.TRIM)) return;
        RenderType type = RenderType.entityCutoutNoCull(EnhanceArt.WHITE);
        VertexConsumer to = OverchargeRenderTypes.shimmers(stack) ? VertexMultiConsumer.create(buffers.getBuffer(OverchargeRenderTypes.GLINT), buffers.getBuffer(type))
                : ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil());
        pose.pushPose();
        if (gear == GearKind.SHIELD) {
            if (model.isCustomRenderer()) pose.translate(-0.5F, -1, 1.5F / 16); // the plate is drawn round the corner, from 1 to 2 in front of it
            else pose.translate(0, -0.5F, 0.5F);
            zones("shield", on, pose, to, 0.5F, model.isCustomRenderer(), light, overlay);
        } else if (stack.getItem() instanceof TridentItem && model.isCustomRenderer()) {
            pose.translate(-7.5F / 16, -28F / 16, 0);
            zones("trident_held", on, pose, to, 0.5F, false, light, overlay);
        } else {
            TextureAtlasSprite icon = model.getParticleIcon();
            boolean sling = stack.getItem() instanceof SlingshotItem;
            float half = model.isCustomRenderer() ? SOLID : THICKNESS.computeIfAbsent(model, EnhanceLook::thickness);
            boolean flat = half < 0.7F && EnhanceArt.pictured(icon), bag = flat && ctx == ItemDisplayContext.GUI;
            String kind = kind(stack, icon, flat);
            pose.translate(0, 0, 0.5F);
            if (gear == GearKind.ARMOR) on = new Enhancements(List.of(on.all().getLast())); // the one that is seen on the body too
            if (kind != null) zones(kind, on, pose, to, sling && !flat ? 0.8F : half, bag, light, overlay);
            else if (flat) for (int i = 0; i < Math.min(3, on.all().size()); i++) art.lined(icon, on.all().get(i), i).draw(pose.last(), to, half + i * 0.01F, bag, light, overlay);
            else if (gear != GearKind.ARMOR) for (int i = 0; i < Math.min(2, on.all().size()); i++) art.drawing("pickaxe", on.all().get(i), i + 1).fixed().draw(pose.last(), to, half, false, light, overlay); // a solid thing of unknown shape: its handle
        }
        pose.popPose();
    }

    private static void zones(String kind, Enhancements on, PoseStack pose, VertexConsumer to, float half, boolean front, int light, int overlay) {
        for (int i = 0; i < Math.min(3, on.all().size()); i++) {
            Enhancement e = on.all().get(i);
            EnhanceArt.Drawing d = art.drawing(kind, e, i);
            d.fixed().draw(pose.last(), to, half + i * 0.02F, front, light, overlay); // never quite as deep as its neighbour, where two meet
            if (d.loose().isEmpty()) continue;
            pose.pushPose();
            float t = now() * 0.05F + i;
            // Drift's chips hover, Upfall's rise, moth dust sinks
            if (e == Enhancement.DRIFT) pose.translate(0, Mth.sin(t) * 0.7F / 16, 0);
            else pose.translate(Mth.sin(t) * 0.3F / 16, (e == Enhancement.UPFALL ? 1 : -1) * (t * 0.25F % 1) * 1.5F / 16, 0);
            d.loose().draw(pose.last(), to, half, front, light, overlay);
            pose.popPose();
        }
    }

    /** Which picture {@code stack} gets; null if none was drawn for its shape. */
    @Nullable
    private static String kind(ItemStack stack, TextureAtlasSprite icon, boolean flat) {
        var item = stack.getItem();
        List<String> known = item instanceof SwordItem ? List.of("sword") : item instanceof PickaxeItem ? List.of("pickaxe") : item instanceof AxeItem ? List.of("axe") : item instanceof ShovelItem ? List.of("shovel")
                : item instanceof HoeItem ? List.of("hoe") : item instanceof MaceItem ? List.of("mace") : item instanceof TridentItem ? List.of("trident") : item instanceof BowItem ? BOWS
                : item instanceof CrossbowItem ? CROSSBOWS : item instanceof SlingshotItem ? List.of("slingshot") : item instanceof ElytraItem ? List.of("elytra")
                : item instanceof ArmorItem a && a.getType() != ArmorItem.Type.BODY ? List.of(a.getType().getName()) : List.of();
        if (!flat) return known.isEmpty() ? null : item instanceof SlingshotItem ? "slingshot_held" : known.getFirst(); // a solid model has no outline to compare
        String fit = known.isEmpty() ? null : art.fit(icon, known, KNOWN);
        return fit != null ? fit : art.fit(icon, HELD, UNKNOWN);
    }

    /** Half of how thick most of a model is: one thick guard must not set the depth for the whole blade. */
    private static float thickness(BakedModel model) {
        List<Float> depths = new ArrayList<>();
        RandomSource random = RandomSource.create(42);
        for (int s = -1; s < 6; s++) for (var quad : model.getQuads(null, s < 0 ? null : Direction.from3DDataValue(s), random)) {
            int[] v = quad.getVertices();
            float most = 0;
            for (int i = 0; i < 4; i++) most = Math.max(most, Math.abs(Float.intBitsToFloat(v[i * (v.length / 4) + 2]) - 0.5F));
            depths.add(most);
        }
        depths.sort(null);
        return depths.isEmpty() ? SOLID : Mth.clamp(depths.get(depths.size() / 2) * 16, 0.5F, 2.5F);
    }

    // ---- worn

    /** The slots {@link #onArmor} has seen of the body that is being drawn, a bit each. */
    private static int seen;

    public static void beforeArmor() {
        seen = 0;
    }

    /** Armor that another mod draws in its own way never came by {@link #onArmor}: it still gets the parts that stand off the body. */
    public static void afterArmor(PoseStack pose, MultiBufferSource buffers, LivingEntity who, int light, HumanoidModel<?> body) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = who.getItemBySlot(slot);
            Enhancements on = Enhancements.on(stack);
            if (art == null || on.all().isEmpty() || (seen & 1 << slot.getIndex()) != 0 || stack.has(DataComponents.TRIM) || stack.getItem() instanceof ElytraItem || GearKind.of(stack) != GearKind.ARMOR) continue;
            parts(pose, buffers, who, slot, light, on.all().getLast(), body);
        }
    }

    /** Everything on one worn piece of armor; {@code model} is the one the armor itself was just drawn with. */
    public static void onArmor(PoseStack pose, MultiBufferSource buffers, LivingEntity who, EquipmentSlot slot, int light, Model model, ItemStack stack, HumanoidModel<?> body) {
        Enhancements on = Enhancements.on(stack);
        if (art == null || on.all().isEmpty() || GearKind.of(stack) != GearKind.ARMOR) return;
        seen |= 1 << slot.getIndex();
        Enhancement e = on.all().getLast();
        boolean inner = slot == EquipmentSlot.LEGS;
        ArmorTrim trim = stack.get(DataComponents.TRIM);
        if (trim != null) {
            glimmer(pose, buffers, who, model, stack, trim, e, inner);
            return;
        }
        if (model == body) paint(pose, buffers, light, model, e, inner ? "inner" : "outer"); // another mod's own model has another layout
        parts(pose, buffers, who, slot, light, e, body);
    }

    /** The wings, after they were drawn themselves with {@code wings}. */
    public static void onWings(PoseStack pose, MultiBufferSource buffers, LivingEntity who, int light, ElytraModel<?> wings) {
        ItemStack stack = who.getItemBySlot(EquipmentSlot.CHEST);
        Enhancements on = Enhancements.on(stack);
        if (art == null || on.all().isEmpty() || GearKind.of(stack) != GearKind.ARMOR) return;
        pose.pushPose();
        pose.translate(0, 0, 0.125F);
        paint(pose, buffers, light, wings, on.all().getLast(), "wings");
        pose.popPose();
    }

    private static void paint(PoseStack pose, MultiBufferSource buffers, int light, Model model, Enhancement e, String sheet) {
        String name = e.getSerializedName() + "_" + sheet;
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(EnhanceArt.sheet(name))), light, OverlayTexture.NO_OVERLAY);
        if (art.shines(name)) model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(EnhanceArt.sheet(name + "_lit"))), LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light)), OverlayTexture.NO_OVERLAY);
    }

    private static void parts(PoseStack pose, MultiBufferSource buffers, LivingEntity who, EquipmentSlot slot, int light, Enhancement e, HumanoidModel<?> body) {
        // a baby's bones are scaled only while they draw; from far off the paint is enough
        if (body.young || Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(who.position()) > FAR * FAR) return;
        VertexConsumer to = buffers.getBuffer(RenderType.entityCutoutNoCull(EnhanceArt.WHITE));
        float t = now() + who.getId() * 7;
        for (EnhanceArt.Part p : art.parts(e, slot)) for (int side = 1; side >= (p.both() ? -1 : 1); side -= 2) {
            ModelPart bone = switch (p.bone()) {
                case "head" -> body.head;
                case "arm" -> side > 0 ? body.leftArm : body.rightArm;
                case "leg" -> side > 0 ? body.leftLeg : body.rightLeg;
                default -> body.body;
            };
            pose.pushPose();
            bone.translateAndRotate(pose);
            if (p.motion().equals("round")) pose.mulPose(Axis.YP.rotation(t * 0.03F % Mth.TWO_PI));
            pose.scale(side, 1, 1);
            pose.translate(p.x() / 16, p.y() / 16 + (p.motion().equals("bob") || p.motion().equals("round") ? Mth.sin(t * 0.07F + p.x()) * 0.6F / 16 : 0), p.z() / 16);
            pose.scale(1, -1, -1); // up is up again
            pose.mulPose(Axis.YP.rotationDegrees(p.turnY() + (p.motion().equals("flap") ? (Mth.sin(t * 0.09F) + 1) * 7 : 0)));
            pose.mulPose(Axis.XP.rotationDegrees(p.turnX()));
            pose.mulPose(Axis.ZP.rotationDegrees(p.turnZ() + (p.motion().equals("sway") ? sway(who, t) : 0)));
            p.shape().draw(pose.last(), to, 0.3F, false, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Loose chain swings with the steps. */
    private static float sway(LivingEntity who, float t) {
        return Mth.sin(t * 0.06F) * 3 + Mth.sin(who.walkAnimation.position() * 0.6F) * Math.min(1, who.walkAnimation.speed()) * 14;
    }

    private static void glimmer(PoseStack pose, MultiBufferSource buffers, LivingEntity who, Model model, ItemStack stack, ArmorTrim trim, Enhancement e, boolean inner) {
        float beat = Mth.sin((now() + who.getId() * 7) * 0.05F);
        if (beat <= 0 || !(stack.getItem() instanceof ArmorItem armor)) return;
        ResourceLocation at = inner ? trim.innerTexture(armor.getMaterial()) : trim.outerTexture(armor.getMaterial());
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET).getSprite(at);
        int c = e.color(), k = (int) (beat * beat * 230);
        model.renderToBuffer(pose, sprite.wrap(buffers.getBuffer(Glimmer.TYPE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | (c >> 16 & 255) * k / 255 << 16 | (c >> 8 & 255) * k / 255 << 8 | (c & 255) * k / 255);
    }

    private static float now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() % 100_000L + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }
}
