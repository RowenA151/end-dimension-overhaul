package io.github.rowena151.endoverhaul.compat.dh;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiFogFalloff;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiHeightFogMixMode;
import com.seibel.distanthorizons.api.methods.events.DhApiEventRegister;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeApplyShaderRenderEvent;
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
                FarLand.drawing(matrix(e.value.dhProjectionMatrix), matrix(e.value.dhModelViewMatrix), e.value.farClipPlane);
            }
        });
        DhApiEventRegister.on(DhApiBeforeApplyShaderRenderEvent.class, new DhApiBeforeApplyShaderRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> e) {
                FarLand.beforeShown();
            }
        });
        DhApiEventRegister.on(DhApiBeforeFogRenderEvent.class, new DhApiBeforeFogRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<EventParam> e) {
                float[] planes = FarLand.closeFog();
                if (planes == null) return;
                var fog = e.value.getFogRenderParam();
                float reach = Math.max(1, e.value.getRenderParam().farClipPlane);
                fog.setFarFogFalloff(EDhApiFogFalloff.LINEAR);
                fog.setFarFogStartPercent(planes[0] / reach);
                fog.setFarFogEndPercent(planes[1] / reach);
                fog.setFarFogMinThickness(0);
                fog.setFarFogMaxThickness(1);
                fog.setHeightFogMixingMode(EDhApiHeightFogMixMode.SPHERICAL); // no fog by height
            }
        });
    }

    /** Has it leave the game's own fog alone for now, or gives it back its say. Both are only for this session: its config file is not touched. */
    public static void keepFog(boolean keep) {
        var configs = DhApi.Delayed.configs;
        if (configs == null) return;
        var value = configs.graphics().fog().enableVanillaFog();
        if (keep) value.setValue(true);
        else value.clearValue();
    }

    /** The far land's depth texture; 0 when there is none. */
    public static int depthTexture() {
        var proxy = DhApi.Delayed.renderProxy;
        if (proxy == null) return 0;
        DhApiResult<Integer> r = proxy.getDhDepthTextureId();
        return r.success && r.payload != null && r.payload > 0 ? r.payload : 0;
    }

    /** Its arrays go row by row, JOML's column by column. */
    private static Matrix4f matrix(DhApiMat4f m) {
        return new Matrix4f().set(m.getValuesAsArray()).transpose();
    }
}
