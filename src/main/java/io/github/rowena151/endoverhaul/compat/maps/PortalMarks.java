package io.github.rowena151.endoverhaul.compat.maps;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.compat.OptionalMod;
import io.github.rowena151.endoverhaul.config.MapMarksConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;

/**
 * Marks the portals players see on their map mods: Map Atlases ({@link MapAtlasesMarks}) and Antique Atlas, which shows
 * Surveyor's landmarks ({@link SurveyorMarks}). The marks live in those mods' own saves. Without either, nothing runs.
 */
public final class PortalMarks {
    private PortalMarks() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** A map mod: brings its marks round {@code player} in line with {@code scan}. */
    interface Target {
        void update(ServerPlayer player, PortalScan scan);
    }

    private static final List<Target> TARGETS = new ArrayList<>();

    /** Whether Moonlight took our marker type. */
    private static volatile boolean iconsReady;

    /**
     * Condition {@code endoverhaul:map_icons} on our {@code moonlight/map_marker} files: Moonlight reads those whether or not
     * it knows our marker type, and a file with an unknown type keeps every world from loading.
     */
    public record IconsReady() implements ICondition {
        public static final MapCodec<IconsReady> CODEC = MapCodec.unit(new IconsReady());

        @Override
        public boolean test(IContext ctx) {
            return iconsReady;
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    public static void register(IEventBus modBus) {
        if (ModList.get().isLoaded("moonlight")) {
            // Queued: mods are constructed in parallel, and Moonlight's tables are plain maps. Worlds read them later.
            modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> iconsReady = OptionalMod.run("moonlight", "portal icons on maps", () -> {
                MoonlightIcons.register();
                if (FMLEnvironment.dist.isClient()) MoonlightIcons.Client.register();
            })));
        }
        OptionalMod.run("map_atlases", "portal icons", () -> TARGETS.add(MapAtlasesMarks.find()));
        if (ModList.get().isLoaded("surveyor")) {
            SurveyorMarks surveyor = SurveyorMarks.find();
            if (surveyor != null) TARGETS.add(surveyor);
        }
        if (TARGETS.isEmpty()) return;
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && MapMarksConfig.enabled()
                    && (p.tickCount + p.getId()) % MapMarksConfig.scanTicks() == 0) look(p);
        });
    }

    /** One look round {@code player}, passed to every map mod. One that throws is dropped, so a changed API can't stop the game. */
    public static void look(ServerPlayer player) {
        PortalScan scan = PortalScan.around(player, MapMarksConfig.sightRange(), MapMarksConfig.closeRange());
        TARGETS.removeIf(t -> {
            try {
                t.update(player, scan);
                return false;
            } catch (RuntimeException | LinkageError e) {
                LOGGER.error("Portal icons are off for a map mod this session ({}): it is not the version we know", t, e);
                return true;
            }
        });
    }
}
