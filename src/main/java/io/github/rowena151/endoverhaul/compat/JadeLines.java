package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.moth.MothCocoonBlock;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.block.GuardedVaultBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * More Jade lines (polish pass): what a Rift Gate, Void Well, End Respawn Anchor and Guarded Vault are doing, from their
 * block states; a Tear Frog's colour, whether a Void Drifter can carry a rider, and whether a Lith is docked.
 * Registered by {@link JadeCompat}; nothing else refers to it, so Jade stays optional.
 */
final class JadeLines {
    private JadeLines() {}

    private static void grey(ITooltip t, String key, Object... args) {
        JadeText.add(t, Component.translatable("jade.endoverhaul." + key, args).withStyle(ChatFormatting.GRAY));
    }

    enum Blocks implements IBlockComponentProvider {
        RIFT_GATE("rift_gate"), VOID_WELL("void_well"), VAULT("guarded_vault"), VAULT_OPENS("vault_opens"), COCOON("moth_cocoon");

        private final ResourceLocation uid;

        Blocks(String id) {
            this.uid = EndOverhaul.id(id);
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            switch (this) {
                case RIFT_GATE -> {
                    if (s.hasProperty(RiftGateBlock.CRACKS) && s.getValue(RiftGateBlock.CRACKS) > 0) // the same words as on the item
                        JadeText.add(t, Component.translatable("tooltip.endoverhaul.rift.cracks." + s.getValue(RiftGateBlock.CRACKS)).withStyle(ChatFormatting.GRAY));
                    // Chained only on the dragon's side: the Eyrie half shows chains, its satellite half is bound but open.
                    // The arrival room's sealed gate to the dragon says so itself (RiftInfo), not that it is chained on the dragon's side.
                    if (a.getServerData().getBoolean("Sealed")) {}
                    else if (s.hasProperty(RiftGateBlock.CHAINED) && s.getValue(RiftGateBlock.CHAINED)) grey(t, "rift.chained");
                    else if (s.hasProperty(RiftGateBlock.BOUND) && s.getValue(RiftGateBlock.BOUND)) grey(t, "rift.one_way");
                    if (s.hasProperty(RiftGateBlock.ASLEEP) && s.getValue(RiftGateBlock.ASLEEP)) grey(t, "rift.asleep");
                }
                case VOID_WELL -> {
                    if (s.hasProperty(VoidWellBlock.FULL)) grey(t, s.getValue(VoidWellBlock.FULL) ? "well.full" : "well.empty");
                }
                case VAULT -> {
                    if (s.hasProperty(GuardedVaultBlock.SEALED)) grey(t, s.getValue(GuardedVaultBlock.SEALED) ? "vault.sealed" : "vault.open");
                }
                case COCOON -> grey(t, s.getValue(MothCocoonBlock.STAGE) == MothCocoonBlock.OPEN ? "cocoon.open" : s.getValue(MothCocoonBlock.LIT) ? "cocoon.growing" : "cocoon.quiet",
                        s.getValue(MothCocoonBlock.STAGE) + 1, MothCocoonBlock.OPEN);
                // What opens it: one line per kind of vault, so the five never read alike.
                case VAULT_OPENS -> grey(t, "vault_opens." + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
            }
        }

        @Override
        public ResourceLocation getUid() {
            return uid;
        }
    }

