package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Wyrm-shadow phantoms: in the End, phantoms don't come from lost sleep. They are the shadows Wyrms cast, and they
 * spawn only near Wyrms, at low density: weaker than the Overworld's (half the health and bite) and with less
 * membrane. The shadow of a tended Wyrm guards people instead ({@link WyrmShadow#isGuard}). A tamed cat keeps them off a base-sized area around it.
 */
public final class WyrmShadows {
    private WyrmShadows() {}

    public static final String TAG = "endoverhaul_wyrm_shadow";
    private static final net.minecraft.resources.ResourceLocation WEAKER = EndOverhaul.id("wyrm_shadow");

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % EndOverhaulConfig.shadowInterval() != 0 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players())
            // Away from the End (Wyrms hatched by a Heart there) only by night: a phantom burns by day.
            if (!p.isSpectator() && (level.dimension() == Level.END || level.isNight()) && level.random.nextDouble() < EndOverhaulConfig.shadowChance()) trySpawnNear(level, p);
    }

    /** Whether a tamed cat within the configured radius keeps shadows off {@code at}. */
    public static boolean catWatched(ServerLevel level, Vec3 at) {
        double r = EndOverhaulConfig.shadowCatRadius();
        return !level.getEntitiesOfClass(Cat.class, new AABB(at, at).inflate(r), Cat::isTame).isEmpty();
    }

    /** One shadow near a Wyrm close to {@code p}, if there is one and the shadows there are below the cap; or null. */
    @Nullable
    public static Phantom trySpawnNear(ServerLevel level, ServerPlayer p) {
        int range = EndOverhaulConfig.shadowRange();
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return null;
        // Only Wyrms that are fed cast shadows: inside a living domain, a Heart's zone or the sky, nowhere else.
        List<Wyrm> wyrms = level.getEntitiesOfClass(Wyrm.class, p.getBoundingBox().inflate(range),
                w -> w.isAlive() && !w.isFalling() && io.github.rowena151.endoverhaul.skylife.SkyHold.holds(level, w.position()));
        if (wyrms.isEmpty()) return null;
        // Counted as far out as a watched one stays (InSight), or new ones would keep joining those.
        int counted = Math.max(range, io.github.rowena151.endoverhaul.config.HomesConfig.seenRange());
        long shadows = level.getEntitiesOfClass(Phantom.class, p.getBoundingBox().inflate(counted), ph -> ph.getTags().contains(TAG)).size();
        if (shadows >= EndOverhaulConfig.shadowCap()) return null;
        Wyrm w = wyrms.get(level.random.nextInt(wyrms.size()));
        Vec3 at = w.position().add(level.random.nextInt(9) - 4, 2 + level.random.nextInt(4), level.random.nextInt(9) - 4);
        if (catWatched(level, at)) return null;
        Phantom ph = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get().create(level);
        if (ph == null) return null;
        ph.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(ph) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(ph, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(ph, level, level.getCurrentDifficultyAt(ph.blockPosition()), MobSpawnType.NATURAL, null);
        if (ph.isSpawnCancelled()) return null;
        shade(ph);
        if (ph instanceof WyrmShadow shadow) shadow.castBy(w);
        if (!level.addFreshEntity(ph)) return null;
        if (ph instanceof WyrmShadow shadow) shadow.unfold();
        return ph;
    }

    /** Makes {@code ph} a Wyrm's shadow: tagged, smaller, with half the health and bite. */
    public static void shade(Phantom ph) {
        ph.addTag(TAG);
        var health = ph.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && !health.hasModifier(WEAKER))
            health.addPermanentModifier(new AttributeModifier(WEAKER, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        var bite = ph.getAttribute(Attributes.ATTACK_DAMAGE);
        if (bite != null && !bite.hasModifier(WEAKER))
            bite.addPermanentModifier(new AttributeModifier(WEAKER, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        var size = ph.getAttribute(Attributes.SCALE);
        if (size != null && !size.hasModifier(WEAKER))
            size.addPermanentModifier(new AttributeModifier(WEAKER, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        ph.setHealth(ph.getMaxHealth());
    }

    /** A shadow's membrane drops only now and then (shadowMembraneChance). */
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Phantom ph) || !ph.getTags().contains(TAG)) return;
        double keep = EndOverhaulConfig.shadowMembraneChance();
        for (ItemEntity it : e.getDrops()) {
            if (!it.getItem().is(Items.PHANTOM_MEMBRANE)) continue;
            int kept = 0;
            for (int i = 0; i < it.getItem().getCount(); i++) if (ph.getRandom().nextDouble() < keep) kept++;
            it.getItem().setCount(kept);
        }
        e.getDrops().removeIf(it -> it.getItem().isEmpty());
    }
}
