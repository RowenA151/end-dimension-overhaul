package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Trial Core's run in the world ({@link TrialRun} keeps the rules): picks the run's theme from the biome under the
 * core, the caves round its island and the dragon life there ({@link ThemeTable}, {@link DungeonThemes},
 * {@link DungeonCaves}), lays the theme's traps ({@link DungeonHazards}), brings each wave's creatures into the
 * arena, keeps them in it and on the fighters, shows the waves and the time left on the core itself, and on a clear hands the
 * fighters it owes to the nearest Trial Vault (or pays them itself when there is none).
 */
public class TrialCoreBlockEntity extends BlockEntity {
    /** The tag every creature a core brings in carries. */
    public static final String MOB_TAG = "endoverhaul.trial_mob";
    /** The tag its last wave's leader carries besides. */
    public static final String LEAD_TAG = "endoverhaul.trial_lead";
    /** Persistent-data key on each wave creature: its core's position, so a hit on it joins the hitter to that core's run. */
    public static final String CORE_KEY = "endoverhaul.trial_core";
    /** Persistent-data key on each wave creature: the wave it came in, 0-based ({@link #creatureStrikes}). */
    public static final String WAVE_KEY = "endoverhaul.trial_wave";
    private static final ResourceLocation KEYED_HEALTH = EndOverhaul.id("keyed_trial_health"), LEAD = EndOverhaul.id("trial_leader"), WAVE_HEALTH = EndOverhaul.id("trial_wave_health");
    private static final net.minecraft.core.particles.DustParticleOptions CROWN =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.95F, 0.86F, 0.55F), 0.8F);

    private final TrialRun run = new TrialRun();
    private String theme = "";
    /** Whether the last run was won: a core at rest after it shows gold, not dark. */
    private boolean cleared;
    /** Client only: the shutters', crystal's and lights' eased pose. */
    public final TrialPose.State drawn = new TrialPose.State();
    /** Client only: how long the server's runs last. */
    private int runTicks;
    private final List<UUID> mobs = new ArrayList<>();
    /** How each wave creature is getting on toward the fighters (not saved: after a reload each gets its full time again). */
    private final Map<UUID, Approach> approaches = new HashMap<>();
    /** Since when each fighter has hung head-down over the arena, out of its creatures' reach. */
    private final Map<UUID, Long> hanging = new HashMap<>();
    private final List<Arrival> arrivals = new ArrayList<>();
    /** The last tick the wave's arrivals were looked after (not saved: a gap means the arena was unloaded). */
    private long arriving;
    /** The wave's leader while it stands, or null. */
    private UUID lead;
    /** Game tick the next wave comes in, or -1 while a wave is being fought. */
    private long nextWaveAt = -1;
    private long lastFighterSeen;
    /** The second of the clock last ticked aloud. */
    private long lastTold = -1;
    /** The arena's traps for the run being fought (themes with hazards). */
    private final DungeonHazards hazards = new DungeonHazards();
    /** The underground biomes round the island (world gen is fixed, so found once), or null before the first look. */
    private List<String> caves;
    /** The biome id of the ground world gen dressed this arena for ("": the wayfarers' ruin), or null for a core placed otherwise. */
    private String ground;
    /** Whether this is a free-standing arena's core, whose vault pays no Threshold Keys ({@code dungeons.wildPaysKeys}). */
    private boolean wild;
    /** Where in the arena one can walk to from the core, found as each wave is called (not saved); empty when that is hardly anywhere. */
    private java.util.Set<ArenaFooting.Cell> footing;
    /** Fewer cells to come in on than this, and a wave comes in wherever it can stand. */
    private static final int LEAST_FOOTING = 24;
    /** How far from the core creatures come in where its room is smaller than an arena, or 0 ({@code dungeons.spawnRadiusMax}). */
    private int reach;
    /** From this core to the vault world gen gave it (two chambers can lie side by side), or null for the nearest. */
    private BlockPos ownVault;
    /** The loot last shown in its vault, or null before the first look. */
    private String shown;
    /** That vault, and when to look for another if it is gone. */
    private TrialVaultBlockEntity shownIn;
    private long lookAgain;
    /** Whether this is a gate dungeon's second chamber. */
    private boolean second;

    public TrialCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModDungeons.TRIAL_CORE_ENTITY.get(), pos, state);
    }

    public TrialRun run() {
        return run;
    }

    /** What this core means to {@code viewer} at {@code now} (null: to anyone). */
    public TrialPose.CoreLook look(UUID viewer, long now) {
        return TrialPose.core(run.phase() == TrialRun.Phase.ACTIVE, run.phase() == TrialRun.Phase.RESTING, cleared, viewer != null && run.onCooldown(viewer, now));
    }

    /** How long a run lasts, in ticks. */
    public int runTicks() {
        return runTicks > 0 ? runTicks : DungeonConfig.runTicks();
    }

    /** The current (or last) run's theme id, "" before the first run. */
    public String theme() {
        return theme;
    }

    /** The creatures of the wave being fought still standing. */
    public List<Entity> liveMobs() {
        List<Entity> out = new ArrayList<>();
        if (level instanceof ServerLevel sl)
            for (UUID id : mobs) {
                Entity e = sl.getEntity(id);
                if (e != null && e.isAlive()) out.add(e);
            }
        return out;
    }

    // ---------------------------------------------------------------- starting

    /**
     * {@code player} right-clicks the core holding {@code held}: starts a run (a keyed one, using the key up, when
     * {@code held} is a Threshold Key) or says why not. True if a run started.
     */
    public boolean tryStart(ServerPlayer player, ItemStack held) {
        return tryStart(player, held, null);
    }

    /** As {@link #tryStart(ServerPlayer, ItemStack)}, with the run's theme {@code forced} (null: picked as usual). */
    public boolean tryStart(ServerPlayer player, ItemStack held, ThemeTable.Theme forced) {
        if (!(level instanceof ServerLevel sl)) return false;
        long now = sl.getGameTime();
        var rules = DungeonConfig.rules();
        if (run.tick(now, rules) == TrialRun.Outcome.FAILED) failed(sl);
        if (!DungeonConfig.enabled()) return say(player, Component.translatable("message.endoverhaul.dungeon.off"));
        // On Peaceful the waves' monsters vanish as they come, which would clear every wave for nothing.
        if (sl.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && run.phase() != TrialRun.Phase.ACTIVE)
            return say(player, Component.translatable("message.endoverhaul.dungeon.peaceful"));
        switch (run.phase()) {
            case ACTIVE -> {
                return say(player, Component.translatable("message.endoverhaul.dungeon.running"));
            }
            case RESTING -> {
                return say(player, Component.translatable("message.endoverhaul.dungeon.resting", Math.max(1, (run.restsUntil() - now + 19) / 20)));
            }
            default -> {
            }
        }
        if (run.onCooldown(player.getUUID(), now))
            {
            long minutes = Math.max(1, (run.cooldownLeft(player.getUUID(), now) + 1199) / 1200);
            return say(player, minutes < 120 ? Component.translatable("message.endoverhaul.dungeon.cooldown", minutes)
                    : Component.translatable("message.endoverhaul.dungeon.cooldown_hours", (minutes + 59) / 60));
        }
        ThemeTable.Theme t = forced != null ? forced : pickTheme(sl, sl.random.nextDouble());
        if (t == null) return say(player, Component.translatable("message.endoverhaul.dungeon.no_theme"));
        boolean keyed = held.is(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get());
        if (!run.start(player.getUUID(), now, t.waves().size(), keyed, rules)) return false;
        if (keyed && !player.getAbilities().instabuild) held.shrink(1);
        theme = t.id();
        mobs.clear();
        lastFighterSeen = now;
        nextWaveAt = -1;
        cleared = false;
        spawnWave(sl, t);
        lastTold = -1;
        hazards.lay(sl, worldPosition, t.hazards(), () -> levelSpot(sl));
        setState(sl, TrialCoreBlock.CoreState.ACTIVE);
        sl.playSound(null, worldPosition, keyed ? ModSounds.TRIAL_CORE_WAKE_KEYED.get() : ModSounds.TRIAL_CORE_WAKE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        Component name = themeName(t.id());
        for (ServerPlayer p : arenaPlayers(sl))
            p.sendSystemMessage(Component.translatable(keyed ? "message.endoverhaul.dungeon.start_keyed" : "message.endoverhaul.dungeon.start", name));
        sync();
        return true;
    }

    /**
     * The theme a run here takes, by the biome under the core, the caves under or near its island ({@link DungeonCaves})
     * and the dragon life there; {@code u} in [0, 1) weighs the pick.
     */
    public ThemeTable.Theme pickTheme(ServerLevel sl, double u) {
        if (ground != null) return ThemeTable.pickFor(DungeonThemes.all(), ground, life(sl) >= DungeonConfig.aliveLife(), u);
        return pickTheme(sl, u, caves(sl));
    }

    /** As {@link #pickTheme(ServerLevel, double)} with the caves round the island given. */
    public ThemeTable.Theme pickTheme(ServerLevel sl, double u, List<String> caves) {
        String biome = sl.getBiome(worldPosition).unwrapKey().map(k -> k.location().toString()).orElse("");
        return ThemeTable.pick(DungeonThemes.all(), biome, caves, life(sl) >= DungeonConfig.aliveLife(), DungeonConfig.caveThemeShare(), u);
    }

    private double life(ServerLevel sl) {
        return io.github.rowena151.endoverhaul.domain.Domains.life(sl, worldPosition.getX() + 0.5, worldPosition.getZ() + 0.5);
    }

    /** World gen: the ground (a biome id, or "" for the wayfarers' ruin) this arena was dressed for; its runs take only that ground's themes. */
    public void setGround(String biome) {
        ground = biome;
        setChanged();
    }

    /** World gen: this arena stands free, with no satellite's gate to it. */
    public void setWild() {
        wild = true;
        setChanged();
    }

    /** World gen: this core's chamber lies past another, behind a satellite's gate: the first one's vault holds the key. */
    public void setSecond() {
        second = true;
        setWild();
    }

    /** World gen: this core stands in a room only this far across from it, so its creatures come in no farther. */
    public void setReach(int blocks) {
        reach = blocks;
        setChanged();
    }

    /** The nearest and farthest from the core a creature comes in. */
    private int spawnMin() {
        return Math.min(DungeonConfig.spawnRadiusMin(), spawnMax());
    }

    private int spawnMax() {
        return reach > 0 ? Math.min(reach, DungeonConfig.spawnRadiusMax()) : DungeonConfig.spawnRadiusMax();
    }

    /** Whether a clear here may pay Threshold Keys. */
    public boolean paysKeys() {
        return !wild || DungeonConfig.wildPaysKeys();
    }

    /** World gen: the vault this core pays into, also where another chamber's stands nearer. */
    public void setVault(BlockPos vault) {
        ownVault = vault.subtract(worldPosition);
        setChanged();
    }

    /** The ground this arena was dressed for, or null. */
    public String ground() {
        return ground;
    }

    /** The underground biomes under or near this core's island, nearest first (looked up once: world gen never changes). */
    public List<String> caves(ServerLevel sl) {
        if (caves == null) caves = DungeonCaves.near(sl, worldPosition);
        return caves;
    }

    /** The arena's traps for the run being fought. */
    public DungeonHazards hazards() {
        return hazards;
    }

    public static Component themeName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return Component.translatable("dungeon." + (rl == null ? "endoverhaul" : rl.getNamespace()) + ".theme." + (rl == null ? id : rl.getPath()));
    }

    private static boolean say(ServerPlayer p, Component c) {
        p.displayClientMessage(c, true);
        return false;
    }

    // ---------------------------------------------------------------- ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, TrialCoreBlockEntity be) {
        if (level instanceof ServerLevel sl) be.tick(sl);
    }

    private void tick(ServerLevel sl) {
        long now = sl.getGameTime();
        if (hazards.takeChanged()) sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        if ((now + worldPosition.hashCode()) % PRIZE_LOOK == 0) showPrizes(sl);
        var rules = DungeonConfig.rules();
        TrialRun.Outcome o = run.tick(now, rules);
        if (o == TrialRun.Outcome.FAILED) {
            failed(sl);
            return;
        }
        if (o == TrialRun.Outcome.READY) {
            setState(sl, TrialCoreBlock.CoreState.IDLE);
            sync();
            return;
        }
        if (run.phase() != TrialRun.Phase.ACTIVE) {
            if (run.phase() == TrialRun.Phase.RESTING) setState(sl, cleared ? TrialCoreBlock.CoreState.CLEARED : TrialCoreBlock.CoreState.COOLING);
            return;
        }
        if (now % DungeonConfig.hazardTicks() == 0 && arenaEntitiesLoaded(sl)) {
            ThemeTable.Theme ht = DungeonThemes.byId(theme).orElse(null);
            // After a restart or reload the run is still on but its traps (kept in memory) are gone: lay them again.
            if (ht != null && ht.hazards().any() && !hazards.laid()) hazards.lay(sl, worldPosition, ht.hazards(), () -> levelSpot(sl));
            shedHangers(sl, now);
            shedFloaters(sl);
            hazards.tick(sl, worldPosition, arenaPlayers(sl), liveMobs(), (x, z) -> standing(sl, x, z),
                    run.wave() + 1 >= DungeonConfig.volleysFromWave() && arrivals.isEmpty() && nextWaveAt < 0);
        }
        if (arrivals.isEmpty()) arriving = now;
        else if (arenaEntitiesLoaded(sl)) {
            if (now - arriving > 1) holdArrivals(now);
            arriving = now;
            arrive(sl, now);
        }
        if ((now + worldPosition.hashCode()) % 10 != 0) return;
        // Only with every creature's chunk loaded: right after a chunk load or a restart the wave's creatures come back a
        // little after the core, and counting them gone then would clear waves nobody fought.
        if (!arenaEntitiesLoaded(sl)) return;
        ThemeTable.Theme t = DungeonThemes.byId(theme).orElse(null);
        if (t == null || sl.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            run.fail(now, rules);
            failed(sl);
            return;
        }
        // Players in the arena keep the run going; only those who hurt its creatures (and the starter) fight in it.
        List<ServerPlayer> here = arenaPlayers(sl);
        if (!here.isEmpty()) lastFighterSeen = now;
        else if (now - lastFighterSeen >= DungeonConfig.abandonTicks()) {
            run.fail(now, rules);
            failed(sl);
            return;
        }
        if (nextWaveAt >= 0) {
            if (now >= nextWaveAt) {
                nextWaveAt = -1;
                spawnWave(sl, t);
                setChanged();
            }
        } else {
            keepMobs(sl, here);
            if (lead != null && !mobs.contains(lead)) leaderFell(sl);
            crown(sl);
            if (mobs.isEmpty()) {
                if (arrivals.isEmpty()) waveDown(sl, now, rules);
                else hurryNextSquad(now);
            }
        }
        if (run.phase() == TrialRun.Phase.ACTIVE && (now / 10) % 2 == 0) {
            long left = run.timeLeft(now) / 20;
            if (left < DungeonConfig.lastSeconds() && left != lastTold) {
                sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_TICK.get(), SoundSource.BLOCKS, 1.5F, left < 10 ? 1.6F : 1.0F);
                lastTold = left;
            }
        }
    }

    /** The wave being fought is down: the next one after a pause, or the run is cleared and the fighters are paid. */
    public void waveDown(ServerLevel sl, long now, TrialRun.Rules rules) {
        Set<UUID> owed = new LinkedHashSet<>();
        boolean swift = run.timeLeft(now) >= rules.runTicks() * DungeonConfig.swiftClearShare();
        int beaten = run.wave();
        TrialRun.Outcome o = run.waveCleared(now, rules, owed);
        if (o == TrialRun.Outcome.NEXT_WAVE || o == TrialRun.Outcome.CLEARED) breakCrystal(sl, beaten);
        if (o == TrialRun.Outcome.NEXT_WAVE) {
            nextWaveAt = now + DungeonConfig.waveDelayTicks();
            sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_WAVE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        } else if (o == TrialRun.Outcome.CLEARED) {
            hazards.clear();
            hanging.clear();
            cleared = true;
            setState(sl, TrialCoreBlock.CoreState.CLEARED);
            sl.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.05);
            sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_CLEARED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            pay(sl, owed, swift);
            for (UUID f : run.fighters()) {
                if (!(sl.getPlayerByUUID(f) instanceof ServerPlayer p)) continue;
                p.sendSystemMessage(Component.translatable(!owed.contains(f) ? "message.endoverhaul.dungeon.cleared_cooldown"
                        : paysKeys() ? "message.endoverhaul.dungeon.cleared" : second ? "message.endoverhaul.dungeon.cleared_second" : "message.endoverhaul.dungeon.cleared_wild"));
                if (owed.contains(f)) io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.TRIAL_CLEARED);
                if (swift && owed.contains(f)) p.sendSystemMessage(Component.translatable("message.endoverhaul.dungeon.swift"));
            }
        } else if (o == TrialRun.Outcome.FAILED) {
            failed(sl);
        }
        sync();
    }

    /** The crystal of the wave just beaten bursts on the core's top (the renderer leaves its stub). */
    private void breakCrystal(ServerLevel sl, int wave) {
        int n = TrialPose.crystals(run.waves());
        if (wave >= n) return;
        float[] at = TrialPose.crystalSpot(wave, n);
        double x = worldPosition.getX() + 0.5 + at[0], y = worldPosition.getY() + 1 + at[2] / 2, z = worldPosition.getZ() + 0.5 + at[1];
        ItemStack shard = new ItemStack(run.keyed() ? net.minecraft.world.item.Items.AMETHYST_SHARD : net.minecraft.world.item.Items.PRISMARINE_CRYSTALS);
        sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, shard), x, y, z, 24, 0.08, 0.14, 0.08, 0.12);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), x, y, z, 10, 0.1, 0.15, 0.1, 0.06);
        sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_CRYSTAL.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
    }

    /** The core itself was broken: a run it was fighting is over, unwon. Loot already won waits in the vault. */
    void broken(ServerLevel sl) {
        if (run.fail(sl.getGameTime(), DungeonConfig.rules()) != TrialRun.Outcome.FAILED) return;
        dismiss(sl);
        sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_CLOSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        tellFighters(sl, "message.endoverhaul.dungeon.core_broken");
    }

    private void failed(ServerLevel sl) {
        dismiss(sl);
        cleared = false;
        setState(sl, TrialCoreBlock.CoreState.COOLING);
        sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_CLOSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        tellFighters(sl, "message.endoverhaul.dungeon.failed");
        sync();
    }

    private void tellFighters(ServerLevel sl, String key) {
        for (UUID f : run.fighters()) if (sl.getPlayerByUUID(f) instanceof ServerPlayer p) p.sendSystemMessage(Component.translatable(key));
    }

    /** The run's creatures, arrivals and traps all go. */
    private void dismiss(ServerLevel sl) {
        List<Entity> gone = liveMobs();
        // Also any of this core's creatures it lost track of (one that came back after its run had moved on).
        int leash = DungeonConfig.leashRadius();
        for (Entity e : sl.getEntitiesOfClass(Entity.class, new AABB(worldPosition).inflate(leash), this::ours))
            if (!gone.contains(e)) gone.add(e);
        for (Entity e : gone) {
            sl.sendParticles(ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            e.discard();
        }
        mobs.clear();
        arrivals.clear();
        lead = null;
        hazards.clear();
        hanging.clear();
        nextWaveAt = -1;
    }

    /** Hands {@code owed} to the nearest Trial Vault round the core, or pays them at the core when there is none. */
    private void pay(ServerLevel sl, Set<UUID> owed, boolean swift) {
        if (owed.isEmpty()) return;
        TrialVaultBlockEntity vault = nearestVault(sl);
        if (vault != null) {
            vault.owe(owed, theme, run.keyed(), paysKeys(), swift);
            // A line of light from the core to the vault: where the winners go next.
            net.minecraft.world.phys.Vec3 a = worldPosition.getCenter().add(0, 0.6, 0), d = vault.getBlockPos().getCenter().subtract(a);
            int steps = Math.max(1, (int) d.length());
            for (int i = 1; i <= steps; i++) {
                net.minecraft.world.phys.Vec3 at = a.add(d.scale(i / (double) steps));
                sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
            return;
        }
        for (UUID id : owed)
            if (sl.getPlayerByUUID(id) instanceof ServerPlayer p)
                TrialVaultBlockEntity.eject(sl, worldPosition, Direction.UP, TrialVaultBlockEntity.rewards(sl, worldPosition, p, theme, run.keyed(), paysKeys(), swift));
    }

    /** How often a core with someone near sees to what its vault shows, ticks. */
    private static final int PRIZE_LOOK = 40;

    /** With someone near, tells the vault what a run here could pay: the loot of the run going on or just over, else of every one this place may pick now. */
    private void showPrizes(ServerLevel sl) {
        if (DungeonConfig.prizesShown() == 0 || !sl.hasNearbyAlivePlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, DungeonConfig.vaultSearch() + DungeonConfig.prizeDistance())) return;
        Set<String> loot = new java.util.LinkedHashSet<>();
        if (run.phase() == TrialRun.Phase.IDLE)
            for (int i = 0; i < PICKS; i++) {
                ThemeTable.Theme t = pickTheme(sl, (i + 0.5) / PICKS);
                if (t != null) loot.add(t.loot());
            }
        else {
            DungeonThemes.byId(theme).ifPresent(t -> loot.add(t.loot()));
            if (run.keyed()) loot.add(DungeonConfig.keyedLoot());
        }
        // the tables as they were last loaded: /reload makes them anew
        String look = System.identityHashCode(sl.getServer().reloadableRegistries()) + " " + String.join(" ", loot);
        if (look.equals(shown) && (shownIn == null ? sl.getGameTime() < lookAgain : !shownIn.isRemoved())) return;
        shown = look;
        lookAgain = sl.getGameTime() + VAULT_LOOK;
        shownIn = nearestVault(sl);
        if (shownIn != null) shownIn.show(TrialPrizes.of(sl, loot, paysKeys()));
    }

    /** With no vault, how long until it looks for one again, ticks: that reads every block round it. */
    private static final int VAULT_LOOK = 400;

    /** Evenly spread draws that find every theme a place may pick. */
    private static final int PICKS = 16;

    /** The vault world gen gave this core, or the Trial Vault nearest the core within {@code dungeons.vaultSearch}, or null. */
    public TrialVaultBlockEntity nearestVault(ServerLevel sl) {
        if (ownVault != null && sl.getBlockEntity(worldPosition.offset(ownVault)) instanceof TrialVaultBlockEntity v) return v;
        int r = DungeonConfig.vaultSearch();
        TrialVaultBlockEntity best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-r, -r / 2, -r), worldPosition.offset(r, r / 2, r))) {
            if (!sl.getBlockState(p).is(ModDungeons.TRIAL_VAULT.get())) continue;
            double d = p.distSqr(worldPosition);
            if (d < bd && sl.getBlockEntity(p) instanceof TrialVaultBlockEntity v) {
                bd = d;
                best = v;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- the waves

    /** One creature on its way in: its spot is marked from {@code marked}, and it steps out at {@code lands}. */
    public record Arrival(String entity, BlockPos at, long marked, long lands, boolean lead) {}

    /** The creatures of this wave still to come, marks shown or not. */
    public List<Arrival> arrivals() {
        return arrivals;
    }

    /** Lays the wave out: every squad's creatures get their spots now, their marks show when the squad is due. */
    private void spawnWave(ServerLevel sl, ThemeTable.Theme t) {
        List<ThemeTable.Spawn> wave = t.waves().get(Math.min(run.wave(), t.waves().size() - 1));
        arrivals.clear();
        lead = null;
        long now = arriving = sl.getGameTime();
        int cap = DungeonConfig.waveCap(), warn = DungeonConfig.arriveWarnTicks();
        double gate = gateBearing(sl);
        look(sl);
        int shulkers = 0, group = (int) arenaPlayers(sl).stream().filter(p -> !p.getAbilities().instabuild).count();
        int[] sizes = new int[wave.size()];
        for (int k = 0; k < sizes.length; k++) {
            ThemeTable.Spawn s = wave.get(k);
            if (EntityType.byString(s.entity()).isEmpty()) {
                EndOverhaul.LOGGER.warn("Dungeon theme {} names no such creature: {}", t.id(), s.entity());
                continue;
            }
            sizes[k] = ThemeTable.partySize(s, ThemeTable.squadSize(s, DungeonConfig.mobFactor(), run.keyed() ? DungeonConfig.keyedMobFactor() : 1.0),
                    group, DungeonConfig.partyMobFactor(), DungeonConfig.partyMost());
        }
        ThemeTable.fit(sizes, cap);
        for (int k = 0; k < sizes.length; k++) {
            ThemeTable.Spawn s = wave.get(k);
            int n = sizes[k];
            for (int i = 0; i < n && arrivals.size() < cap; i++) {
                double[] spot = s.from().spot(i, n, gate, sl.random.nextDouble(), sl.random.nextDouble(), spawnMin(), spawnMax());
                double grown = s.lead() && i == 0 ? 1 + DungeonConfig.leadScaleBonus() : 1;
                String who = s.entity();
                if (who.equals("minecraft:shulker") && ++shulkers > DungeonConfig.shulkersPerWave()) who = "endoverhaul:shellless_shulker";
                var type = EntityType.byString(who).orElseThrow();
                BlockPos at = roomy(sl, worldPosition.getX() + (int) Math.round(Math.cos(spot[0]) * spot[1]), worldPosition.getZ() + (int) Math.round(Math.sin(spot[0]) * spot[1]),
                        type.getWidth() * grown, type.getHeight() * grown);
                // One after another within a squad, so a wave is heard and seen coming.
                long marked = now + s.after() + (long) i * DungeonConfig.arriveStaggerTicks();
                arrivals.add(new Arrival(who, at, marked, marked + warn, s.lead() && i == 0));
            }
        }
        if (!arrivals.isEmpty()) sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_ARRIVALS.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        sync();
    }

    /** The bearing of the way in: away from the vault, which always stands across the core from it (north with no vault). */
    private double gateBearing(ServerLevel sl) {
        TrialVaultBlockEntity v = nearestVault(sl);
        return v == null ? -Math.PI / 2 : Math.atan2(worldPosition.getZ() - v.getBlockPos().getZ(), worldPosition.getX() - v.getBlockPos().getX());
    }

    /** The world ran on while the arena was unloaded: whoever is overdue keeps its marks and warning, and the squads after it their places behind. */
    private void holdArrivals(long now) {
        long first = Long.MAX_VALUE;
        for (Arrival a : arrivals) first = Math.min(first, a.marked());
        if (first < now) shiftArrivals(now - first);
    }

    private void shiftArrivals(long by) {
        arrivals.replaceAll(a -> new Arrival(a.entity(), a.at(), a.marked() + by, a.lands() + by, a.lead()));
        sync();
    }

    /** Brings in every creature whose time has come. */
    private void arrive(ServerLevel sl, long now) {
        List<Arrival> due = new ArrayList<>();
        arrivals.removeIf(a -> now >= a.lands() && due.add(a));
        if (now % 2 == 0) for (Arrival a : arrivals) if (now >= a.marked()) stir(sl, a, now);
        if (due.isEmpty()) return;
        List<ServerPlayer> fighters = arenaPlayers(sl);
        for (Arrival a : due) bringIn(sl, a, fighters);
        sync();
    }

    /**
     * A ceiling is a place to dodge to, not to sit a wave out: a fighter who hangs head-down through a fight loses their hold
     * after {@code dungeons.hangSeconds}. For the last stretch the sparks that hold them stream off toward the floor.
     */
    private void shedHangers(ServerLevel sl, long now) {
        int hold = DungeonConfig.hangTicks();
        List<ServerPlayer> fighters = arenaPlayers(sl);
        hanging.keySet().removeIf(id -> fighters.stream().noneMatch(p -> p.getUUID().equals(id) && Upfall.headDown(p)));
        if (hold <= 0) return;
        for (ServerPlayer p : fighters) {
            if (!Upfall.headDown(p)) continue;
            long left = hanging.computeIfAbsent(p.getUUID(), k -> now) + hold - now;
            if (left > 40) continue;
            for (int i = 0; i < 4; i++)
                sl.sendParticles(ModWeather.VOID_SPARK.get(), p.getX() + (sl.random.nextDouble() - 0.5) * 1.4, p.getY() + sl.random.nextDouble() * p.getBbHeight(),
                        p.getZ() + (sl.random.nextDouble() - 0.5) * 1.4, 0, 0, -0.2, 0, 1);
            if (left > 40 - DungeonConfig.hazardTicks()) sl.playSound(null, p.blockPosition(), ModSounds.HAZARD_ARM.get(), SoundSource.BLOCKS, 1.0F, ModSounds.armPitch(40));
            if (left > 0) continue;
            hanging.remove(p.getUUID());
            Upfall.letGo(p, DungeonConfig.hangRestTicks());
            sl.playSound(null, p.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    /** Where a creature is about to step out: the ground shivers, and sparks of the void are drawn up out of it, faster as it nears; more of both for a leader. */
    private void stir(ServerLevel sl, Arrival a, long now) {
        double f = Math.min(1, (now - a.marked()) / (double) Math.max(1, a.lands() - a.marked())), r = a.lead() ? 1.6 : 0.9;
        net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.atBottomCenterOf(a.at());
        Stir.shake(sl, at, r, 0.3 + 0.7 * f);
        for (int i = 0; i < (a.lead() ? 10 : 6); i++) {
            double turn = sl.random.nextDouble() * Math.PI * 2, out = r * (0.3 + 0.7 * sl.random.nextDouble());
            double dx = Math.cos(turn) * out, dz = Math.sin(turn) * out;
            // no count: the three offsets are its velocity, in to the middle and up
            sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x + dx, at.y + 0.1, at.z + dz, 0, -dx * 0.04, 0.03 + 0.07 * f, -dz * 0.04, 1);
        }
    }

    /** Brings in every creature of the wave still to come at once (game tests). */
    public void arriveNow(ServerLevel sl) {
        arrive(sl, Long.MAX_VALUE);
    }

    /** With the squads that came down, the next one need not wait out its time: its marks show now. */
    private void hurryNextSquad(long now) {
        long next = Long.MAX_VALUE;
        for (Arrival a : arrivals) next = Math.min(next, a.marked());
        if (next == Long.MAX_VALUE || next <= now) return;
        shiftArrivals(now - next);
    }

    private void bringIn(ServerLevel sl, Arrival a, List<ServerPlayer> fighters) {
        EntityType<?> type = EntityType.byString(a.entity()).orElse(null);
        Entity e = type == null ? null : type.create(sl);
        if (e == null) return;
        BlockPos at = a.at();
        // It steps out facing the core.
        float yaw = (float) Math.toDegrees(Math.atan2(worldPosition.getZ() - at.getZ(), worldPosition.getX() - at.getX())) - 90F;
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        if (e instanceof Mob m) {
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(at), MobSpawnType.TRIAL_SPAWNER, null);
            m.setPersistenceRequired();
        }
        if (e instanceof LivingEntity le) {
            raise(le, Attributes.MAX_HEALTH, WAVE_HEALTH, DungeonConfig.waveHealthBonus());
            if (run.keyed()) raise(le, Attributes.MAX_HEALTH, KEYED_HEALTH, DungeonConfig.keyedHealthBonus());
            if (a.lead()) {
                raise(le, Attributes.MAX_HEALTH, LEAD, DungeonConfig.leadHealthBonus());
                raise(le, Attributes.SCALE, LEAD, DungeonConfig.leadScaleBonus());
                raise(le, Attributes.ATTACK_DAMAGE, LEAD, DungeonConfig.leadDamageBonus());
            }
            le.setHealth(le.getMaxHealth());
        }
        e.addTag(MOB_TAG);
        if (a.lead()) e.addTag(LEAD_TAG);
        e.getPersistentData().putLong(CORE_KEY, worldPosition.asLong());
        e.getPersistentData().putInt(WAVE_KEY, run.wave());
        mobs.add(e.getUUID()); // before it joins, so creatureJoined keeps it
        if (!sl.addFreshEntity(e)) {
            mobs.remove(e.getUUID());
            return;
        }
        if (a.lead()) lead = e.getUUID();
        Stir.burst(sl, e.position(), 0, a.lead() ? 1.6 : 0.9, a.lead() ? 1 : 0.6);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + 0.5, e.getZ(), a.lead() ? 40 : 16, 0.3, 0.5, 0.3, 0.05);
        sl.playSound(null, at, ModSounds.TRIAL_CORE_SUMMON.get(), SoundSource.HOSTILE, 1.0F, a.lead() ? 0.6F : 1.0F);
        aim(e, fighters);
    }

    private static void raise(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, ResourceLocation id, double by) {
        var attr = e.getAttribute(what);
        if (attr != null && by > 0) attr.addOrReplacePermanentModifier(new AttributeModifier(id, by, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    /** The wave's leader is down: the rest falter, weak and slow for a while. */
    private void leaderFell(ServerLevel sl) {
        lead = null;
        int ticks = DungeonConfig.loseHeartTicks();
        List<Entity> rest = liveMobs();
        if (ticks <= 0 || rest.isEmpty()) return;
        for (Entity e : rest)
            if (e instanceof LivingEntity le) {
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, ticks));
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
            }
        sl.playSound(null, worldPosition, ModSounds.TRIAL_CORE_LEAD_DOWN.get(), SoundSource.HOSTILE, 1.2F, 1.0F);
        for (ServerPlayer p : arenaPlayers(sl)) p.sendSystemMessage(Component.translatable("message.endoverhaul.dungeon.leader_down"));
    }

    /** A thin ring of star-gold over the leader's head: the one to bring down first. */
    private void crown(ServerLevel sl) {
        Entity e = lead == null ? null : sl.getEntity(lead);
        if (e == null || !e.isAlive()) return;
        double r = e.getBbWidth() * 0.45 + 0.1, y = e.getY() + e.getBbHeight() + 0.25;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            sl.sendParticles(CROWN, e.getX() + Math.cos(a) * r, y, e.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** The block a creature would stand in at column (x, z) of the arena, or null. */
    private BlockPos standing(ServerLevel sl, int x, int z) {
        for (int y = worldPosition.getY() + 4; y >= worldPosition.getY() - 4; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (open(sl, p)) return p;
        }
        return null;
    }

    /** Two blocks of air over a floor. */
    private static boolean open(ServerLevel sl, BlockPos p) {
        return sl.getBlockState(p).isAir() && sl.getBlockState(p.above()).isAir() && sl.getBlockState(p.below()).isFaceSturdy(sl, p.below(), Direction.UP);
    }

    /** Finds where in the arena one can walk to from the core, as it stands now. */
    private void look(ServerLevel sl) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        footing = ArenaFooting.from((x, y, z) -> {
            m.setWithOffset(worldPosition, x, y, z);
            var shape = sl.getBlockState(m).getCollisionShape(sl, m);
            if (shape.isEmpty()) return Double.NaN;
            for (int up = 1; up <= 2; up++) {
                m.setWithOffset(worldPosition, x, y + up, z);
                if (!sl.getBlockState(m).getCollisionShape(sl, m).isEmpty()) return Double.NaN;
            }
            return y + shape.max(Direction.Axis.Y);
        }, spawnMax() + 5, 5);
        // a core shut in, or on a rock of its own: a creature may come in wherever it can stand
        int min = spawnMin();
        if (footing.stream().filter(c -> c.x() * c.x() + c.z() * c.z() >= min * min).count() < LEAST_FOOTING) footing = java.util.Set.of();
    }

    /** The highest spot in a column that is {@link #open} and that one can walk to from the core, or null. */
    private BlockPos reached(ServerLevel sl, int x, int z) {
        if (footing == null) look(sl);
        if (footing.isEmpty()) return standing(sl, x, z);
        for (int y = 4; y >= -4; y--) {
            if (!footing.contains(new ArenaFooting.Cell(x - worldPosition.getX(), y - 1, z - worldPosition.getZ()))) continue;
            BlockPos p = new BlockPos(x, worldPosition.getY() + y, z);
            if (open(sl, p)) return p;
        }
        return null;
    }

    /** A standing spot in the arena ring round the core, or just over the core. */
    private BlockPos spawnSpot(ServerLevel sl) {
        int min = spawnMin(), max = spawnMax();
        for (int tries = 0; tries < 48; tries++) {
            double a = sl.random.nextDouble() * Math.PI * 2, r = min + sl.random.nextDouble() * (max - min);
            BlockPos p = reached(sl, worldPosition.getX() + (int) Math.round(Math.cos(a) * r), worldPosition.getZ() + (int) Math.round(Math.sin(a) * r));
            if (p != null) return p;
        }
        return worldPosition.above();
    }

    /** The standing spot nearest to (x, z) where a creature this big is clear of the steps round it, or any standing spot when there is none within four blocks. */
    private BlockPos roomy(ServerLevel sl, int x, int z, double wide, double tall) {
        BlockPos best = null;
        int near = Integer.MAX_VALUE;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                int d = dx * dx + dz * dz;
                if (d >= near) continue;
                BlockPos p = reached(sl, x + dx, z + dz);
                if (p == null || !sl.noCollision(net.minecraft.world.phys.AABB.ofSize(net.minecraft.world.phys.Vec3.atBottomCenterOf(p).add(0, tall / 2 + 0.01, 0), wide, tall, wide))) continue;
                near = d;
                best = p;
            }
        return best == null ? spawnSpot(sl) : best;
    }

    /** Levitation lets go of a fighter it has lifted too high over the arena. A drink that lifts them (it shows no bubbles) is their own business. */
    private void shedFloaters(ServerLevel sl) {
        int top = DungeonConfig.levitationTop();
        if (top <= 0) return;
        for (ServerPlayer p : arenaPlayers(sl)) {
            var lift = p.getEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            if (lift == null || !lift.isVisible() || p.getY() < worldPosition.getY() + top) continue;
            p.removeEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY(), p.getZ(), 10, 0.3, 0.1, 0.3, 0.02);
        }
    }

    /** A standing spot with level floor all round it, for a hole to be worn in; any standing spot when none turns up. */
    private BlockPos levelSpot(ServerLevel sl) {
        for (int tries = 0; tries < 24; tries++) {
            BlockPos p = spawnSpot(sl);
            boolean level = true;
            for (int dx = -1; dx <= 1 && level; dx++)
                for (int dz = -1; dz <= 1 && level; dz++) level = standing(sl, p.getX() + dx, p.getZ() + dz) instanceof BlockPos q && q.getY() == p.getY();
            if (level) return p;
        }
        return spawnSpot(sl);
    }

    /** Drops the fallen from the wave, brings strays back into the arena and keeps every creature on a fighter. */
    private void keepMobs(ServerLevel sl, List<ServerPlayer> fighters) {
        int leash = DungeonConfig.leashRadius();
        if (fighters.isEmpty()) approaches.clear(); // nobody to come closer to
        mobs.removeIf(id -> {
            Entity e = sl.getEntity(id);
            if (e == null || !e.isAlive()) return true;
            if (e.distanceToSqr(worldPosition.getCenter()) > (double) leash * leash || !fighters.isEmpty() && stuck(e, fighters, sl.getGameTime())) fetch(sl, e);
            aim(e, fighters);
            return false;
        });
        approaches.keySet().retainAll(mobs);
    }

    /** @param nearest the closest it has come to a fighter since {@code since}, when it last got closer or a blow last fell; @param seen when it last had one in sight */
    private record Approach(double nearest, long since, long seen) {}

    /**
     * Whether {@code e} has long neither fought nor come any closer to a fighter, out of sight of them all: behind a wall,
     * in a pit, lost. One that has them in sight (kited, stared at, missing its shots) gets {@link #IN_SIGHT} times as long.
     */
    private boolean stuck(Entity e, List<ServerPlayer> fighters, long now) {
        int limit = DungeonConfig.stuckTicks();
        if (limit <= 0) return false;
        double d = Double.MAX_VALUE;
        boolean sees = false;
        for (ServerPlayer p : fighters) {
            d = Math.min(d, p.distanceTo(e));
            sees |= e instanceof Mob m && m.getSensing().hasLineOfSight(p);
        }
        Approach a = approaches.get(e.getUUID());
        if (a == null || d < a.nearest() - 1) a = new Approach(d, now, now);
        else if (sees) a = new Approach(a.nearest(), a.since(), now);
        approaches.put(e.getUUID(), a);
        return now - a.seen() >= limit || now - a.since() >= (long) limit * IN_SIGHT;
    }

    private static final int IN_SIGHT = 4;

    /** Brings a wave creature back into the arena, beside the core. */
    private void fetch(ServerLevel sl, Entity e) {
        approaches.remove(e.getUUID());
        BlockPos near = spawnSpot(sl), at = roomy(sl, near.getX(), near.getZ(), e.getBbWidth(), e.getBbHeight());
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
        e.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        if (e instanceof Mob m) m.getNavigation().stop();
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + 0.5, e.getZ(), 16, 0.3, 0.5, 0.3, 0.05);
        sl.playSound(null, at, ModSounds.TRIAL_CORE_SUMMON.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /** The core {@code e} fights for while its run is on, or null. */
    private static TrialCoreBlockEntity coreOf(Entity e) {
        if (!(e.level() instanceof ServerLevel sl) || !e.getPersistentData().contains(CORE_KEY)) return null;
        BlockPos at = BlockPos.of(e.getPersistentData().getLong(CORE_KEY));
        return sl.isLoaded(at) && sl.getBlockEntity(at) instanceof TrialCoreBlockEntity core && core.run.phase() == TrialRun.Phase.ACTIVE
                && core.mobs.contains(e.getUUID()) ? core : null;
    }

    private static void aim(Entity e, List<ServerPlayer> fighters) {
        if (!(e instanceof Mob m) || fighters.isEmpty()) return;
        LivingEntity t = m.getTarget();
        if (t != null && t.isAlive() && !(t instanceof ServerPlayer sp && sp.isSpectator())) return;
        ServerPlayer near = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : fighters) {
            double d = p.distanceToSqr(m);
            if (d < bd) {
                bd = d;
                near = p;
            }
        }
        if (near == null || near.getAbilities().invulnerable) return;
        m.setTarget(near);
        if (m instanceof io.github.rowena151.endoverhaul.entity.Wyrm w) w.provoke(near); // a calm Wyrm fights no one, target or not
        if (m instanceof NeutralMob n) {
            n.setPersistentAngerTarget(near.getUUID());
            n.startPersistentAngerTimer();
        }
    }

    /** Whether {@code e} is a wave creature of this core. */
    private boolean ours(Entity e) {
        return e.getTags().contains(MOB_TAG) && e.getPersistentData().getLong(CORE_KEY) == worldPosition.asLong();
    }

    /** Whether the entities of every chunk a wave creature may be in (within the leash) are loaded. */
    private boolean arenaEntitiesLoaded(ServerLevel sl) {
        int leash = DungeonConfig.leashRadius() + 2;
        int x0 = (worldPosition.getX() - leash) >> 4, x1 = (worldPosition.getX() + leash) >> 4;
        int z0 = (worldPosition.getZ() - leash) >> 4, z1 = (worldPosition.getZ() + leash) >> 4;
        for (int cx = x0; cx <= x1; cx++)
            for (int cz = z0; cz <= z1; cz++)
                if (!sl.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) return false;
        return true;
    }

    /**
     * A wave creature was hurt by {@code attacker}: they fight in its core's run (and are owed by its vault on a clear).
     * Standing in the arena alone (or AFK) earns nothing.
     */
    public static void creatureHurt(Entity victim, Entity attacker) {
        if (!(attacker instanceof ServerPlayer p) || !victim.getTags().contains(MOB_TAG)) return;
        TrialCoreBlockEntity core = coreOf(victim);
        if (core != null) {
            core.approaches.remove(victim.getUUID());
            core.run.join(p.getUUID());
            core.setChanged();
        }
    }

    /** What comes out of a fallen wave creature (a burst cube's pieces, a Shellward's Shellless) strikes as hard as it did, without being part of the wave. */
    public static void passStrength(Entity from, Entity to) {
        if (from.getPersistentData().contains(WAVE_KEY)) to.getPersistentData().putInt(WAVE_KEY, from.getPersistentData().getInt(WAVE_KEY));
    }

    /**
     * A wave creature's blow (or bolt) on a player: harder with every wave, and part of it goes through armour, so good
     * gear helps without making the arena safe.
     */
    public static void creatureStrikes(LivingIncomingDamageEvent e) {
        Entity by = e.getSource().getEntity();
        if (by == null || !(e.getEntity() instanceof ServerPlayer) || !by.getPersistentData().contains(WAVE_KEY)) return;
        TrialCoreBlockEntity core = coreOf(by);
        if (core != null) core.approaches.remove(by.getUUID());
        e.setAmount((float) (e.getAmount() * (1 + DungeonConfig.waveDamageStep() * by.getPersistentData().getInt(WAVE_KEY))));
        float kept = (float) (1 - DungeonConfig.armorPierce());
        e.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, less) -> less * kept);
    }

    /**
     * A wave creature joins the level (spawned, or loaded back from disk): true if it should be dropped, because its core
     * is loaded and no longer fighting it (its run failed or moved on while it was unloaded), so creatures never leak out
     * of a finished run.
     */
    public static boolean strayCreature(Entity e) {
        if (!(e.level() instanceof ServerLevel sl) || !e.getTags().contains(MOB_TAG) || !e.getPersistentData().contains(CORE_KEY)) return false;
        BlockPos at = BlockPos.of(e.getPersistentData().getLong(CORE_KEY));
        if (!sl.isLoaded(at)) return false;
        if (!(sl.getBlockEntity(at) instanceof TrialCoreBlockEntity core)) return true;
        return core.run.phase() != TrialRun.Phase.ACTIVE || !core.mobs.contains(e.getUUID());
    }

    /** Whether a trial is being fought round {@code at}: what lives outside keeps out of it. Looks only at loaded chunks. */
    public static boolean foughtRound(ServerLevel sl, net.minecraft.world.phys.Vec3 at) {
        int r = DungeonConfig.arenaRadius();
        BlockPos p = BlockPos.containing(at);
        for (int cx = p.getX() - r >> 4; cx <= p.getX() + r >> 4; cx++)
            for (int cz = p.getZ() - r >> 4; cz <= p.getZ() + r >> 4; cz++) {
                net.minecraft.world.level.chunk.LevelChunk chunk = sl.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (net.minecraft.world.level.block.entity.BlockEntity be : chunk.getBlockEntities().values())
                    if (be instanceof TrialCoreBlockEntity core && core.run.phase() == TrialRun.Phase.ACTIVE && core.arena().contains(at)) return true;
            }
        return false;
    }

    private AABB arena() {
        int r = DungeonConfig.arenaRadius();
        return new AABB(worldPosition).inflate(r, r / 2.0 + 2, r);
    }

    /** Living players (not spectators) in the core's arena. */
    public List<ServerPlayer> arenaPlayers(ServerLevel sl) {
        return sl.getEntitiesOfClass(ServerPlayer.class, arena(), p -> p.isAlive() && !p.isSpectator());
    }

    private void setState(ServerLevel sl, TrialCoreBlock.CoreState s) {
        BlockState st = getBlockState();
        if (st.hasProperty(TrialCoreBlock.STATE) && st.getValue(TrialCoreBlock.STATE) != s) sl.setBlock(worldPosition, st.setValue(TrialCoreBlock.STATE, s), 3);
    }

    // ---------------------------------------------------------------- to clients

    /** Tells the clients round the block: what they draw follows this data ({@code client.TrialCoreRenderer}). */
    private void sync() {
        setChanged();
        if (level instanceof ServerLevel sl) sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.remove("mobs"); // the clients have no use for these
        tag.remove("fighters");
        tag.putInt("runTicks", DungeonConfig.runTicks()); // the server's own: the light in the cage is measured against it
        tag.put("hazards", hazards.write());
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("phase", run.phase().name());
        tag.putInt("wave", run.wave());
        tag.putInt("waves", run.waves());
        tag.putLong("endsAt", run.endsAt());
        tag.putLong("restsUntil", run.restsUntil());
        tag.putBoolean("keyed", run.keyed());
        tag.putString("theme", theme);
        tag.putBoolean("cleared", cleared);
        if (ground != null) tag.putString("ground", ground);
        tag.putBoolean("wild", wild);
        tag.putInt("reach", reach);
        tag.putBoolean("second", second);
        if (ownVault != null) tag.putLong("vault", ownVault.asLong());
        tag.putLong("nextWaveAt", nextWaveAt);
        tag.putLong("lastFighterSeen", lastFighterSeen);
        ListTag f = new ListTag();
        for (UUID id : run.fighters()) f.add(NbtUtils.createUUID(id));
        tag.put("fighters", f);
        ListTag m = new ListTag();
        for (UUID id : mobs) m.add(NbtUtils.createUUID(id));
        tag.put("mobs", m);
        ListTag in = new ListTag();
        for (Arrival a : arrivals) {
            CompoundTag e = new CompoundTag();
            e.putString("entity", a.entity());
            e.putLong("at", a.at().asLong());
            e.putLong("marked", a.marked());
            e.putLong("lands", a.lands());
            e.putBoolean("lead", a.lead());
            in.add(e);
        }
        tag.put("arrivals", in);
        if (lead != null) tag.putUUID("lead", lead);
        ListTag c = new ListTag();
        run.cooldowns().forEach((id, until) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("player", id);
            e.putLong("until", until);
            c.add(e);
        });
        tag.put("cooldowns", c);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("hazards")) { // a client's update tag: what only it needs
            hazards.read(tag.getCompound("hazards"));
            runTicks = tag.getInt("runTicks");
        }
        ground = tag.contains("ground") ? tag.getString("ground") : null;
        wild = tag.getBoolean("wild");
        reach = tag.getInt("reach");
        second = tag.getBoolean("second");
        ownVault = tag.contains("vault") ? BlockPos.of(tag.getLong("vault")) : null;
        TrialRun.Phase phase;
        try {
            phase = TrialRun.Phase.valueOf(tag.getString("phase"));
        } catch (IllegalArgumentException e) {
            phase = TrialRun.Phase.IDLE;
        }
        Set<UUID> fighters = new LinkedHashSet<>();
        for (Tag t : tag.getList("fighters", Tag.TAG_INT_ARRAY)) fighters.add(NbtUtils.loadUUID(t));
        Map<UUID, Long> cooldowns = new HashMap<>();
        for (Tag t : tag.getList("cooldowns", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            if (e.hasUUID("player")) cooldowns.put(e.getUUID("player"), e.getLong("until"));
        }
        run.restore(phase, tag.getInt("wave"), tag.getInt("waves"), tag.getLong("endsAt"), tag.getLong("restsUntil"), tag.getBoolean("keyed"), fighters, cooldowns);
        theme = tag.getString("theme");
        cleared = tag.getBoolean("cleared");
        nextWaveAt = tag.contains("nextWaveAt") ? tag.getLong("nextWaveAt") : -1;
        lastFighterSeen = tag.getLong("lastFighterSeen");
        mobs.clear();
        for (Tag t : tag.getList("mobs", Tag.TAG_INT_ARRAY)) mobs.add(NbtUtils.loadUUID(t));
        arriving = 0;
        arrivals.clear();
        for (Tag t : tag.getList("arrivals", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            arrivals.add(new Arrival(e.getString("entity"), BlockPos.of(e.getLong("at")), e.getLong("marked"), e.getLong("lands"), e.getBoolean("lead")));
        }
        lead = tag.hasUUID("lead") ? tag.getUUID("lead") : null;
    }
}
