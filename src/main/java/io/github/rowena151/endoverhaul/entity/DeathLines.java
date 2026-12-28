package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What the chat says of somebody the End killed: a line of their own for the creatures that hunt, and one for the
 * breath a dragon leaves lying, instead of vanilla's "was killed by ... using magic". (A blast of it keeps vanilla's
 * "was roasted in dragon's breath".) Only the words: the damage itself keeps its vanilla type.
 */
public final class DeathLines {
    /**
     * The creatures with a line, {@code death.endoverhaul.<name>} (a Ragwing, the wild one, has its own). A blow with a
     * named item keeps vanilla's line, which shows the item.
     */
    public static final Set<String> KILLERS = Set.of("cluster_dragon", "sky_dragon", "threshold_keeper", "custodian", "stilled", "shellward", "peeled",
            "hushed_peeled", "aberrant_enderman", "seam_crawler", "chime_crawler", "chainbound_crawler", "wyrm", "wyrm_shadow", "tear_cube", "onlooker", "great_crab", "the_gathered", "true_wyrm");

    private DeathLines() {}

    /** Damage as vanilla's magic, by nobody, with the line {@code death.endoverhaul.<name>}. */
    public static DamageSource nobodys(ServerLevel level, String name) {
        return new DamageSource(level.damageSources().magic().typeHolder()) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatable("death.endoverhaul." + name, victim.getDisplayName());
            }
        };
    }

    /** The line for {@code victim} killed by {@code source}, or null for vanilla's own. */
    public static @Nullable Component of(DamageSource source, LivingEntity victim) {
        Entity by = source.getEntity();
        if (by == null) return null;
        if ((by instanceof ClusterDragon || by instanceof SkyDragon) && source.getDirectEntity() instanceof AreaEffectCloud)
            return Component.translatable("death.endoverhaul.breath", victim.getDisplayName(), by.getDisplayName());
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(by.getType());
        if (!id.getNamespace().equals(EndOverhaul.MODID) || !KILLERS.contains(id.getPath())) return null;
        if (by instanceof LivingEntity l && l.getMainHandItem().has(DataComponents.CUSTOM_NAME)) return null;
        String line = by instanceof ClusterDragon d && d.isWild() ? "wild_dragon" : id.getPath();
        return Component.translatable("death.endoverhaul." + line, victim.getDisplayName(), by.getDisplayName());
    }
}
