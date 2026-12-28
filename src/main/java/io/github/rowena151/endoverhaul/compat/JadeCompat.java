package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.MarrowBoneBlock;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.alchemy.Potion;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade hover lines (docs/14): the End Brewer's potion and progress, a Breath Grazer's orbs, a Drift Crystal's field.
 * Jade finds this class by its annotation and only when it is installed; nothing else in the mod refers to it.
 */
@WailaPlugin
public class JadeCompat implements IWailaPlugin {
    private static final ResourceLocation BREWER = EndOverhaul.id("brewer"), GRAZER = EndOverhaul.id("grazer"), DRIFT = EndOverhaul.id("drift_crystal"),
            BUD = EndOverhaul.id("shelf_crystal_bud"),
            BLOOM = EndOverhaul.id("breathbloom"), POD = EndOverhaul.id("pulse_pod"), MARROW = EndOverhaul.id("marrow_bone"), BREATH_BONE = EndOverhaul.id("breath_bone");

    @Override
    public void register(IWailaCommonRegistration r) {
        r.registerEntityDataProvider(BrewerInfo.INSTANCE, EndBrewer.class);
        r.registerEntityDataProvider(GrazerInfo.INSTANCE, BreathGrazer.class);
        r.registerBlockDataProvider(DriftInfo.INSTANCE, DriftCrystalBlock.class);
        r.registerBlockDataProvider(BudInfo.INSTANCE, io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock.class);
        r.registerEntityDataProvider(JadeLines.LithInfo.INSTANCE, io.github.rowena151.endoverhaul.lith.Lith.class);
        r.registerEntityDataProvider(JadeLines.OnlookerInfo.INSTANCE, io.github.rowena151.endoverhaul.onlooker.Onlooker.class);
        r.registerBlockDataProvider(JadeLines.AnchorInfo.INSTANCE, io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock.class);
        r.registerBlockDataProvider(JadeLines.HiveInfo.INSTANCE, io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.class);
        r.registerBlockDataProvider(JadeLines.NestInfo.INSTANCE, io.github.rowena151.endoverhaul.under.MothRoostBlock.class);
        r.registerBlockDataProvider(JadeLines.NestInfo.INSTANCE, io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.class);
        r.registerBlockDataProvider(JadeLines.RiftInfo.INSTANCE, io.github.rowena151.endoverhaul.block.RiftGateBlock.class);
        r.registerBlockDataProvider(JadeLines.LiftInfo.INSTANCE, io.github.rowena151.endoverhaul.lift.LiftPadBlock.class);
        r.registerBlockDataProvider(JadeLines.HeartInfo.INSTANCE, io.github.rowena151.endoverhaul.block.DragonHeartBlock.class);
        r.registerBlockDataProvider(WellAgeJade.INSTANCE, io.github.rowena151.endoverhaul.block.WellHeartBlock.class);
        r.registerBlockDataProvider(JadeLines.SteepedInfo.INSTANCE, io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock.class);
        r.registerBlockDataProvider(JadeLines.HoardInfo.INSTANCE, io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.Shardmole.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.ChorusMoth.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.boneshoals.Knucklebone.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.rasp.Rasp.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.skylife.Skyfish.class);
        r.registerEntityDataProvider(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.waterkin.WaterKin.class);
        r.registerBlockDataProvider(JadeLines.BroodHeartInfo.INSTANCE, io.github.rowena151.endoverhaul.home.BroodHeartBlock.class);
        r.registerBlockDataProvider(JadeLines.WyrmEggInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.WyrmEggBlock.class);
        r.registerEntityDataProvider(JadeLines.WyrmInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.Wyrm.class);
        r.registerEntityDataProvider(JadeLines.YoungDragonInfo.INSTANCE, io.github.rowena151.endoverhaul.young.YoungDragon.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration r) {
        r.registerEntityComponent(BrewerInfo.INSTANCE, EndBrewer.class);
        r.registerEntityComponent(GrazerInfo.INSTANCE, BreathGrazer.class);
        r.registerBlockComponent(DriftInfo.INSTANCE, DriftCrystalBlock.class);
        r.registerBlockComponent(BudInfo.INSTANCE, io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock.class);
        r.registerBlockComponent(BloomInfo.INSTANCE, io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.class);
        r.registerBlockComponent(PodInfo.INSTANCE, io.github.rowena151.endoverhaul.under.PulsePodBlock.class);
        r.registerBlockComponent(MarrowInfo.INSTANCE, MarrowBoneBlock.class);
        r.registerBlockComponent(BreathBoneInfo.INSTANCE, io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.RIFT_GATE, io.github.rowena151.endoverhaul.block.RiftGateBlock.class);
        r.registerBlockComponent(JadeLines.RiftInfo.INSTANCE, io.github.rowena151.endoverhaul.block.RiftGateBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.VOID_WELL, io.github.rowena151.endoverhaul.block.VoidWellBlock.class);
        r.registerBlockComponent(JadeLines.HomeInfo.INSTANCE, io.github.rowena151.endoverhaul.home.VoidAnchorBlock.class);
        r.registerBlockComponent(JadeLines.HomeInfo.INSTANCE, io.github.rowena151.endoverhaul.home.WardLanternBlock.class);
        r.registerBlockComponent(JadeLines.AnchorInfo.INSTANCE, io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock.class);
        r.registerBlockComponent(JadeLines.TrialInfo.INSTANCE, io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock.class);
        r.registerBlockComponent(JadeLines.TrialInfo.INSTANCE, io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock.class);
        r.registerBlockComponent(JadeLines.ChargedBudInfo.INSTANCE, io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.class);
        r.registerBlockComponent(JadeLines.ChargedBudInfo.INSTANCE, io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock.class);
        r.registerBlockComponent(JadeLines.HiveInfo.INSTANCE, io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.class);
        r.registerBlockComponent(JadeLines.NestInfo.INSTANCE, io.github.rowena151.endoverhaul.under.MothRoostBlock.class);
        r.registerBlockComponent(JadeLines.NestInfo.INSTANCE, io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.VAULT, io.github.rowena151.endoverhaul.block.GuardedVaultBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.VAULT_OPENS, io.github.rowena151.endoverhaul.block.CrackedVaultBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.COCOON, io.github.rowena151.endoverhaul.moth.MothCocoonBlock.class);
        r.registerBlockComponent(JadeLines.Blocks.VAULT_OPENS, io.github.rowena151.endoverhaul.block.KeyedVaultBlock.class);
        r.registerEntityComponent(JadeLines.FrogInfo.INSTANCE, io.github.rowena151.endoverhaul.pond.TearFrog.class);
        r.registerEntityComponent(JadeLines.CubeInfo.INSTANCE, io.github.rowena151.endoverhaul.pond.TearCube.class);
        r.registerEntityComponent(JadeLines.CrackedInfo.INSTANCE, net.minecraft.world.entity.monster.Shulker.class);
        r.registerEntityComponent(JadeLines.DrifterInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.VoidDrifter.class);
        r.registerEntityComponent(JadeLines.VaulterInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.Vaulter.class);
        r.registerEntityComponent(JadeLines.ElderWyrmInfo.INSTANCE, io.github.rowena151.endoverhaul.elder.ElderWyrm.class);
        r.registerEntityComponent(JadeLines.PuffwispInfo.INSTANCE, io.github.rowena151.endoverhaul.puffwisp.Puffwisp.class);
        r.registerEntityComponent(JadeLines.OnlookerInfo.INSTANCE, io.github.rowena151.endoverhaul.onlooker.Onlooker.class);
        r.registerEntityComponent(JadeLines.SkyfishInfo.INSTANCE, io.github.rowena151.endoverhaul.skylife.Skyfish.class);
        r.registerEntityComponent(JadeLines.WaterKinInfo.INSTANCE, io.github.rowena151.endoverhaul.waterkin.WaterKin.class);
        r.registerEntityComponent(JadeLines.PreyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.Scutter.class);
        r.registerEntityComponent(JadeLines.KeeperCompanionInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.Shellward.class);
        r.registerEntityComponent(JadeLines.KeeperCompanionInfo.INSTANCE, io.github.rowena151.endoverhaul.crawler.ChainboundCrawler.class);
        r.registerEntityComponent(JadeLines.KeeperCompanionInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class);
        r.registerEntityComponent(JadeLines.PreyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.ChorusMoth.class);
        r.registerEntityComponent(JadeLines.PreyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.Shardmole.class);
        r.registerEntityComponent(JadeLines.LithInfo.INSTANCE, io.github.rowena151.endoverhaul.lith.Lith.class);
        r.registerBlockComponent(JadeLines.ShellLiftInfo.INSTANCE, io.github.rowena151.endoverhaul.shell.ShellLiftBlock.class);
        r.registerBlockComponent(JadeLines.LightnessInfo.INSTANCE, io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock.class);
        r.registerBlockComponent(JadeLines.LightnessInfo.INSTANCE, io.github.rowena151.endoverhaul.shelf.ShelfCrystalBlock.class);
        r.registerBlockComponent(JadeLines.LiftInfo.INSTANCE, io.github.rowena151.endoverhaul.lift.LiftPadBlock.class);
        r.registerBlockComponent(JadeLines.CultureInfo.INSTANCE, io.github.rowena151.endoverhaul.brewer.CultureCauldronBlock.class);
        r.registerBlockComponent(JadeLines.CultureInfo.INSTANCE, io.github.rowena151.endoverhaul.brewer.CultureBloomBlock.class);
        r.registerBlockComponent(JadeLines.CageInfo.INSTANCE, io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.class);
        r.registerEntityComponent(JadeLines.WyrmInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.Wyrm.class);
        r.registerBlockComponent(JadeLines.AltarInfo.INSTANCE, io.github.rowena151.endoverhaul.block.VoidAltarBlock.class);
        r.registerBlockComponent(JadeLines.HeartInfo.INSTANCE, io.github.rowena151.endoverhaul.block.DragonHeartBlock.class);
        r.registerBlockComponent(WellAgeJade.INSTANCE, io.github.rowena151.endoverhaul.block.WellHeartBlock.class);
        r.registerBlockComponent(JadeLines.SteepedInfo.INSTANCE, io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock.class);
        r.registerBlockComponent(JadeLines.HoardInfo.INSTANCE, io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.class);
        r.registerEntityComponent(JadeLines.HollowInfo.INSTANCE, io.github.rowena151.endoverhaul.hollow.Hollow.class);
        r.registerEntityComponent(JadeLines.StilledInfo.INSTANCE, io.github.rowena151.endoverhaul.stilled.Stilled.class);
        r.registerEntityComponent(JadeLines.RaspInfo.INSTANCE, io.github.rowena151.endoverhaul.rasp.Rasp.class);
        r.registerEntityComponent(JadeLines.WickInfo.INSTANCE, io.github.rowena151.endoverhaul.wick.Wick.class);
        r.registerEntityComponent(JadeLines.GreatCrabInfo.INSTANCE, io.github.rowena151.endoverhaul.boss.GreatCrab.class);
        r.registerEntityComponent(JadeLines.TheGatheredInfo.INSTANCE, io.github.rowena151.endoverhaul.boss.TheGathered.class);
        r.registerEntityComponent(JadeLines.TrueWyrmInfo.INSTANCE, io.github.rowena151.endoverhaul.boss.TrueWyrm.class);
        r.registerEntityComponent(JadeLines.KnuckleboneInfo.INSTANCE, io.github.rowena151.endoverhaul.boneshoals.Knucklebone.class);
        r.registerEntityComponent(JadeLines.YokedInfo.INSTANCE, io.github.rowena151.endoverhaul.yoked.Yoked.class);
        r.registerEntityComponent(JadeLines.PeeledInfo.INSTANCE, io.github.rowena151.endoverhaul.peeled.Peeled.class);
        r.registerEntityComponent(JadeLines.ChimeCrawlerInfo.INSTANCE, io.github.rowena151.endoverhaul.under.ChimeCrawler.class);
        r.registerEntityComponent(JadeLines.WyrmShadowInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.WyrmShadow.class);
        r.registerEntityComponent(JadeLines.AberrantInfo.INSTANCE, io.github.rowena151.endoverhaul.aberrant.Aberrant.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.Shardmole.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.prey.ChorusMoth.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.boneshoals.Knucklebone.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.rasp.Rasp.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.skylife.Skyfish.class);
        r.registerEntityComponent(JadeLines.FamilyInfo.INSTANCE, io.github.rowena151.endoverhaul.waterkin.WaterKin.class);
        r.registerBlockComponent(JadeLines.BroodHeartInfo.INSTANCE, io.github.rowena151.endoverhaul.home.BroodHeartBlock.class);
        r.registerBlockComponent(JadeLines.WyrmEggInfo.INSTANCE, io.github.rowena151.endoverhaul.entity.WyrmEggBlock.class);
        r.registerEntityComponent(JadeLines.YoungDragonInfo.INSTANCE, io.github.rowena151.endoverhaul.young.YoungDragon.class);
        r.registerEntityComponent(JadeLines.SkyDragonInfo.INSTANCE, io.github.rowena151.endoverhaul.skylife.SkyDragon.class);
    }

    enum BrewerInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (!(a.getEntity() instanceof EndBrewer b)) return;
            data.putBoolean("Feral", b.feral());
            data.putInt("Breath", EndOverhaulConfig.ingestorGel());
            data.putInt("Cap", EndOverhaulConfig.ingestorStock());
            data.putBoolean("Budding", b.budding());
            int total = Math.max(1, EndOverhaulConfig.brewerBrewTicks()); // the server's config: clients don't get STARTUP values
            data.putInt("Pct", 100 - Math.max(0, Math.min(100, b.brewTicksLeft() * 100 / total)));
            if (b.potion() == null) return;
            data.putString("Potion", Potion.getName(Optional.of(b.potion()), "item.minecraft.potion.effect."));
            data.putInt("Clumps", b.clumps());
            data.putInt("Fill", io.github.rowena151.endoverhaul.config.OverfullConfig.gunpowder());
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (!(a.getEntity() instanceof EndBrewer b)) return;
            CompoundTag d = a.getServerData();
            if (b instanceof io.github.rowena151.endoverhaul.brewer.Ingestor i) {
                // Seed and stock are synced: no server data needed.
                if (i.seed().isEmpty()) {
                    JadeText.add(t, Component.translatable("jade.endoverhaul.ingestor.empty").withStyle(ChatFormatting.GRAY));
                    JadeText.add(t, Component.translatable("jade.endoverhaul.ingestor.seeds", io.github.rowena151.endoverhaul.brewer.Ingestor.seedNames()).withStyle(ChatFormatting.DARK_GRAY));
                }
                else JadeText.add(t, Component.translatable("jade.endoverhaul.ingestor.culture", i.seed().getHoverName(), i.stock(),
                        d.contains("Cap") ? d.getInt("Cap") : 8).withStyle(ChatFormatting.GRAY));
                return;
            }
            if (b.breathFed() > 0 && d.contains("Breath"))
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.swell", b.breathFed(), d.getInt("Breath")).withStyle(ChatFormatting.GRAY));
            if (b.overfull()) {
                if (d.contains("Potion")) JadeText.add(t, Component.translatable(d.getString("Potion")));
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.overfull").withStyle(ChatFormatting.GRAY));
                return;
            }
            if (d.getBoolean("Feral")) JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.feral").withStyle(ChatFormatting.GRAY));
            if (b.isBaby()) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.young").withStyle(ChatFormatting.GRAY));
                return;
            }
            if (b.state() == EndBrewer.BREWING && d.getBoolean("Budding")) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.budding", d.getInt("Pct")).withStyle(ChatFormatting.GRAY));
                return;
            }
            if (b.state() == EndBrewer.IDLE) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.idle").withStyle(ChatFormatting.GRAY));
                return;
            }
            if (!d.contains("Potion")) return; // no answer from the server yet (or it has no Jade)
            JadeText.add(t, Component.translatable(d.getString("Potion")));
            if (b.state() == EndBrewer.BREWING) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.brewing", d.getInt("Pct")).withStyle(ChatFormatting.GRAY));
            } else if (b.state() == EndBrewer.READY) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.clumps", d.getInt("Clumps")).withStyle(ChatFormatting.GRAY));
            }
            if (b.gunpowder() > 0 && d.contains("Fill"))
                JadeText.add(t, Component.translatable("jade.endoverhaul.brewer.gunpowder", b.gunpowder(), d.getInt("Fill")).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return BREWER;
        }
    }

    enum GrazerInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor a) {
            if (!(a.getEntity() instanceof BreathGrazer g) || !(g.level() instanceof ServerLevel sl)) return;
            data.putInt("Regrow", g.regrowTicks());
            data.putBoolean("Fed", BreathGrazer.nourishing(sl, g.position()));
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            // The orbs are synced with the Grazer itself; what the server adds is the wait and whether it is fed.
            if (a.getEntity() instanceof BreathGrazer g && !g.isBaby())
                JadeText.add(t, Component.translatable("jade.endoverhaul.grazer.orbs", g.intactOrbs(), io.github.rowena151.endoverhaul.entity.GrazerOrbs.COUNT).withStyle(ChatFormatting.GRAY));
            CompoundTag d = a.getServerData();
            if (!d.contains("Regrow")) return;
            if (!d.getBoolean("Fed")) JadeText.add(t, Component.translatable("jade.endoverhaul.grazer.unfed").withStyle(ChatFormatting.GRAY));
            else if (d.getInt("Regrow") > 0) JadeText.add(t, Component.translatable("jade.endoverhaul.grazer.regrowing", (d.getInt("Regrow") + 19) / 20).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return GRAZER;
        }
    }

    enum DriftInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            data.putBoolean("Field", a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl && DriftFields.holdsField(sl, a.getPosition(), a.getBlockState()));
            // A placed crystal: what it runs on (a Heart, or its stored XP).
            if (!a.getBlockState().getValue(DriftCrystalBlock.NATURAL) && a.getBlockEntity() instanceof io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity be) {
                data.putBoolean("Heart", a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl && DriftFields.heartPowered(sl, a.getPosition()));
                data.putBoolean("EndCrystal", be.endCrystalPowered());
                data.putInt("Xp", be.storedXp());
            }
        }

        @Override
        public boolean shouldRequestData(BlockAccessor a) {
            return true; // a placed crystal holds a field when a Heart powers it or it has XP
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            CompoundTag d = a.getServerData();
            if (!d.contains("Field")) return;
            boolean field = d.getBoolean("Field");
            JadeText.add(t, Component.translatable(field ? "jade.endoverhaul.drift.field" : "jade.endoverhaul.drift.lamp").withStyle(ChatFormatting.GRAY));
            if (!d.contains("Xp")) return;
            if (d.getBoolean("Heart")) JadeText.add(t, Component.translatable("jade.endoverhaul.drift.heart").withStyle(ChatFormatting.GRAY));
            else if (d.getBoolean("EndCrystal")) JadeText.add(t, Component.translatable("jade.endoverhaul.drift.end_crystal").withStyle(ChatFormatting.GRAY));
            else if (d.getInt("Xp") > 0) JadeText.add(t, Component.translatable("jade.endoverhaul.drift.xp", d.getInt("Xp")).withStyle(ChatFormatting.GRAY));
            else JadeText.add(t, Component.translatable("jade.endoverhaul.drift.unfed").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return DRIFT;
        }
    }

    /**
     * A Shelf Crystal Bud: a line only when it is growing (inside a Drift field; a placed one says whether it can pay) or fully grown. Most buds on the
     * Shelf stand outside any field, so a "not growing" line showed on nearly every one; the item tooltip says where they grow.
     */
    enum BudInfo implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl)) return;
            boolean natural = DriftFields.inNaturalField(sl, a.getPosition());
            data.putBoolean("Field", natural || DriftFields.budGrows(sl, a.getPosition()));
            data.putBoolean("Home", !natural && DriftFields.inPlacedField(sl, a.getPosition()));
        }

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            if (!(a.getBlock() instanceof io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock bud)) return;
            if (!bud.grows()) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.bud.grown").withStyle(ChatFormatting.GRAY));
                return;
            }
            CompoundTag d = a.getServerData();
            // In a placed field: growing slowly while its crystal can pay, or waiting for XP.
            if (d.getBoolean("Home")) JadeText.add(t, Component.translatable(d.getBoolean("Field") ? "jade.endoverhaul.bud.growing_home" : "jade.endoverhaul.bud.unpaid").withStyle(ChatFormatting.GRAY));
            else if (d.getBoolean("Field")) JadeText.add(t, Component.translatable("jade.endoverhaul.bud.growing").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return BUD;
        }
    }

    /** A Breathbloom: open in its living domain (or for a Heart), shut, or spent after a Grazer ate it or a bottle drew it. All from its block state. */
    enum BloomInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            var s = a.getBlockState();
            if (!s.hasProperty(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.OPEN)) return;
            String key = s.getValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.SPENT) ? "spent"
                    : !s.getValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.OPEN) ? "shut"
                    : s.getValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.POWER) > 0 ? "open" : "heart";
            JadeText.add(t, Component.translatable("jade.endoverhaul.breathbloom." + key).withStyle(ChatFormatting.GRAY));
            int held = s.getValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.STORED);
            if (held > 0) JadeText.add(t, Component.translatable("jade.endoverhaul.breathbloom.stored", held * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomXpAmount()).withStyle(ChatFormatting.GREEN));
        }

        @Override
        public ResourceLocation getUid() {
            return BLOOM;
        }
    }

    /** A Marrow Bone: full (scoop it), lit as the breath passes, or dim. From its block state. */
    enum MarrowInfo implements IBlockComponentProvider {
        INSTANCE;

        private static final String[] STATES = {"dim", "lit", "full"};

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            if (a.getBlockState().hasProperty(MarrowBoneBlock.MARROW))
                JadeText.add(t, Component.translatable("jade.endoverhaul.marrow_bone." + STATES[a.getBlockState().getValue(MarrowBoneBlock.MARROW)]).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return MARROW;
        }
    }

    /** A Breath Bone: breathing out, holding its breath on a redstone signal, or between breaths. From its block state. */
    enum BreathBoneInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            var s = a.getBlockState();
            if (!s.hasProperty(io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock.BREATHING)) return;
            String key = s.getValue(io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock.BREATHING) ? "breathing"
                    : s.getValue(io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock.POWERED) ? "held" : "idle";
            JadeText.add(t, Component.translatable("jade.endoverhaul.breath_bone." + key).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return BREATH_BONE;
        }
    }

    /** A Pulse Pod: ripe (pick it), or ripening, or not ripening because its Heartvein is spent. From block states. */
    enum PodInfo implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
            var s = a.getBlockState();
            if (!s.hasProperty(io.github.rowena151.endoverhaul.under.PulsePodBlock.AGE)) return;
            var vein = a.getLevel().getBlockState(a.getPosition().relative(s.getValue(io.github.rowena151.endoverhaul.under.PulsePodBlock.FACING)));
            String key = s.getValue(io.github.rowena151.endoverhaul.under.PulsePodBlock.AGE) >= io.github.rowena151.endoverhaul.under.PulsePodBlock.MAX_AGE ? "ripe"
                    : io.github.rowena151.endoverhaul.under.PulsePodBlock.veinLiving(vein) ? "ripening" : "spent_vein";
            JadeText.add(t, Component.translatable("jade.endoverhaul.pulse_pod." + key).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return POD;
        }
    }
}
