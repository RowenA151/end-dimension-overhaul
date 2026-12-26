package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.variant.EggshellKnucklebone;
import io.github.rowena151.endoverhaul.variant.GaleScutter;
import io.github.rowena151.endoverhaul.variant.HushedPeeled;
import io.github.rowena151.endoverhaul.variant.HushedScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import io.github.rowena151.endoverhaul.variant.Voice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The variants of the sky and the deep: what each does that its parent doesn't. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class VariantGameTests {
    private static void slab(GameTestHelper h, int x0, int y, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) h.setBlock(new BlockPos(x, y, z), Blocks.END_STONE);
    }

    /** Walls round the plot. A flier that picks ground beyond it comes to a neighbouring test's, or stops in the air where nothing ticks. */
    private static void walls(GameTestHelper h, int low, int high) {
        for (int y = low; y <= high; y++)
            for (int i = 0; i < 27; i++) {
                h.setBlock(new BlockPos(i, y, 0), Blocks.BARRIER);
                h.setBlock(new BlockPos(i, y, 26), Blocks.BARRIER);
                h.setBlock(new BlockPos(0, y, i), Blocks.BARRIER);
                h.setBlock(new BlockPos(26, y, i), Blocks.BARRIER);
            }
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 a = h.absoluteVec(at);
        p.teleportTo(a.x, a.y, a.z);
        return p;
    }

    // ---- the Gale Scutter

    @GameTest(template = "empty27", batch = "variants_gale", skyAccess = true, timeoutTicks = 200)
    public static void theWindCarriesAFrightenedGaleScutterToOtherGround(GameTestHelper h) {
        slab(h, 1, 14, 1, 5, 5);
        slab(h, 17, 14, 1, 23, 7);
        walls(h, 10, 26);
        GaleScutter s = h.spawn(ModVariants.GALE_SCUTTER.get(), new BlockPos(3, 15, 3));
        GaleScutter beside = h.spawn(ModVariants.GALE_SCUTTER.get(), new BlockPos(4, 15, 4));
        boolean[] flew = {false, false};
        h.onEachTick(() -> flew[1] |= beside.flying());
        h.onEachTick(() -> flew[0] |= s.flying());
        Zombie by = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 15, 3)); // on its other side, so that it goes to our island
        by.setNoAi(true);
        h.runAfterDelay(10, () -> h.assertTrue(s.hurt(h.getLevel().damageSources().mobAttack(by), 1), "it could not be hurt"));
        h.succeedWhen(() -> {
            h.assertTrue(flew[0] && flew[1], "the wind never took " + (flew[0] ? "the one beside it" : "it"));
            h.assertTrue(!s.flying() && s.onGround() && h.relativeVec(s.position()).x > 16 && h.relativeVec(s.position()).y > 14, "it has not come down on other ground: " + h.relativeVec(s.position()));
            h.assertTrue(s.getHealth() > s.getMaxHealth() - 2, "it was hurt on the way");
        });
    }

    @GameTest(template = "empty27", batch = "variants_gale_flat", skyAccess = true, timeoutTicks = 100)
    public static void onOpenGroundAGaleScutterOnlyRollsUp(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
        GaleScutter s = h.spawn(ModVariants.GALE_SCUTTER.get(), new BlockPos(13, 2, 13));
        h.runAfterDelay(10, () -> {
            s.hurt(h.getLevel().damageSources().generic(), 1);
            h.assertTrue(s.curled(), "hurt, it did not roll up");
        });
        for (int t = 11; t < 60; t++) h.runAfterDelay(t, () -> h.assertFalse(s.flying(), "it flew where it could have walked"));
        h.runAfterDelay(61, h::succeed);
    }

    @GameTest(template = "empty27", batch = "variants_gale_fall", skyAccess = true, timeoutTicks = 300)
    public static void aGaleScutterFallsSlowlyAndUnhurt(GameTestHelper h) {
        slab(h, 8, 1, 8, 18, 18);
        GaleScutter s = h.spawn(ModVariants.GALE_SCUTTER.get(), new BlockPos(13, 15, 13));
        double[] fastest = {0};
        h.onEachTick(() -> fastest[0] = Math.min(fastest[0], s.getDeltaMovement().y));
        h.succeedWhen(() -> {
            h.assertTrue(s.onGround(), "still in the air");
            h.assertTrue(s.getHealth() == s.getMaxHealth(), "the fall hurt it");
            h.assertTrue(fastest[0] >= -VariantConfig.GALE_FALL.get() - 0.1, "it fell at " + fastest[0]);
        });
    }

    // ---- the Hushed Scutter

    @GameTest(template = "empty5", batch = "variants_alarm", timeoutTicks = 200)
    public static void aHushedScuttersAlarmSetsOffASculkSensor(GameTestHelper h) {
        BlockPos ear = new BlockPos(2, 1, 1); // not in the corner: over the test's own structure block its signal would load the template again
        h.setBlock(ear, Blocks.SCULK_SENSOR);
        HushedScutter s = h.spawn(ModVariants.HUSHED_SCUTTER.get(), new BlockPos(3, 1, 3));
        s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 400, 100));
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        z.setSilent(true);
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 400, 100));
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        h.assertFalse(s.danger(h.getLevel()), "it heard a silent monster");
        boolean[] loud = {false};
        h.runAfterDelay(80, () -> { // the sensor heard them land, and is quiet again by now
            h.assertFalse(s.curled(), "it rolled up for nothing");
            h.assertTrue(SculkSensorBlock.getPhase(h.getBlockState(ear)) == SculkSensorPhase.INACTIVE, "the sensor still hears something else");
            z.setSilent(false);
            loud[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(loud[0] && s.curled(), "it did not roll up");
            var sensor = h.getBlockState(ear);
            h.assertTrue(sensor.is(Blocks.SCULK_SENSOR) && SculkSensorBlock.getPhase(sensor) != SculkSensorPhase.INACTIVE, "the sensor heard nothing");
        });
    }

    @GameTest(template = "empty5", batch = "variants_calm")
    public static void aHushedScutterMindsAnEndermanOnlyOnceItIsAngry(GameTestHelper h) {
        HushedScutter s = h.spawn(ModVariants.HUSHED_SCUTTER.get(), new BlockPos(1, 1, 1));
        EnderMan e = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        h.assertFalse(s.danger(h.getLevel()), "a peaceful Enderman frightened it");
        e.setTarget(s);
        h.assertTrue(s.danger(h.getLevel()), "an angry Enderman did not frighten it");
        e.discard();
        HushedPeeled p = h.spawn(ModVariants.HUSHED_PEELED.get(), new BlockPos(3, 1, 3));
        h.assertTrue(s.danger(h.getLevel()), "a Hushed Peeled did not frighten it");
        p.discard();
        h.succeed();
    }

    /** It grows used to a monster that stays and hunts nobody, until that is after somebody. */
    @GameTest(template = "empty5", batch = "variants_used", timeoutTicks = 500)
    public static void aHushedScutterGrowsUsedToAQuietMonster(GameTestHelper h) {
        TestChunks.force(h, 24); // it strolls, and beyond the test's own land nothing ticks
        HushedScutter s = h.spawn(ModVariants.HUSHED_SCUTTER.get(), new BlockPos(1, 1, 1));
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        z.goalSelector.removeAllGoals(g -> true);
        z.targetSelector.removeAllGoals(g -> true);
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        h.runAfterDelay(60, () -> h.assertTrue(s.curled(), "it did not roll up for one that had just come"));
        h.runAfterDelay(300, () -> {
            h.assertFalse(s.curled(), "it is still rolled up for one that hunts nobody");
            z.setPos(s.position().add(2, 0, 0)); // it may have strolled out of the other's reach by now
            z.setTarget(s);
        });
        h.runAfterDelay(330, () -> {
            h.assertTrue(s.curled(), "it did not roll up for one on the hunt, " + z.distanceTo(s) + " off");
            h.succeed();
        });
    }

    // ---- the Hushed Peeled

    @GameTest(template = "empty27", batch = "variants_hears", timeoutTicks = 400)
    public static void aHushedPeeledHuntsBySoundAndLosesWhoIsQuiet(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.SCULK);
        HushedPeeled p = h.spawn(ModVariants.HUSHED_PEELED.get(), new BlockPos(3, 2, 3));
        p.setNoAi(true); // it hears all the same, but stays where it is
        ServerPlayer pl = player(h, new Vec3(14.5, 2, 14.5));
        pl.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        h.onEachTick(() -> io.github.rowena151.endoverhaul.domain.EndermanCalm.track(pl, h.getLevel().getGameTime()));
        h.runAfterDelay(90, () -> {
            h.assertTrue(p.getTarget() == null && p.heard() == null, "it saw a stare");
            h.getLevel().gameEvent(pl, GameEvent.BLOCK_PLACE, pl.position());
            h.assertTrue(p.heard() != null && p.getTarget() == null, "the first noise did not only turn its head");
            h.getLevel().gameEvent(pl, GameEvent.BLOCK_PLACE, pl.position());
            h.assertTrue(p.getTarget() == null, "it left no time to stand still");
        });
        int then = 92 + VariantConfig.GRACE.i();
        h.runAfterDelay(then, () -> {
            h.getLevel().gameEvent(pl, GameEvent.BLOCK_PLACE, pl.position());
            h.assertTrue(p.getTarget() == pl, "the second noise did not set it on the player");
        });
        h.runAfterDelay(then + VariantConfig.LOSES.i() - 5, () -> h.assertTrue(p.getTarget() == pl, "it gave up at once"));
        h.runAfterDelay(then + VariantConfig.LOSES.i() + 25, () -> {
            h.assertTrue(p.getTarget() == null, "it still knows where a silent player is");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "variants_close")
    public static void aNoiseBesideAHushedPeeledSetsItOnYouAndSneakingMakesNone(GameTestHelper h) {
        HushedPeeled p = h.spawn(ModVariants.HUSHED_PEELED.get(), new BlockPos(1, 1, 1));
        p.setNoAi(true);
        ServerPlayer pl = player(h, new Vec3(3.5, 1, 1.5));
        pl.setOnGround(true);
        pl.setShiftKeyDown(true);
        h.getLevel().gameEvent(pl, GameEvent.STEP, pl.position());
        h.assertTrue(p.getTarget() == null && p.heard() == null, "it heard a sneaking step");
        pl.setShiftKeyDown(false);
        h.getLevel().gameEvent(pl, GameEvent.STEP, pl.position());
        h.assertTrue(p.getTarget() == pl, "it did not hear a step right beside it");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "variants_lure", timeoutTicks = 100)
    public static void aThrownThingSendsAHushedPeeledThereAndNotToTheThrower(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.SCULK);
        HushedPeeled p = h.spawn(ModVariants.HUSHED_PEELED.get(), new BlockPos(13, 2, 5));
        p.setNoAi(true);
        ServerPlayer pl = player(h, new Vec3(13.5, 2, 15.5));
        for (int i = 0; i < 2; i++)
            h.runAfterDelay(1 + 45L * i, () -> {
                var ball = new net.minecraft.world.entity.projectile.Snowball(h.getLevel(), pl);
                ball.shoot(-1, 0.2, 0, 1.0F, 0);
                h.getLevel().addFreshEntity(ball);
            });
        h.runAfterDelay(90, () -> {
            h.assertTrue(p.getTarget() == null, "it went for the thrower");
            h.assertTrue(p.heard() != null && p.heard().distanceTo(pl.position()) > 3, "it does not mind where the ball fell: " + p.heard());
            p.discard();
            h.succeed();
        });
    }

    // ---- the Storm Shardmole

    @GameTest(template = "empty27", batch = "variants_bolt", timeoutTicks = 100)
    public static void lightningGoesToAStormShardmoleWhichShocksWhoHitsIt(GameTestHelper h) {
        slab(h, 0, 1, 0, 26, 26);
        StormShardmole m = h.spawn(ModVariants.STORM_SHARDMOLE.get(), new BlockPos(4, 2, 4));
        m.shed(h.getLevel());
        h.assertFalse(m.rods(), "it kept its rods");
        LightningBolt show = EntityType.LIGHTNING_BOLT.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(12, 2, 12));
        show.setVisualOnly(true);
        show.moveTo(at);
        h.getLevel().addFreshEntity(show);
        h.assertTrue(show.position().distanceTo(at) < 0.1, "a bolt for show was drawn");
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(h.getLevel());
        bolt.moveTo(at);
        h.getLevel().addFreshEntity(bolt);
        h.assertTrue(bolt.position().distanceTo(m.position()) < 1, "the bolt was not drawn");
        h.runAfterDelay(20, () -> {
            h.assertTrue(m.charged() && m.rods(), "it holds no charge, or has no new rods");
            h.assertTrue(m.getHealth() == m.getMaxHealth(), "the bolt hurt it");
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-3, -1, -3), m.blockPosition().offset(3, 2, 3))) h.assertFalse(h.getLevel().getBlockState(q).is(Blocks.FIRE), "the bolt lit a fire");
            ServerPlayer pl = player(h, new Vec3(6.5, 2, 4.5));
            float before = pl.getHealth();
            pl.invulnerableTime = 0;
            m.hurt(h.getLevel().damageSources().playerAttack(pl), 1);
            h.assertFalse(m.charged(), "it kept the charge");
            pl.discard();
            Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 4)); // a mock player just in is still safe from harm
            m.struck(h.getLevel());
            m.invulnerableTime = 0;
            m.hurt(h.getLevel().damageSources().mobAttack(z), 1);
            h.assertTrue(z.getHealth() < z.getMaxHealth() && before > 0, "the charge did not jump over");
            z.discard();
            m.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "variants_shed")
    public static void anAmethystShardShedsAStormShardmolesRodsOnce(GameTestHelper h) {
        StormShardmole m = h.spawn(ModVariants.STORM_SHARDMOLE.get(), new BlockPos(2, 1, 2));
        ServerPlayer pl = player(h, new Vec3(0.5, 1, 0.5));
        pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD, 2));
        m.interact(pl, InteractionHand.MAIN_HAND);
        m.interact(pl, InteractionHand.MAIN_HAND);
        h.assertTrue(pl.getMainHandItem().getCount() == 1, "it took " + (2 - pl.getMainHandItem().getCount()) + " shards");
        int n = h.getLevel().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(3), i -> i.getItem().is(ModSky.STORMGLASS_ITEM.get())).stream().mapToInt(i -> i.getItem().getCount()).sum();
        h.assertTrue(n >= VariantConfig.STORM_SHED.i() && n <= VariantConfig.STORM_SHED_MOST.i(), "it shed " + n + " Stormglass");
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "variants_under", skyAccess = true, timeoutTicks = 200)
    public static void aStormShardmoleDigsThroughThinGroundAndWalksTheUnderside(GameTestHelper h) {
        slab(h, 6, 12, 6, 16, 16);
        slab(h, 6, 13, 6, 16, 16);
        StormShardmole m = h.spawn(ModVariants.STORM_SHARDMOLE.get(), new BlockPos(11, 14, 11));
        h.assertTrue(m.down(h.getLevel()), "it found no way down");
        double y = h.absolutePos(new BlockPos(0, 12, 0)).getY() - m.getBbHeight();
        h.assertTrue(m.hanging() && Math.abs(m.getY() - y) < 0.01, "it hangs at " + m.getY() + ", not " + y);
        int quiet = EndOverhaulConfig.shardmoleEmergeTicks();
        h.runAfterDelay(quiet - 20, () -> h.assertTrue(m.hanging() && Math.abs(m.getY() - y) < 0.01, "it did not hold on: " + h.relativeVec(m.position())));
        h.runAfterDelay(quiet + 20, () -> {
            h.assertTrue(m.isAlive() && !m.hanging() && !m.isNoGravity(), "with nobody near it did not come back up");
            h.assertTrue(Math.abs(m.getY() - y - m.getBbHeight() - 2) < 0.2, "it came up at " + h.relativeVec(m.position()));
            m.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "variants_gone", skyAccess = true, timeoutTicks = 100)
    public static void aStormShardmoleComesBackUpThroughAPlant(GameTestHelper h) {
        slab(h, 6, 12, 6, 16, 16);
        h.setBlock(new BlockPos(11, 13, 11), ModPatchBiomes.SPORE_PUFF.get());
        StormShardmole m = ModVariants.STORM_SHARDMOLE.get().create(h.getLevel());
        m.moveTo(h.absoluteVec(new Vec3(11.5, 13, 11.5)));
        h.assertTrue(m.down(h.getLevel()), "it found no way down");
        h.assertTrue(m.up(h.getLevel()) && !m.hanging(), "it could not come up in a plant");
        h.assertTrue(Math.abs(m.getY() - h.absoluteVec(new Vec3(0, 13, 0)).y) < 0.01, "it came up at " + h.relativeVec(m.position()));
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "variants_gone", skyAccess = true, timeoutTicks = 100)
    public static void aStormShardmoleLetsGoWhenItsGroundIsGone(GameTestHelper h) {
        slab(h, 6, 12, 6, 16, 16);
        StormShardmole m = h.spawn(ModVariants.STORM_SHARDMOLE.get(), new BlockPos(11, 13, 11));
        h.assertTrue(m.down(h.getLevel()), "it found no way down");
        for (int x = 6; x <= 16; x++) for (int z = 6; z <= 16; z++) h.setBlock(new BlockPos(x, 12, z), Blocks.AIR);
        h.runAfterDelay(20, () -> {
            h.assertTrue(!m.hanging() && !m.isNoGravity(), "it hangs on nothing");
            m.discard();
            h.succeed();
        });
    }

    // ---- the Eggshell Knucklebone

    @GameTest(template = "empty27", batch = "variants_egg", timeoutTicks = 60)
    public static void aBlowToAnEggshellKnuckleboneBringsTheWyrms(GameTestHelper h) {
        for (int i = 0; i < 12; i++) {
            EggshellKnucklebone k = ModVariants.EGGSHELL_KNUCKLEBONE.get().create(h.getLevel());
            k.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)), MobSpawnType.NATURAL, null);
            h.assertTrue(k.inEgg(), "one came without its egg");
        }
        EggshellKnucklebone k = h.spawn(ModVariants.EGGSHELL_KNUCKLEBONE.get(), new BlockPos(13, 1, 13));
        k.setHouse(Knucklebone.House.KNUCKLE);
        Wyrm w = h.spawn(ModWyrms.WYRM.get(), new BlockPos(13, 8, 18));
        ServerPlayer pl = player(h, new Vec3(11.5, 1, 13.5));
        k.setHouse(Knucklebone.House.SKULL);
        k.hurt(h.getLevel().damageSources().playerAttack(pl), 1);
        h.assertTrue(w.state() == Wyrm.STATE_CALM, "a Wyrm minded a crab without an egg");
        k.setHouse(Knucklebone.House.KNUCKLE);
        k.invulnerableTime = 0;
        h.assertTrue(k.hurt(h.getLevel().damageSources().playerAttack(pl), 2), "it could not be hurt");
        h.assertTrue(w.state() != Wyrm.STATE_CALM, "no Wyrm came for the thief");
        w.discard();
        k.discard();
        h.succeed();
    }

    // ---- all

    @GameTest(template = "empty5", batch = "variants_voice")
    public static void everyVariantHasItsOwnVoiceAndYoung(GameTestHelper h) {
        Scutter plain = ModPrey.SCUTTER.get().create(h.getLevel());
        GaleScutter gale = ModVariants.GALE_SCUTTER.get().create(h.getLevel());
        h.assertTrue(Voice.of(gale, ModSounds.SCUTTER_HURT.get()) == ModSounds.GALE_SCUTTER_HURT.get(), "a Gale Scutter borrows the Scutter's voice");
        h.assertTrue(gale.getBreedOffspring(h.getLevel(), gale) instanceof GaleScutter, "a Gale Scutter's young is none");
        HushedScutter hushed = ModVariants.HUSHED_SCUTTER.get().create(h.getLevel());
        h.assertTrue(hushed.getBreedOffspring(h.getLevel(), hushed) instanceof HushedScutter, "a Hushed Scutter's young is none");
        ServerPlayer pl = player(h, new Vec3(0.5, 1, 0.5));
        pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT));
        GaleScutter lured = h.spawn(ModVariants.GALE_SCUTTER.get(), new BlockPos(3, 1, 3));
        for (int i = 0; i < 40; i++) lured.goalSelector.tick();
        h.assertTrue(lured.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.isRunning() && g.getGoal() instanceof net.minecraft.world.entity.ai.goal.AvoidEntityGoal), "it runs from the fruit it is offered");
        h.assertFalse(plain.canMate(gale), "a Scutter pairs with a Gale Scutter");
        h.succeed();
    }
}
