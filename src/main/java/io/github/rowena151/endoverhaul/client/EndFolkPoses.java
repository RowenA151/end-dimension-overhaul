package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.endfolk.EndermanPose;
import io.github.rowena151.endoverhaul.endfolk.Gestures;
import io.github.rowena151.endoverhaul.registry.ModEndFolk;
import javax.annotation.Nullable;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Shulker;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The poses of {@link Gestures}, laid over whatever moves an Enderman: vanilla's model, right after it is set up, or a
 * resource pack's animations (Fresh Animations through Entity Model Features), right after they have run. Its stride, its
 * breath and its look stay the model's own underneath; only the lean, the arms and the block it carries are ours.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EndFolkPoses {
    private EndFolkPoses() {}

    /** Set by {@code compat/EmfPoses}: whether the pack's animations will move this model after vanilla's have. */
    public interface Mover {
        boolean moves(EndermanModel<?> model);
    }

    @Nullable public static Mover pack;
    /** The model last set up, for whom, and in which pose: the pack's animations run between that and its drawing. */
    @Nullable private static EndermanModel<?> model;
    private static EndermanPose pose = EndermanPose.NONE;

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener(EndFolkPoses::shake);
        if (ModList.get().isLoaded("entity_model_features")) e.enqueueWork(io.github.rowena151.endoverhaul.compat.EmfPoses::register);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEndFolk.HURLED_BLOCK.get(), HurledBlockRenderer::new);
    }

    private static EndermanPose poseOf(Entity who, float partial) {
        Gestures.Playing p = Gestures.playing(who);
        return p == null ? EndermanPose.NONE : EndermanPose.at(p.gesture(), p.time(who.tickCount, partial), p.ticks());
    }

    /** Vanilla has set {@code m} up for {@code who}. */
    public static void afterVanilla(EndermanModel<?> m, Entity who, float partial) {
        model = m;
        pose = who instanceof EnderMan ? poseOf(who, partial) : EndermanPose.NONE;
        if (pose != EndermanPose.NONE && (pack == null || !pack.moves(m))) lay(m, pose);
    }

    /** A pack's animations have moved the model these parts belong to. */
    public static void afterPack(java.util.Collection<? extends ModelPart> parts) {
        if (model != null && pose != EndermanPose.NONE && parts.contains(model.body)) lay(model, pose);
    }

    private static void lay(EndermanModel<?> m, EndermanPose p) {
        for (ModelPart part : new ModelPart[] {m.body, m.head, m.hat, m.rightArm, m.leftArm}) {
            float[] to = p.leaned(part.y, part.z);
            // a part a pack has emptied into another sits at the middle of the model: leave it be
            if (part.y == 0 && part.z == 0) continue;
            part.y = to[0];
            part.z = to[1];
        }
        m.body.xRot += p.lean();
        // it goes on looking at what it looks at; only a bow takes its eyes down
        m.head.xRot += p.nod();
        m.hat.xRot += p.nod();
        m.rightArm.xRot = Mth.lerp(p.hold(), m.rightArm.xRot, p.arm());
        m.leftArm.xRot = Mth.lerp(p.hold(), m.leftArm.xRot, p.arm());
        m.rightArm.yRot = Mth.lerp(p.hold(), m.rightArm.yRot, 0);
        m.leftArm.yRot = Mth.lerp(p.hold(), m.leftArm.yRot, 0);
        float in = p.spread();
        m.rightArm.zRot = Mth.lerp(p.hold(), m.rightArm.zRot, in);
        m.leftArm.zRot = Mth.lerp(p.hold(), m.leftArm.zRot, -in);
    }

    /** The block has left its hands, though the word that they are empty may still be on its way. */
    public static boolean thrown(EnderMan man, float partial) {
        Gestures.Playing p = Gestures.playing(man);
        return p != null && p.gesture() == Gestures.Gesture.THROW && p.time(man.tickCount, partial) >= 1.7F;
    }

    /** How far from vanilla's place the block it carries is drawn, in blocks {down, back}; null: where it was. */
    @Nullable
    public static float[] blockShift(EnderMan man, float partial) {
        EndermanPose p = poseOf(man, partial);
        if (p == EndermanPose.NONE) return null;
        float[] px = p.shift();
        return new float[] {px[0] / 16, px[1] / 16};
    }

    /** A Shulker shivers with its lid up, jolts as it snaps shut, or rocks on its place when somebody stirs in there with it. */
    private static void shake(RenderLivingEvent.Pre<?, ?> e) {
        if (!(e.getEntity() instanceof Shulker s)) return;
        Gestures.Playing p = Gestures.playing(s);
        if (p == null) return;
        float t = p.time(s.tickCount, e.getPartialTick()), x = 0, y = 0, z = 0;
        switch (p.gesture()) {
            case SHIVER -> {
                float by = 0.012F + 0.03F * Math.min(1, t / p.ticks());
                x = Mth.sin(t * 2.9F) * by;
                z = Mth.sin(t * 3.7F + 1) * by;
                y = Math.abs(Mth.sin(t * 2.1F)) * by * 0.5F;
            }
            case THUMP -> {
                float by = 0.07F * Math.max(0, 1 - t / p.ticks()) * Math.abs(Mth.sin(t * 1.1F));
                Direction out = s.getAttachFace().getOpposite();
                x = out.getStepX() * by + Mth.sin(t * 1.7F) * by * 0.4F;
                y = out.getStepY() * by;
                z = out.getStepZ() * by + Mth.cos(t * 1.7F) * by * 0.4F;
            }
            case SNAP -> {
                float by = 0.06F * Math.max(0, 1 - t / p.ticks());
                x = Mth.sin(t * 4) * by;
                z = Mth.cos(t * 4) * by;
            }
            default -> {
                return;
            }
        }
        e.getPoseStack().translate(x, y, z); // the dispatcher's own frame round this drawing takes it back
    }
}
