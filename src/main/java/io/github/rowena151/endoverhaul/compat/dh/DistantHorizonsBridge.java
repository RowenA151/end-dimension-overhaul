package io.github.rowena151.endoverhaul.compat.dh;

import com.seibel.distanthorizons.api.enums.config.EDhApiVerticalQuality;
import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogFalloff;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiHeightFogMixMode;
import com.seibel.distanthorizons.api.methods.events.DhApiEventRegister;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeFogRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import io.github.rowena151.endoverhaul.client.FarLand;
import org.joml.Matrix4f;

/** The only class that names Distant Horizons' API: tells {@link FarLand} when and how the far land was drawn. Load it only with the mod present. */
public final class DistantHorizonsBridge {
    private DistantHorizonsBridge() {}

    public static void register() {
        DhApiEventRegister.on(DhApiBeforeRenderEvent.class, new DhApiBeforeRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> e) {
                guarded(() -> FarLand.drawing(matrix(e.value.dhProjectionMatrix), matrix(e.value.dhModelViewMatrix), farLandReach()));
            }
        });
        DhApiEventRegister.on(DhApiBeforeFogRenderEvent.class, new DhApiBeforeFogRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<EventParam> e) {
                // comes whether or not there is fog to draw, and before the far edge is faded into the sky: after that, land
                // taken out of the depth would still stand in the picture
                guarded(() -> {
                    FarLand.beforeFog();
                    fog(e.value);
                });
            }
        });
    }

    /** Its fog of the far land, where one of ours closes in. */
    private static void fog(DhApiBeforeFogRenderEvent.EventParam e) {
        float[] planes = FarLand.closeFog();
        var fog = e.getFogRenderParam();
        if (planes == null) {
            if (!FarLand.airy()) return;
            fog.setFarFogMinThickness(0);
            fog.setFarFogMaxThickness(0);
            fog.setHeightFogMixingMode(EDhApiHeightFogMixMode.SPHERICAL);
            return;
        }
        float reach = farLandReach();
        fog.setFarFogFalloff(EDhApiFogFalloff.LINEAR);
        fog.setFarFogStartPercent(planes[0] / reach);
        fog.setFarFogEndPercent(planes[1] / reach);
        fog.setFarFogMinThickness(0);
        fog.setFarFogMaxThickness(1);
        fog.setHeightFogMixingMode(EDhApiHeightFogMixMode.SPHERICAL); // no fog by height
    }

    /** Its own guard round our handlers catches no missing class or method, and it would come again every frame. */
    private static void guarded(Runnable r) {
        try {
            r.run();
        } catch (LinkageError | RuntimeException ex) {
            FarLand.broken(ex);
        }
    }

    /** Has it leave the game's own fog alone for now, or gives it back its say. Both are only for this session: its config file is not touched. */
    public static void keepFog(boolean keep) {
        var configs = DhApi.Delayed.configs;
        if (configs == null) return;
        var value = configs.graphics().fog().enableVanillaFog();
        if (!keep) value.clearValue();
        else if (!value.getValue()) value.setValue(true);
    }

    /** Raises its Vertical Quality to High where it is lower, or gives it back; false: it isn't ready to be asked. Only for this session, like {@link #keepFog}. */
    public static boolean moreLayers(boolean more) {
        var configs = DhApi.Delayed.configs;
        if (configs == null) return false;
        var value = configs.graphics().verticalQuality();
        if (!more) value.clearValue();
        else if (value.getValue().ordinal() < EDhApiVerticalQuality.HIGH.ordinal()) value.setValue(EDhApiVerticalQuality.HIGH);
        return true;
    }

    /** The far land's depth texture; 0 when there is none. */
    public static int depthTexture() {
        var proxy = DhApi.Delayed.renderProxy;
        if (proxy == null) return 0;
        DhApiResult<Integer> r = proxy.getDhDepthTextureId();
        return r.success && r.payload != null && r.payload > 0 ? r.payload : 0;
    }

    /** Its colour texture, with alpha 0 where it drew nothing; 0 when there is none. */
    public static int colorTexture() {
        var proxy = DhApi.Delayed.renderProxy;
        if (proxy == null) return 0;
        DhApiResult<Integer> r = proxy.getDhColorTextureId();
        return r.success && r.payload != null && r.payload > 0 ? r.payload : 0;
    }

    /** How far out its land goes, in blocks: its fog is set in shares of this (its far plane lies two or three times further). */
    private static float farLandReach() {
        var configs = DhApi.Delayed.configs;
        return configs == null ? 1024 : Math.max(1, configs.graphics().chunkRenderDistance().getValue()) * 16F;
    }

    /** Its arrays go row by row, JOML's column by column. */
    private static Matrix4f matrix(DhApiMat4f m) {
        return new Matrix4f().set(m.getValuesAsArray()).transpose();
    }
}
