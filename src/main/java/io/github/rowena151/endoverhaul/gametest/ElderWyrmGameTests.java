package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Elder Wyrm (docs/19): it flies only in breath, is tamed only from its back in breath, and then answers its rider bare-handed. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class ElderWyrmGameTests {
    private ElderWyrmGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    private static ElderWyrm elder(GameTestHelper h, double y, boolean ai) {
        ElderWyrm w = ModElderWyrms.ELDER_WYRM.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        w.moveTo(at.x, at.y, at.z, 0, 0);
        w.setPersistenceRequired();
        w.setNoAi(!ai);
        h.getLevel().addFreshEntity(w);
        return w;
    }

    private static ServerPlayer rider(GameTestHelper h, ElderWyrm w) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(w.position().add(0, 2, 0));
        p.startRiding(w, true);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        p.stopRiding();
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    @GameTest(template = "empty5", batch = "elder_wyrm_ground", timeoutTicks = 200)
    public static void anElderWyrmWontFlyOutsideALivingDomain(GameTestHelper h) {
        floor(h);
        // A wild one let go in the air outside any domain or Heart's zone settles to the ground, unhurt.
        ElderWyrm w = elder(h, 3.0, true);
        // A tamed, ridden one asked to climb outside the breath does not leave the ground.
        ElderWyrm t = elder(h, 1.0, false);
        t.refreshAirworthy();
        h.assertFalse(t.airworthy() || t.flying() || t.isNoGravity(), "an Elder Wyrm outside any domain may fly");
        h.assertFalse(t.edgeReturning(), "over ground outside the breath it turns back instead of settling");
        double y0 = t.getY();
        for (int i = 0; i < 10; i++) t.fly(0, 0, 0, true);
        h.assertTrue(t.getY() <= y0 + 1.0E-3, "a climb outside the breath lifted it from " + y0 + " to " + t.getY());
        h.succeedWhen(() -> {
            h.assertFalse(w.airworthy(), "outside any domain it counts itself airworthy");
            h.assertTrue(w.onGround(), "it has not come down: at " + w.getY());
            h.assertTrue(w.getHealth() >= w.getMaxHealth(), "it was hurt coming down: " + w.getHealth());
            w.discard();
            t.discard();
        });
    }

    /** Out of the breath, in water: it comes up and lies at the top instead of sinking and drowning with its rider. */
    @GameTest(template = "empty5", batch = "elder_wyrm_ground", timeoutTicks = 300)
    public static void anElderWyrmFloatsInWater(GameTestHelper h) {
        floor(h);
        for (int y = 1; y <= 5; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++)
            h.setBlock(new BlockPos(x, y, z), x == 0 || z == 0 || x == 4 || z == 4 ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER);
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 5, 0)), h.absolutePos(new BlockPos(4, 9, 4))))
            if (h.getLevel().getBlockState(q).is(net.minecraft.world.level.block.Blocks.BARRIER)) h.getLevel().setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        ElderWyrm w = elder(h, 1.0, true);
        double top = h.absoluteVec(new Vec3(0, 6, 0)).y;
        int[] there = {0};
        h.succeedWhen(() -> {
            there[0] = Math.abs(w.getY() - (top - 0.6)) < 0.5 ? there[0] + 1 : 0;
            h.assertTrue(there[0] >= 40, "it does not stay at the top of the water: " + (w.getY() - top));
            w.discard();
        });
    }

    @GameTest(template = "empty5", batch = "elder_wyrm_breath", timeoutTicks = 60)
    public static void inAHeartsZoneItFliesAndClimbs(GameTestHelper h) {
        floor(h);
        BlockPos heart = heart(h);
        ElderWyrm w = elder(h, 1.0, false);
        w.refreshAirworthy();
        h.assertTrue(w.airworthy() && w.flying() && w.isNoGravity(), "an Elder Wyrm in a Heart's zone may not fly");
        // Saved in flight, it does not keep a NoGravity flag (a load would float it forever); a real flag is kept.
        h.assertFalse(w.saveWithoutId(new net.minecraft.nbt.CompoundTag()).contains("NoGravity"), "saved in flight, it was saved as NoGravity");
        w.setNoGravity(true);
        h.assertTrue(w.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getBoolean("NoGravity"), "a real NoGravity flag was not saved");
        w.setNoGravity(false);
        double y0 = w.getY();
        for (int i = 0; i < 10; i++) w.fly(0, 0, 0, true);
        h.assertTrue(w.getY() > y0 + 0.5, "a climb in the breath only reached " + w.getY() + " from " + y0);
        // Let go, it hovers: it eases to a stop rather than falling.
        for (int i = 0; i < 60; i++) w.fly(0, 0, 0, false);
        double hover = w.getY();
        for (int i = 0; i < 10; i++) w.fly(0, 0, 0, false);
        h.assertTrue(Math.abs(w.getY() - hover) < 0.05, "let go, it drifted from " + hover + " to " + w.getY());
        // The Heart taken away: it may not fly any more.
        unheart(h, heart);
        w.refreshAirworthy();
        h.assertFalse(w.flying(), "with the Heart gone it still flies");
        w.discard();
        h.succeed();
    }

    /** Told to rest where it could fly, it comes down, and clients hear of it (the pose is synced, the order is not), so they show it coiled. */
    @GameTest(template = "empty5", batch = "elder_wyrm_rest", timeoutTicks = 100)
    public static void toldToRestItComesDownAndClientsKnow(GameTestHelper h) {
        BlockPos heart = heart(h);
        ElderWyrm w = elder(h, 4, true);
        w.refreshAirworthy();
        w.goalSelector.removeAllGoals(g -> true);
        w.getMoveControl().setWantedPosition(w.getX(), w.getY() + 1, w.getZ(), 1); // it has flown somewhere first
        h.runAfterDelay(5, () -> {
            w.setOrderedToSit(true);
            h.assertTrue(w.isInSittingPose() && !w.flying(), "told to rest, its clients are not told");
        });
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 6, "waiting");
            h.assertTrue(w.onGround(), "told to rest, it stays in the air");
            w.setOrderedToSit(false);
            h.assertTrue(!w.isInSittingPose() && w.flying(), "told to get up, it lies there");
            unheart(h, heart);
        });
    }

    @GameTest(template = "empty5", batch = "elder_wyrm_tame", timeoutTicks = 60)
    public static void itIsTamedOnlyByCoralDustFedFromItsBackInBreath(GameTestHelper h) {
        floor(h);
        ElderWyrm w = elder(h, 1.0, false);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        int feeds = EndOverhaulConfig.elderWyrmTameFeeds();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModCoral.CORAL_DUST.get(), feeds + 2));
        // Not on its back: nothing.
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(w.trust() == 0 && p.getMainHandItem().getCount() == feeds + 2, "it ate from a player not on its back");
        // On its back but out of the breath: it turns its head away, and the dust is not spent.
        p.moveTo(w.position().add(0, 2, 0));
        h.assertTrue(p.startRiding(w, true), "the player could not climb on");
        for (int i = 0; i < feeds; i++) p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertFalse(w.isTame(), "fed out of the breath, it was tamed");
        h.assertTrue(w.trust() == 0 && p.getMainHandItem().getCount() == feeds + 2, "out of the breath it ate (trust " + w.trust() + ")");
        // In a breath cloud: each Coral Dust is eaten, and the last one tames it to its feeder.
        AreaEffectCloud cloud = new AreaEffectCloud(h.getLevel(), w.getX(), w.getY(), w.getZ());
        cloud.setParticle(ParticleTypes.DRAGON_BREATH);
        cloud.setRadius(2.5F);
        cloud.setRadiusPerTick(0);
        cloud.setDuration(600);
        cloud.addTag(Breath.TAG);
        h.getLevel().addFreshEntity(cloud);
        h.assertTrue(w.inBreath(h.getLevel()), "an Elder Wyrm inside a breath cloud is not in breath");
        for (int i = 0; i < feeds - 1; i++) p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertFalse(w.isTame(), "it was tamed after " + (feeds - 1) + " of " + feeds + " Coral Dust");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(w.isTame() && w.isOwnedBy(p), "the last Coral Dust in the breath did not tame it to its feeder");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "it ate " + (feeds + 2 - p.getMainHandItem().getCount()) + " Coral Dust, not " + feeds);
        h.assertTrue(w.isPersistenceRequired(), "a tamed Elder Wyrm is still ethereal");
        cloud.discard();
        done(h, p);
        w.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "elder_wyrm_steer", timeoutTicks = 60)
    public static void aTamedOneAnswersItsRiderBareHandedAndAStickSpursIt(GameTestHelper h) {
        floor(h);
        BlockPos heart = heart(h);
        ElderWyrm w = elder(h, 1.0, false);
        w.refreshAirworthy();
        ServerPlayer p = rider(h, w);
        w.tame(p);
        h.assertTrue(w.needsStick() == io.github.rowena151.endoverhaul.config.RidingConfig.elderWyrmNeedsStick(), "its stick rule is not the config's");
        h.assertTrue(w.getControllingPassenger() == (w.needsStick() ? null : p), "a rider with an empty hand does not steer it");
        // Backing away looking down, it stays level rather than climbing backwards.
        double y0 = w.getY();
        for (int i = 0; i < 10; i++) w.fly(-0.4, 0, 60.0F, false);
        h.assertTrue(Math.abs(w.getY() - y0) < 0.05, "backing away with its rider looking down took it from " + y0 + " to " + w.getY());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModElderWyrms.BREATHBLOOM_ON_A_STICK.get()));
        h.assertTrue(w.getControllingPassenger() == p, "a rider with the stick does not steer it");
        // Used, the stick spurs it on and wears by one.
        ItemStack stick = p.getMainHandItem();
        ModElderWyrms.BREATHBLOOM_ON_A_STICK.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(EndOverhaulConfig.elderWyrmBoostTicks() <= 0 || (w.boostLeft() > 0 && stick.getDamageValue() == 1),
                "the stick did not spur it (boost " + w.boostLeft() + ", wear " + stick.getDamageValue() + ")");
        h.assertFalse(w.boost(), "it was spurred again mid-burst");
        done(h, p);
        // A wild one goes its own way, stick or no stick.
        ElderWyrm wild = elder(h, 1.0, false);
        ServerPlayer q = rider(h, wild);
        q.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModElderWyrms.BREATHBLOOM_ON_A_STICK.get()));
        h.assertTrue(q.getVehicle() == wild && wild.getControllingPassenger() == null, "a wild Elder Wyrm is steered by a stick");
        done(h, q);
        unheart(h, heart);
        w.discard();
        wild.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "elder_wyrm_steer")
    public static void breathbloomOnAStickHasARecipe(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "breathbloom_on_a_stick"));
        h.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(h.getLevel().registryAccess()).is(ModElderWyrms.BREATHBLOOM_ON_A_STICK.get()), "no recipe");
        h.succeed();
    }

    /**
     * Audit 2026-12-19 (combat B): a tamed Elder Wyrm steered out past the edge of a Heart's zone over the void turns
     * back to the breath instead of sinking. The Heart and the Wyrm are set high over the test, so nothing is under it.
     */
    @GameTest(template = "empty5", batch = "elder_wyrm_edge", timeoutTicks = 60)
    public static void steeredPastTheBreathsEdgeOverTheVoidItTurnsBack(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos heart = h.absolutePos(new BlockPos(2, 60, 2));
        String dim = l.dimension().location().toString();
        io.github.rowena151.endoverhaul.domain.HeartRegistry.get(l.getServer()).add(dim, heart);
        double r = EndOverhaulConfig.heartRadius();
        Vec3 centre = Vec3.atCenterOf(heart);
        ElderWyrm w = elder(h, 1.0, false);
        w.moveTo(centre.x + r - 2.0, centre.y, centre.z, -90F, 0F); // just inside the zone's edge, facing out (+x)
        ServerPlayer p = rider(h, w);
        w.tame(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModElderWyrms.BREATHBLOOM_ON_A_STICK.get()));
        w.refreshAirworthy();
        h.assertTrue(w.flying() && !w.edgeReturning(), "inside the Heart's zone it does not fly freely");
        h.assertTrue(w.overVoid(l), "the test needs the void under it");
        double y0 = w.getY(), lowest = y0, farthest = 0;
        boolean turned = false;
        for (int i = 0; i < 160; i++) {
            if (!w.edgeReturning()) w.setYRot(-90F); // its rider keeps steering it out
            w.refreshAirworthy();
            w.fly(1, 0, 0, false);
            turned |= w.edgeReturning();
            lowest = Math.min(lowest, w.getY());
            farthest = Math.max(farthest, w.position().distanceTo(centre));
        }
        h.assertTrue(turned, "steered past the breath's edge it never turned back");
        h.assertTrue(lowest > y0 - 1.0, "it sank from " + y0 + " to " + lowest + " past the breath's edge");
        h.assertTrue(farthest < r + 4.0, "it got " + farthest + " blocks from the Heart (its zone is " + r + ")");
        h.assertTrue(w.flying(), "it is no longer flying at the edge");
        // The Heart taken away while it is out over the void: it still never sinks, and makes for safety.
        io.github.rowena151.endoverhaul.domain.HeartRegistry.get(l.getServer()).remove(dim, heart);
        w.refreshAirworthy();
        h.assertTrue(w.edgeReturning() && w.isNoGravity(), "with the breath gone over the void it sinks");
        done(h, p);
        w.discard();
        h.succeed();
    }
}