    /**
     * Where one of a satellite's extra Rift Gates leads (gates-say-what-they-are, 2026-12-19): the Keeper's waystone says
     * it reaches a Threshold Keeper's hall, the others a shrine or crypt further out; a far half says it leads back. The
     * server works it out from the half's ref (the plan is pure, cached); clients don't have the lattice.
     */
    enum RiftInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.block.RiftGateBlockEntity be) || be.pair() == null) return;
            if (!(a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl)) return;
            if (be.lattice() != null) {
                // A satellite's own link: its arrival-room half says it is the way to the dragon, and whether it is sealed.
                if (be.side() != io.github.rowena151.endoverhaul.rift.RiftNetwork.SATELLITE_SIDE) return;
                data.putString("Leads", "dragon");
                io.github.rowena151.endoverhaul.rift.RiftRegistry.network(sl.getServer()).pair(be.pair())
                        .filter(p -> io.github.rowena151.endoverhaul.rift.RiftGates.sealed(p, be.side()))
                        .ifPresent(p -> data.putBoolean("Sealed", true));
                return;
            }
            if (be.extra() == null) return;
            // From the pair, so a pair whose other half a player has moved says nothing it no longer is.
            // A gate nobody has touched has no pair there yet, and still stands where world gen set it.
            boolean known = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(sl.getServer()).pair(be.pair()).isPresent();
            String leads = known ? io.github.rowena151.endoverhaul.rift.RiftGates.leads(sl.getServer(), new io.github.rowena151.endoverhaul.rift.RiftGates.Ref(be.pair(), be.side()))
                    : io.github.rowena151.endoverhaul.rift.RiftGates.leads(sl.getServer(), be.extra(), be.side());
            if (leads != null) data.putString("Leads", leads);
            var dungeon = "dungeon".equals(leads) ? io.github.rowena151.endoverhaul.rift.RiftGates.dungeon(sl.getServer(), be.extra()) : null;
            if (dungeon != null) data.putString("Dungeon", net.minecraft.network.chat.Component.Serializer.toJson(dungeon, sl.registryAccess()));
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (d.contains("Dungeon")) grey(t, "rift.leads.dungeon_named", net.minecraft.network.chat.Component.Serializer.fromJson(d.getString("Dungeon"), a.getLevel().registryAccess()));
            else if (d.contains("Leads")) grey(t, "rift.leads." + d.getString("Leads"));
            if (d.getBoolean("Sealed")) grey(t, "rift.sealed");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("rift_gate_leads");
        }
    }

    /** A Decaying City's shulker: it is still a Shulker, but its shell is cracked and seldom drops whole. */
    enum CrackedInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof net.minecraft.world.entity.monster.Shulker s && io.github.rowena151.endoverhaul.shellless.CrackedShells.cracked(s))
                grey(t, "shulker.cracked");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("cracked_shulker");
        }
    }

    /** A Chorus Nest or Hive: how many Crawlers are inside, of how many it holds (both the server's to tell). */
    enum HiveInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity hive)) return;
            data.putInt("Crawlers", hive.occupants());
            data.putInt("Max", io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerHiveCapacity());
            // A crafted hive: whether it tends a plant, and how far the weave under way has got (T11).
            if (!hive.natural() && a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) {
                net.minecraft.core.BlockPos target = hive.weaveTarget(sl);
                data.putBoolean("Tends", hive.tendedRoot(sl) != null);
                if (target != null && hive.weaveProgress(target) > 0)
                    data.putInt("Weave", hive.weaveProgress(target) * 100 / Math.max(1, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerWeaveTicks()));
                data.putBoolean("Charging", target != null && !io.github.rowena151.endoverhaul.crawler.Tending.isPlain(sl.getBlockState(target)));
            }
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (d.contains("Crawlers")) grey(t, "hive.crawlers", d.getInt("Crawlers"), d.getInt("Max"));
            BlockState s = a.getBlockState();
            if (s.hasProperty(io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.FULL) && s.getValue(io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.FULL))
                grey(t, "hive.full");
            if (d.contains("Weave")) grey(t, d.getBoolean("Charging") ? "hive.charge" : "hive.weave", d.getInt("Weave"));
            else if (d.contains("Tends") && !d.getBoolean("Tends")) grey(t, "hive.no_plant");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("chorus_hive");
        }
    }

    /** A chorus bud Crawlers charged: picked, it gives charged fruit. */
    enum ChargedBudInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            if (io.github.rowena151.endoverhaul.chorus.ChargedChorus.charged(a.getBlockState())) grey(t, "charged_chorus");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("charged_chorus");
        }
    }

    /** A Moth Roost or Crawler Sac: what is inside, whether shears work, and whether it is calm enough for them. */
    enum NestInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            // the server's config, which clients don't get
            data.putInt("Max", io.github.rowena151.endoverhaul.config.UnderConfig.roostCapacity());
            if (a.getBlock() instanceof io.github.rowena151.endoverhaul.under.MothRoostBlock)
                data.putBoolean("Calm", io.github.rowena151.endoverhaul.under.MothRoostBlock.calm(a.getLevel(), a.getPosition()));
            else if (a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl)
                data.putBoolean("Calm", io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.calm(sl, a.getPosition()));
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            CompoundTag d = a.getServerData();
            boolean full;
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.under.MothRoostBlock) {
                int dust = s.getValue(io.github.rowena151.endoverhaul.under.MothRoostBlock.DUST), most = io.github.rowena151.endoverhaul.under.MothRoostBlock.FULL_DUST;
                line(t, "moths", s.getValue(io.github.rowena151.endoverhaul.under.MothRoostBlock.MOTHS), d.contains("Max") ? d.getInt("Max") : 3);
                line(t, "dust", dust, most);
                full = dust >= most;
            } else {
                int eggs = s.getValue(io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.EGGS), most = io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.FULL;
                line(t, "eggs", eggs, most);
                full = eggs >= most;
            }
            if (full && d.contains("Calm")) grey(t, d.getBoolean("Calm") ? "nest.ready" : "nest.restless");
        }

        private static void line(ITooltip t, String what, int n, int most) {
            JadeText.add(t, Component.translatable("tooltip.endoverhaul.nest." + what, n, most).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("nest");
        }
    }

    /** What a Trial Core or Trial Vault means to the player looking at it (both sync what their renderers show). */
    enum TrialInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            java.util.UUID viewer = a.getPlayer().getUUID();
            long now = a.getLevel().getGameTime();
            if (a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity core) {
                var run = core.run();
                switch (core.look(viewer, now)) {
                    case READY -> grey(t, "trial_core.ready");
                    case FIGHTING -> grey(t, "trial_core.fighting");
                    case DONE -> {
                        long minutes = run.onCooldown(viewer, now) ? (run.cooldownLeft(viewer, now) + 1199) / 1200 : 0;
                        if (minutes >= 120) grey(t, "trial_core.done_hours", (minutes + 59) / 60);
                        else if (minutes > 0) grey(t, "trial_core.done", minutes);
                        else grey(t, "trial_core.cleared");
                    }
                    case RESTING -> grey(t, "trial_core.resting");
                }
            } else if (a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity vault)
                grey(t, "trial_vault." + vault.look(viewer, now).name().toLowerCase(java.util.Locale.ROOT));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("trial");
        }
    }

    /** Charge and pours toward the next charge; the limits are the server's config, which clients don't get. */
    enum AnchorInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            data.putInt("Max", io.github.rowena151.endoverhaul.config.EndOverhaulConfig.anchorMaxCharge());
            data.putInt("Per", io.github.rowena151.endoverhaul.config.EndOverhaulConfig.anchorMotesPerCharge());
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            CompoundTag d = a.getServerData();
            if (!d.contains("Max") || !s.hasProperty(EndRespawnAnchorBlock.CHARGE)) return;
            int charge = s.getValue(EndRespawnAnchorBlock.CHARGE), max = d.getInt("Max");
            grey(t, "anchor.charge", charge, max);
            if (charge == 0) grey(t, "anchor.empty");
            if (charge < max && s.hasProperty(EndRespawnAnchorBlock.MOTES) && s.getValue(EndRespawnAnchorBlock.MOTES) > 0) grey(t, "anchor.poured", s.getValue(EndRespawnAnchorBlock.MOTES), d.getInt("Per"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("end_respawn_anchor");
        }
    }

    /** How many Ender Pearls a Void Anchor holds, or that a signal has put a Ward Lantern out. */
    enum HomeInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.home.VoidAnchorBlock)
                grey(t, "void_anchor.pearls", s.getValue(io.github.rowena151.endoverhaul.home.VoidAnchorBlock.PEARLS), io.github.rowena151.endoverhaul.home.VoidAnchorBlock.MOST);
            else if (s.getBlock() instanceof io.github.rowena151.endoverhaul.boss.GreatShellBlock) {
                boolean crowned = io.github.rowena151.endoverhaul.boss.BossBlock.crowned(a.getLevel(), a.getPosition());
                grey(t, crowned ? "great_shell.crowned" : "great_shell.range", crowned ? io.github.rowena151.endoverhaul.config.BossConfig.shellBeaconRange() : io.github.rowena151.endoverhaul.config.BossConfig.shellRange());
            } else if (s.getBlock() instanceof io.github.rowena151.endoverhaul.boss.GatheredHeartBlock) {
                grey(t, s.getValue(io.github.rowena151.endoverhaul.boss.GatheredHeartBlock.FULL) ? "gathered_heart.full" : "gathered_heart.waits");
            } else if (s.getBlock() instanceof io.github.rowena151.endoverhaul.boss.WyrmStarBlock) {
                boolean crowned = io.github.rowena151.endoverhaul.boss.BossBlock.crowned(a.getLevel(), a.getPosition());
                grey(t, crowned ? "wyrm_star.crowned" : "wyrm_star.range", crowned ? io.github.rowena151.endoverhaul.config.BossConfig.starBeaconRange() : io.github.rowena151.endoverhaul.config.BossConfig.starRange());
            } else if (s.getBlock() instanceof io.github.rowena151.endoverhaul.home.WardLanternBlock && !io.github.rowena151.endoverhaul.home.WardLanternBlock.lit(s))
                grey(t, "ward_lantern.out");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("home");
        }
    }

    /** A Dragon Heart in a slain domain: how much life a Dragon Egg on it has seeded back (docs/04). */
    enum HeartInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) || sl.dimension() != net.minecraft.world.level.Level.END) return;
            var pos = a.getPosition();
            var d = io.github.rowena151.endoverhaul.domain.Domains.at(sl, pos.getX() + 0.5, pos.getZ() + 0.5);
            if (d == null || io.github.rowena151.endoverhaul.domain.Domains.living(sl, d)) return;
            data.putInt("Seed", (int) Math.floor(100 * io.github.rowena151.endoverhaul.domain.DomainSeeding.progress(sl, pos.getX() + 0.5, pos.getZ() + 0.5)));
            data.putBoolean("Seeding", io.github.rowena151.endoverhaul.domain.DomainSeeding.seeding(sl, pos) != null);
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (!d.contains("Seed")) return;
            if (d.getBoolean("Seeding")) grey(t, "dragon_heart.seeding", d.getInt("Seed"));
            else if (d.getInt("Seed") > 0) grey(t, "dragon_heart.seeded", d.getInt("Seed"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("dragon_heart");
        }
    }

    enum FrogInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof TearFrog f) grey(t, "tear_frog." + f.colour().id());
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("tear_frog");
        }
    }

    enum CubeInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.pond.TearCube c)) return;
            if (c.heldTears() > 0) grey(t, "tear_cube.tears", c.heldTears());
            if (c.heldWater() > 0) grey(t, "tear_cube.water", c.heldWater());
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("tear_cube");
        }
    }

    enum DrifterInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof VoidDrifter d)) return;
            grey(t, VoidDrifter.carries(d) ? "drifter.rideable" : "drifter.small");
            if (d.isChorusSaddled()) grey(t, "saddled");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("void_drifter");
        }
    }

    /** A Puffwisp (T20): what it does, and that its lead holder falls softly. */
    enum PuffwispInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.puffwisp.Puffwisp w)) return;
            grey(t, w.giant() ? "puffwisp.giant" : w.isLeashed() ? "puffwisp.tethered" : "puffwisp.wild");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("puffwisp");
        }
    }

    /** The Onlooker (docs/19): what it is about, and the XP this one eye carries (from the server). */
    enum OnlookerInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.onlooker.Onlooker o) data.putInt("Stray", o.stray());
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.onlooker.Onlooker)) return;
            grey(t, "onlooker.rule");
            CompoundTag d = a.getServerData();
            if (d.getInt("Stray") > 0) grey(t, "onlooker.stray", d.getInt("Stray"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("onlooker");
        }
    }

    /** The prey (2026-12-17): what each one is doing that matters (rolled up, resting on a flower, dug in). */
    enum PreyInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            switch (a.getEntity()) {
                case io.github.rowena151.endoverhaul.variant.GaleScutter s -> grey(t, s.curled() ? s.onGround() ? "scutter.curled" : "gale_scutter.flying" : "gale_scutter.wild");
                case io.github.rowena151.endoverhaul.variant.HushedScutter s -> grey(t, s.curled() ? "scutter.curled" : "hushed_scutter.wild");
                case io.github.rowena151.endoverhaul.prey.Scutter s -> grey(t, s.curled() ? "scutter.curled" : "scutter.wild");
                case io.github.rowena151.endoverhaul.prey.ChorusMoth m -> {
                    if (m.full()) grey(t, "chorus_moth.full");
                    else if (m.fed()) grey(t, "chorus_moth.fed", m.meals(), io.github.rowena151.endoverhaul.config.CocoonConfig.meals());
                    else grey(t, m.resting() ? "chorus_moth.resting" : "chorus_moth.wild");
                }
                case io.github.rowena151.endoverhaul.variant.StormShardmole m -> {
                    if (m.charged()) grey(t, "storm_shardmole.charged");
                    if (m.hanging()) grey(t, "storm_shardmole.hanging");
                    else if (m.burrowed()) grey(t, "shardmole.burrowed");
                    else if (!m.charged()) grey(t, m.rods() ? "storm_shardmole.wild" : "storm_shardmole.bare");
                }
                case io.github.rowena151.endoverhaul.prey.Shardmole m -> grey(t, m.burrowed() ? "shardmole.burrowed" : "shardmole.wild");
                default -> {
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("prey");
        }
    }

    /** Skyfish (docs/22): glide with a school and it carries you. */
    enum SkyfishInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.skylife.Skyfish f) grey(t, f.darting() ? "skyfish.scattered" : f.species().id() + ".rule");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("skyfish");
        }
    }

    /** The water kin (docs/21): what each does for you or to you. */
    enum WaterKinInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.waterkin.Tideray r) grey(t, r.resting() ? "tideray.resting" : "tideray.rule");
            else if (a.getEntity() instanceof io.github.rowena151.endoverhaul.waterkin.Bellfish b) grey(t, b.full() ? "bellfish.full" : "bellfish.spent");
            else if (a.getEntity() instanceof io.github.rowena151.endoverhaul.waterkin.Deepwisp) grey(t, "deepwisp.rule");
            else if (a.getEntity() instanceof io.github.rowena151.endoverhaul.waterkin.Reedlance l) grey(t, l.state() == io.github.rowena151.endoverhaul.waterkin.Reedlance.LURKS ? "reedlance.lurking" : "reedlance.rule");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("water_kin");
        }
    }

    /** The Keeper's companions (2026-12-17): a Shellward shut, open or standing guard; what a Chainbound Crawler is. */
    enum KeeperCompanionInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            switch (a.getEntity()) {
                case io.github.rowena151.endoverhaul.entity.Shellward w ->
                        grey(t, !w.isAwake() ? "shellward.dormant" : w.isOpen() ? "shellward.open" : "shellward.shut");
                case io.github.rowena151.endoverhaul.crawler.ChainboundCrawler c -> grey(t, "chainbound_crawler");
                case io.github.rowena151.endoverhaul.entity.ThresholdKeeper k -> {
                    if (k.syncedFighters() > 0) grey(t, "threshold_keeper.fighters", k.syncedFighters());
                }
                default -> {
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("keeper_companions");
        }
    }

    enum VaulterInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.entity.Vaulter v)) return;
            grey(t, v.isTame() ? "vaulter.tame" : "vaulter.wild");
            if (v.isTame() && v.isInSittingPose()) grey(t, "vaulter.sitting");
            if (v.isChorusSaddled()) grey(t, "saddled");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("vaulter");
        }
    }

    /** The Elder Wyrm (docs/19): wild or tamed, coiled to rest, or grounded where there is no breath to fly in (all synced). */
    enum ElderWyrmInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.elder.ElderWyrm w)) return;
            grey(t, w.isTame() ? "elder_wyrm.tame" : "elder_wyrm.wild");
            if (w.isTame() && w.isOrderedToSit()) grey(t, "elder_wyrm.resting");
            else if (!w.airworthy()) grey(t, "elder_wyrm.grounded");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("elder_wyrm");
        }
    }

    /** A Brewer's Cage (T17): whether it holds a Brewer (the crosshair stops at the bars, so Jade can't see the Brewer). */
    enum CageInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            if (a.getBlockState().getValue(io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.BROKEN)) grey(t, "brewer_cage.broken");
            else grey(t, io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.inside(a.getLevel(), a.getPosition()) != null ? "brewer_cage.holds" : "brewer_cage.empty");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("brewer_cage");
        }
    }

    enum LithInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (a.getEntity() instanceof Lith l) data.putInt("State", l.jadeState());
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof Lith l)) return;
            if (l.growth() < 1.0F) grey(t, "lith.growing", Math.round(l.growth() * 100));
            CompoundTag d = a.getServerData();
            if (!d.contains("State")) return;
            switch (d.getInt("State")) {
                case 0 -> grey(t, "lith.drifting");
                case 1 -> grey(t, "lith.docked");
                case 2 -> grey(t, "lith.limping");
                case 3 -> grey(t, "lith.wandering");
                case 4 -> grey(t, "lith.calling");
                default -> {}
            }
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("lith");
        }
    }

    /** A Shell Lift: shut, or for how long it lifts on the signal it has. Told from the redstone the client sees too. */
    enum ShellLiftInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            int signal = a.getLevel().getBestNeighborSignal(a.getPosition());
            if (signal <= 0) grey(t, "shell_lift.shut");
            else grey(t, "shell_lift.open", String.format(java.util.Locale.ROOT, "%.1f", io.github.rowena151.endoverhaul.shell.ShellLiftBlock.ticks(signal, io.github.rowena151.endoverhaul.config.ShellConfig.liftTicks()) / 20.0));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("shell_lift");
        }
    }

    /** How far a big crystal and those round it lighten: the same on either side, so nothing is asked of the server. */
    enum LightnessInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            double reach = io.github.rowena151.endoverhaul.gravity.Lightness.reachOf(a.getLevel(), a.getPosition());
            if (reach > 0) grey(t, "lightness", (int) Math.round(reach));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("lightness");
        }
    }

    /** A Lift Pad: what powers it (the domain, or how much stored XP) and how tall its column is. */
    enum LiftInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity pad)) return;
            data.putBoolean("Domain", pad.domainPowered());
            data.putInt("Xp", pad.storedXp());
            data.putInt("Column", pad.height());
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (!d.contains("Xp")) return;
            if (d.getBoolean("Domain")) grey(t, "lift.domain");
            else if (d.getInt("Xp") > 0) grey(t, "lift.xp", d.getInt("Xp"));
            else grey(t, "lift.off");
            grey(t, "lift.column", d.getInt("Column"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("lift_pad");
        }
    }

    /**
     * A Wyrm (T10): calm, resting curled in a hollow, warning, or angry (its state is synced); and whether it is tended,
     * hatched from an egg a player set down (the server's to tell; ticket E).
     */
    enum WyrmInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.entity.Wyrm w && w.isTended()) data.putBoolean("Tended", true);
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.entity.Wyrm w)) return;
            if (a.getServerData().getBoolean("Tended")) grey(t, "wyrm.tended");
            grey(t, switch (w.state()) {
                case io.github.rowena151.endoverhaul.entity.Wyrm.STATE_CURLED -> "wyrm.curled";
                case io.github.rowena151.endoverhaul.entity.Wyrm.STATE_WARNING -> "wyrm.warning";
                case io.github.rowena151.endoverhaul.entity.Wyrm.STATE_ANGRY -> "wyrm.angry";
                default -> "wyrm.calm";
            });
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("wyrm");
        }
    }

    /** A Void Altar (docs/10, T18): one overcharge left, or spent (it still binds Void enchantments). */
    enum AltarInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            if (s.hasProperty(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT))
                grey(t, s.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT) ? "void_altar.spent" : "void_altar.ready");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("void_altar");
        }
    }

    /** A cauldron or a Breathbloom of an Ingestor's culture: what is in it and how many bottles (both synced already). */
    enum CultureInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            if (!(a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.brewer.CultureCauldronBlockEntity be) || be.culture().isEmpty()) return;
            if (a.getBlock() instanceof io.github.rowena151.endoverhaul.brewer.CultureBloomBlock) grey(t, "culture_bloom", be.culture().getHoverName());
            else grey(t, "culture_cauldron", be.culture().getHoverName(), a.getBlockState().getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL), 3);
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("culture_cauldron");
        }
    }

    /** Steeped End Stone (Hoard Crystal, T-hoard): how much XP it holds of what it needs to set. */
    enum SteepedInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity be) data.putInt("Points", be.points());
            data.putInt("Need", io.github.rowena151.endoverhaul.hoard.HoardSteeping.need());
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (!d.contains("Points")) return;
            if (a.getBlockState().getValue(io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock.STAGE) == io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock.KEPT) {
                grey(t, "steeped.kept", d.getInt("Points"));
                return;
            }
            grey(t, "steeped.xp", d.getInt("Points"), d.getInt("Need"));
            grey(t, "steeped.pour");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("steeped_end_stone");
        }
    }

    /** A Hoard Crystal: what mining it gives (the server's config) and how many charges it holds. */
    enum HoardInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            data.putInt("Min", io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hoardCrystalXpMin());
            data.putInt("Max", io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hoardCrystalXpMax());
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (!d.contains("Max")) return;
            int charges = a.getBlockState().getValue(io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.CHARGES);
            grey(t, "hoard.charges", charges, io.github.rowena151.endoverhaul.hoard.HoardCharges.MAX);
            grey(t, "hoard.xp", charges * d.getInt("Min"), charges * d.getInt("Max"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("hoard_crystal");
        }
    }

    /**
     * A Hollow (gameplay audit ticket E): how far gone it is, and what would save it (a freed mote steadies it; led to
     * a well it is a First again). Fade and steadiness are synced.
     */
    enum HollowInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.hollow.Hollow h)) return;
            if (h.steady()) grey(t, "hollow.steady");
            else {
                grey(t, "hollow.fading", Math.round(100 * (1 - h.fade())));
                grey(t, "hollow.mote");
            }
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("hollow");
        }
    }

    /** A Peeled (ticket E): it can be led, and where to. Leashing is synced. */
    enum PeeledInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.peeled.Peeled p)) return;
            if (p instanceof io.github.rowena151.endoverhaul.variant.HushedPeeled && !p.isLeashed()) grey(t, "hushed_peeled.listens");
            grey(t, p.isLeashed() ? "peeled.led" : "peeled.lead");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("peeled");
        }
    }

    /** The Stilled: what holds it, or that it is free to be led. */
    enum StilledInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.stilled.Stilled s) grey(t, s.isFree() ? "stilled.free" : "stilled.held");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("stilled");
        }
    }

    /** The Yoked: what breaks its irons; then how much it carries, and what a hand does. */
    enum YokedInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.yoked.Yoked y)) return;
            grey(t, !y.isOpen() ? "yoked.held" : y.isKneeling() ? "yoked.kneeling" : "yoked.free");
            if (y.isOpen()) JadeText.add(t, Component.translatable("jade.endoverhaul.yoked.load", y.carried(), io.github.rowena151.endoverhaul.config.YokedConfig.packSlots()).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("yoked");
        }
    }

    /** The Knucklebone: what brings it out, and whether it wants a new house. */
    enum KnuckleboneInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.boneshoals.Knucklebone k)) return;
            if (k instanceof io.github.rowena151.endoverhaul.variant.EggshellKnucklebone e && e.inEgg()) grey(t, "eggshell_knucklebone.egg");
            if (k.shut()) grey(t, "knucklebone.shut");
            grey(t, k.moving() ? "knucklebone.moving" : k.ready() ? "knucklebone.ready" : "knucklebone.settled");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("knucklebone");
        }
    }

    /** The Great Crab: when to hit it. */
    enum GreatCrabInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.boss.GreatCrab c) grey(t, c.open() ? "great_crab.open" : c.shut() ? "great_crab.shut" : "great_crab.front");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("great_crab");
        }
    }

    /** The Gathered: what it goes by, and when to hit it. */
    enum TheGatheredInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.boss.TheGathered g)
                grey(t, g.open() ? "the_gathered.open" : g.act() == io.github.rowena151.endoverhaul.boss.TheGathered.HUSH ? "the_gathered.hush" : "the_gathered.hears");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("the_gathered");
        }
    }

    /** The True Wyrm: where to hit it. */
    enum TrueWyrmInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            var e = a.getEntity() instanceof io.github.rowena151.endoverhaul.boss.WyrmPart p ? p.getParent() : a.getEntity();
            if (!(e instanceof io.github.rowena151.endoverhaul.boss.TrueWyrm w)) return;
            if (w.burning() > 0) grey(t, "true_wyrm.stars", w.burning());
            else grey(t, "true_wyrm.dark");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("true_wyrm");
        }
    }

    /** The Rasp: what it is good for, and how much it has eaten to work on. */
    enum RaspInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.rasp.Rasp r) grey(t, switch (r.mode()) {
                case io.github.rowena151.endoverhaul.rasp.Rasp.SCRAPING -> "rasp.scraping";
                case io.github.rowena151.endoverhaul.rasp.Rasp.GROOMING -> r.host() instanceof io.github.rowena151.endoverhaul.skylife.Skyfish ? "rasp.riding"
                        : r.host() instanceof net.minecraft.world.entity.animal.armadillo.Armadillo ? "rasp.scute" : "rasp.grooming";
                default -> r.meal() > 0 ? "rasp.fed" : "rasp.hungry";
            });
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("rasp");
        }
    }

    /** The Wick: how to open its cage, and what a hand does after that. Whose it is stays its own business. */
    enum WickInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.wick.Wick w) grey(t, !w.isOpen() ? "wick.caged" : w.isResting() ? "wick.resting" : "wick.free");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("wick");
        }
    }

    /** A tuned Chime Crawler: that it is somebody's, and what it does. */
    enum ChimeCrawlerInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.under.ChimeCrawler c && c.isTuned()) grey(t, "chime_crawler.tuned");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("chime_crawler");
        }
    }

    /** A Wyrm Shadow (audit 2 ticket E): where it comes from and what keeps it off. */
    enum WyrmShadowInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.entity.WyrmShadow s) grey(t, s.isGuard() ? "wyrm_shadow.guard" : "wyrm_shadow.cast");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("wyrm_shadow");
        }
    }

    /** An Aberrant Enderman (audit 2 ticket E): its tell while it marks a blink, and the opening a dodged one leaves (mood is synced). */
    enum AberrantInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant ab)) return;
            grey(t, switch (ab.mood()) {
                case io.github.rowena151.endoverhaul.aberrant.Aberrant.MARKING -> "aberrant.marking";
                case io.github.rowena151.endoverhaul.aberrant.Aberrant.DAZED -> "aberrant.dazed";
                case io.github.rowena151.endoverhaul.aberrant.Aberrant.WAILING -> "aberrant.wailing";
                default -> "aberrant.hunts";
            });
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("aberrant");
        }
    }

    /** A Brood Heart: whose nest it keeps, and how long until the next one comes (the server's to tell). */
    enum BroodHeartInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl)) return;
            var pulse = io.github.rowena151.endoverhaul.home.Homes.get(sl).pulse(sl, a.getPosition());
            data.putString("Owner", pulse.owner().getSerializedName());
            long wait = a.getBlockState().getValue(io.github.rowena151.endoverhaul.home.BroodHeartBlock.KIND).returnTicks();
            data.putInt("Days", (int) Math.ceil((1 - pulse.near()) * wait / 24000.0));
            var young = io.github.rowena151.endoverhaul.home.BroodGifts.says(sl, a.getPosition());
            if (young == null) return;
            data.putString("Young", young.key());
            data.putInt("YoungA", young.a());
            data.putInt("YoungB", young.b());
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            Component kind = Component.translatable("brood_heart.endoverhaul." + a.getBlockState().getValue(io.github.rowena151.endoverhaul.home.BroodHeartBlock.KIND).getSerializedName());
            if (!d.contains("Owner")) return;
            String owner = d.getString("Owner");
            if (owner.equals("waiting")) grey(t, d.getInt("Days") <= 1 ? "brood_heart.soon" : "brood_heart.waiting", kind, d.getInt("Days"));
            else grey(t, "brood_heart." + owner, kind);
            if (d.contains("Young")) grey(t, "brood_heart." + d.getString("Young"), d.getInt("YoungA"), d.getInt("YoungB"));
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("brood_heart");
        }
    }

    /** A young one of the Family creatures: how long until it is grown. A grown one that was fed: it looks for a mate. */
    enum FamilyInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            var f = io.github.rowena151.endoverhaul.family.Family.of(a.getEntity());
            if (f == null) return;
            if (f.age() != 0) data.putInt("Age", f.age());
            if (f.inLove()) data.putBoolean("Love", true);
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (d.getInt("Age") < 0) grey(t, "family.young", (-d.getInt("Age") + 1199) / 1200);
            else if (d.getBoolean("Love")) grey(t, "family.love");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("family");
        }
    }

    /** A Wyrm Egg (ticket E): its cracks, and whether it is warm enough to go on (the server's to tell). */
    enum WyrmEggInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl)
                data.putBoolean("Warm", io.github.rowena151.endoverhaul.entity.WyrmEggBlock.warm(sl, a.getPosition()));
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            BlockState s = a.getBlockState();
            if (s.hasProperty(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.HATCH))
                grey(t, "wyrm_egg.cracks", s.getValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.HATCH), io.github.rowena151.endoverhaul.entity.WyrmEggBlock.MAX_HATCH + 1);
            if (s.getOptionalValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.TENDED).orElse(false)) grey(t, "wyrm_egg.tended");
            CompoundTag d = a.getServerData();
            if (d.contains("Warm")) grey(t, d.getBoolean("Warm") ? "wyrm_egg.warm" : "wyrm_egg.cold");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("wyrm_egg");
        }
    }

    /** A young dragon (ticket E): fed lately and calm, or skittish (fed by a player creeping up with its food). */
    enum YoungDragonInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.young.YoungDragon d) data.putBoolean("Calm", d.isCalm());
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (d.contains("Calm")) grey(t, d.getBoolean("Calm") ? "young_dragon.calm" : "young_dragon.skittish");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("young_dragon");
        }
    }

    /** A Sky Dragon: whether it is calm, perched or on the hunt. */
    enum SkyDragonInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d)
                grey(t, d.mode() == io.github.rowena151.endoverhaul.skylife.SkyDragon.ASLEEP ? "sky_dragon.asleep" : d.mode() == io.github.rowena151.endoverhaul.skylife.SkyDragon.FEEDING ? "sky_dragon.feeding" : d.mode() == io.github.rowena151.endoverhaul.skylife.SkyDragon.HOMING ? "sky_dragon.homing" : d.isPerched() ? "sky_dragon.perched" : d.isHunting() ? "sky_dragon.hunting" : "sky_dragon.calm");
        }

        @Override
        public ResourceLocation getUid() {
            return EndOverhaul.id("sky_dragon");
        }
    }
}
