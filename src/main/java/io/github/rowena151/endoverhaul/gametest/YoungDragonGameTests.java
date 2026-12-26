package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonAge;
import io.github.rowena151.endoverhaul.dragon.DragonBreathAge;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import io.github.rowena151.endoverhaul.young.YoungDragons;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Young dragons and dragon ages (docs/20). Young dragons settle only round old wild nests, at the rim, their small
 * domains real (life, the domain questions) and clear of every other dragon's; they flee and never fight; hurting one
 * sends its parent; the parent's death scatters them and their domains fade away. A dragon's age steps change its size,
 * speed and breath, and one that comes back starts young. The game-test End has no terrain, so placing takes any spot as
 * ground (the smoke test checks the real islands). Each test its own batch: they share the nest near the origin.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class YoungDragonGameTests {
    private YoungDragonGameTests() {}

    private static final io.github.rowena151.endoverhaul.lattice.YoungSites.Ground ANY = (x, z) -> true;

    /** Ticks of age that make a dragon as old as it gets. */
    private static long old() {
        return YoungDragonConfig.ageStepTicks() * Math.max(1, YoungDragonConfig.ageSteps()) + 1;
    }

    /** Makes nest {@code w}'s dragon old (alive since long ago, not since the world began) and forgets any brood. */
    private static void makeOld(ServerLevel end, Domain w) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long now = end.getGameTime();
        reg.restore(w.key(), new DomainRegistry.Entry(DomainState.ACTIVE, now - old() - 10, now - old()));
        reg.clearBrood(w.key());
    }

    /** Puts nest {@code w} back as it was found (alive, ageless) and forgets every young of it. */
    private static void reset(ServerLevel end, Domain w) {
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        for (var y : reg.youngOf(w.key())) {
            var d = YoungDragons.find(end, y);
            if (d != null) d.discard();
            reg.removeYoung(y.key());
        }
        long now = end.getGameTime();
        reg.restore(w.key(), new DomainRegistry.Entry(DomainState.ACTIVE, now, now));
        reg.clearBrood(w.key());
    }

    /**
     * A wild nest near the origin other than the one the wild dragon tests use (they raise its dragon, and a chunk this
     * test loaded and let go just before is still on its way out then).
     */
    private static Domain nest(GameTestHelper h) {
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        Domain theirs = WildDragonGameTests.someWildNest(l);
        for (int r = 0; r <= 4; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    for (Domain w : l.cluster(i, j).wild()) if (theirs == null || w.key() != theirs.key()) return w;
                }
        throw new net.minecraft.gametest.framework.GameTestAssertException("no second wild nest near the origin");
    }

    /** A young dragon on its island (an End Stone pad: the game-test End is void). */
    private static YoungDragon raiseYoung(ServerLevel end, DomainRegistry.Young y) {
        BlockPos home = YoungDragons.home(end, y);
        end.getChunk(home.getX() >> 4, home.getZ() >> 4);
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) end.setBlock(new BlockPos(home.getX() + dx, 60, home.getZ() + dz), Blocks.END_STONE.defaultBlockState(), 2);
        YoungDragon d = ModYoungDragons.YOUNG_DRAGON.get().create(end);
        BlockPos ground = new BlockPos(home.getX(), 61, home.getZ());
        d.settle(ground, y.key());
        d.moveTo(ground.getX() + 0.5, ground.getY() + 12, ground.getZ() + 0.5);
        end.addFreshEntity(d);
        DomainRegistry.get(end.getServer()).setYoungDragon(y.key(), d.getUUID());
        return d;
    }

    @GameTest(template = "empty5", batch = "young1")
    public static void youngSettleOnlyAtOldNestsAndMakeRealDomains(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Domain w = nest(h);
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        int e = EndLattice.get(end.getServer()).settings().endScale();
        try {
            reset(end, w);
            // a young dragon (a fresh world's, or one just come back) has no young
            long now = end.getGameTime();
            reg.restore(w.key(), new DomainRegistry.Entry(DomainState.ACTIVE, now - 10, now - 5));
            h.assertTrue(YoungDragons.settle(end, w, ANY).isEmpty() && reg.youngOf(w.key()).isEmpty(), "young settled round a young dragon's nest");
            makeOld(end, w);
            List<DomainRegistry.Young> young = YoungDragons.settle(end, w, ANY);
            h.assertTrue(!young.isEmpty() && young.size() <= YoungDragonConfig.max(), "an old nest settled " + young.size() + " young");
            h.assertTrue(YoungDragons.settle(end, w, ANY).isEmpty(), "the nest settled young twice in one life");
            for (var y : young) {
                Domain d = y.domain();
                double dist = w.distance(d.centerX(), d.centerZ());
                h.assertTrue(dist >= w.radius() * YoungDragonConfig.rimMin() - 2 && dist <= w.radius() * YoungDragonConfig.rimMax() + 2,
                        "a young dragon settled " + dist + " from its nest, not at the rim of " + w.radius());
                h.assertTrue(Math.abs(d.radius() - EndLattice.get(end.getServer()).settings().wildRadius() * YoungDragonConfig.radiusShare()) <= 1,
                        "a young domain's radius is " + d.radius());
                double x = d.centerX() * e + 0.5, z = d.centerZ() * e + 0.5;
                h.assertTrue(d.equals(Domains.at(end, x, z)), "the domain questions do not see the young domain at its centre: " + Domains.at(end, x, z));
                h.assertTrue(d.equals(Domains.livingAt(end, x, z)), "the young domain does not live");
                h.assertTrue(Domains.life(end, x, z) >= 0.99, "no life at a young domain's centre");
                double out = (d.centerX() + (d.centerX() - w.centerX()) / dist * d.radius() * 0.9) * e;
                double outZ = (d.centerZ() + (d.centerZ() - w.centerZ()) / dist * d.radius() * 0.9) * e;
                h.assertTrue(Domains.life(end, out, outZ) > 0, "the young domain does not push life outward from its parent");
                h.assertTrue(Domains.sources(end, x, z).stream().anyMatch(s -> Math.abs(s.radius() - d.radius() * e) < 1e-6), "the young domain is not sent to clients");
            }
            h.succeed();
        } finally {
            reset(end, w);
        }
    }

    @GameTest(template = "empty5", batch = "young2")
    public static void aYoungDomainNeverOverlapsAnotherDragonsDomain(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Domain w = nest(h);
        ClusterLattice l = EndLattice.get(end.getServer());
        try {
            reset(end, w);
            makeOld(end, w);
            var young = YoungDragons.settle(end, w, ANY);
            h.assertTrue(!young.isEmpty(), "no young settled");
            for (var y : young) {
                Domain d = y.domain();
                for (Domain o : Domains.around(l, d.centerX(), d.centerZ())) {
                    if (o.key() == d.key() || o.key() == w.key()) continue;
                    double gap = Math.hypot(o.centerX() - d.centerX(), o.centerZ() - d.centerZ());
                    h.assertTrue(gap >= d.radius() + o.radius(), "young domain " + d + " overlaps " + o + " (" + gap + " apart)");
                }
            }
            // a nest ringed in by its own young has no room for more: none settle, rather than overlap
            var again = YoungDragons.place(end, w, ANY);
            for (var y : again)
                for (var z : young)
                    h.assertTrue(Math.hypot(y.x() - z.x(), y.z() - z.z()) >= y.radius() + z.radius(), "a second brood overlaps the first");
            h.succeed();
        } finally {
            reset(end, w);
        }
    }

    /**
     * It flees, never fights and drops nothing. This was flaky ("did not flee: 3.0 -> 5.66" in CI): the young dragon
     * kept its type's full 16 x 6.4 box (now fixed, and checked here), so in the runner's barrier-walled 5x5 box it had
     * to climb out over the wall before it could flee; once out it was past the chunks forced for the box, where an
     * entity stops ticking, so at a grid spot near a chunk edge it froze a block or two out. Now it flees across a
     * 27-wide box (every chunk of it forced), its flight is measured from the moment it starts fleeing, before it can
     * reach the far wall, and the mock players finished tests left lying about (this batch runs alone) are put away
     * first: it flees the nearest player, and one in a neighbouring box would turn it back. Only things that came
     * after its death count as its drops (a wide box also holds what neighbouring tests left).
     */
    @GameTest(template = "empty27", batch = "young3", timeoutTicks = 300)
    public static void aYoungDragonFleesNeverFightsAndDropsAScaleAndXp(GameTestHelper h) {
        for (var other : h.getLevel().getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, h.getBounds().inflate(64)))
            other.discard();
        YoungDragon d = h.spawn(ModYoungDragons.YOUNG_DRAGON.get(), new BlockPos(16, 3, 13));
        h.assertTrue(Math.abs(d.getBbWidth() - 16.0 * YoungDragonConfig.renderScale()) < 1e-3, "a young dragon's box is " + d.getBbWidth() + " wide");
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(d.getX() + 3, d.getY(), d.getZ());
        float hp = p.getHealth();
        double[] start = new double[1];
        java.util.Set<java.util.UUID> before = new java.util.HashSet<>();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(d.mode() == YoungDragon.FLEE_MODE, "the young dragon never noticed the player"))
                .thenExecute(() -> start[0] = Math.hypot(d.getX() - p.getX(), d.getZ() - p.getZ()))
                .thenExecuteAfter(20, () -> {
                    double now = Math.hypot(d.getX() - p.getX(), d.getZ() - p.getZ());
                    h.assertTrue(now > start[0] + 4, "the young dragon did not flee: " + start[0] + " -> " + now);
                    h.assertTrue(d.getTarget() == null && p.getHealth() >= hp, "the young dragon fought");
                    for (var e : h.getLevel().getEntities((net.minecraft.world.entity.Entity) null, new AABB(d.blockPosition()).inflate(16), YoungDragonGameTests::isDrop))
                        before.add(e.getUUID());
                    d.hurt(h.getLevel().damageSources().playerAttack(p), 1000.0F);
                    p.discard();
                })
                .thenExecuteAfter(30, () -> {
                    h.assertTrue(d.isRemoved() || d.isDeadOrDying(), "it did not die");
                    var dropped = h.getLevel().getEntities((net.minecraft.world.entity.Entity) null, new AABB(d.blockPosition()).inflate(16),
                            e -> isDrop(e) && !before.contains(e.getUUID()));
                    h.assertTrue(dropped.stream().anyMatch(e -> e instanceof net.minecraft.world.entity.item.ItemEntity i
                            && i.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())), "a young dragon killed by a player dropped no Dragon Scale: " + dropped);
                    h.assertTrue(YoungDragonConfig.xp() == 0 || dropped.stream().anyMatch(e -> e instanceof net.minecraft.world.entity.ExperienceOrb),
                            "a young dragon killed by a player gave no experience");
                })
                .thenSucceed();
    }

    /**
     * A player crouching with a Grazer Flank does not startle a young dragon; fed, it eats (the flank used up), stays
     * calm even for a player standing, sheds one Wing Membrane and no second one inside fedShedTicks (kept through a
     * save); a hurt ends its calm and it flees. Same wide box and lone batch as the flight test.
     */
    @GameTest(template = "empty27", batch = "young7", timeoutTicks = 300)
    public static void aYoungDragonFedAGrazerFlankCalmsAndShedsAWingMembrane(GameTestHelper h) {
        for (var other : h.getLevel().getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, h.getBounds().inflate(64)))
            other.discard();
        YoungDragon d = h.spawn(ModYoungDragons.YOUNG_DRAGON.get(), new BlockPos(16, 3, 13));
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false; // food is used up
        p.moveTo(d.getX() + 3, d.getY(), d.getZ());
        p.setShiftKeyDown(true);
        net.minecraft.world.item.ItemStack flank = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.GRAZER_FLANK.get(), 3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, flank);
        h.assertTrue(YoungDragon.offering(p), "a crouching player holding a Grazer Flank is not offering it");
        java.util.Set<java.util.UUID> before = new java.util.HashSet<>();
        h.startSequence()
                .thenExecuteAfter(30, () -> {
                    h.assertTrue(d.mode() != YoungDragon.FLEE_MODE, "a young dragon fled a player creeping up with its food");
                    for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(d.blockPosition()).inflate(16)))
                        before.add(e.getUUID());
                    h.assertTrue(d.feed(h.getLevel(), p, flank), "a first meal shed no Wing Membrane");
                    h.assertTrue(flank.getCount() == 2, "the flank was not eaten");
                    h.assertTrue(d.isCalm(), "a fed young dragon is not calm");
                    p.setShiftKeyDown(false);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                })
                .thenExecuteAfter(20, () -> {
                    h.assertTrue(d.mode() != YoungDragon.FLEE_MODE, "a calm young dragon fled a standing player");
                    var shed = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(d.blockPosition()).inflate(16),
                            e -> !before.contains(e.getUUID()) && e.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.WING_MEMBRANE.get()));
                    h.assertTrue(shed.size() == 1, "a fed young dragon shed " + shed.size() + " Wing Membranes");
                    shed.forEach(net.minecraft.world.entity.Entity::discard);
                    h.assertFalse(YoungDragonConfig.fedShedTicks() > 0 && d.feed(h.getLevel(), p, flank), "a second meal inside fedShedTicks shed again");
                    h.assertTrue(flank.getCount() == 1, "the second flank was not eaten");
                    net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                    d.saveWithoutId(tag);
                    YoungDragon copy = ModYoungDragons.YOUNG_DRAGON.get().create(h.getLevel());
                    copy.load(tag);
                    h.assertTrue(copy.isCalm() && copy.shedReadyAt() == d.shedReadyAt(), "a fed young dragon forgot its meal through a save");
                    d.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
                    h.assertFalse(d.isCalm(), "a hurt young dragon stayed calm");
                })
                .thenWaitUntil(() -> h.assertTrue(d.mode() == YoungDragon.FLEE_MODE, "a hurt young dragon did not flee"))
                .thenExecute(() -> {
                    d.discard();
                    p.discard();
                })
                .thenSucceed();
    }

    /** A young dragon sitting on a stage of End Stone, 20 up (over the plot's barrier lid), with no one else about. */
    /** It does nothing for itself on its perch: it would set off late, or from outside the test where the world may not tick. */
    private static void noStroll(GameTestHelper h, YoungDragon d) {
        h.onEachTick(() -> {
            if (d.mode() == YoungDragon.PERCH_MODE) io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(d);
        });
    }

    private static YoungDragon sitting(GameTestHelper h) {
        for (var other : h.getLevel().getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, h.getBounds().inflate(64))) other.discard();
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(x, 20, z, net.minecraft.world.level.block.Blocks.END_STONE);
        YoungDragon d = h.spawn(ModYoungDragons.YOUNG_DRAGON.get(), new BlockPos(13, 21, 13));
        d.settle(d.blockPosition(), 0);
        d.sit(4000);
        return d;
    }

    /** On its perch it freezes and stares at a player who comes near, then bolts; one who sneaks at the same distance it has not noticed. */
    @GameTest(template = "empty27", batch = "young8", timeoutTicks = 200)
    public static void aPerchedYoungDragonFreezesBeforeItBolts(GameTestHelper h) {
        YoungDragon d = sitting(h);
        var p = h.makeMockServerPlayerInLevel();
        p.setShiftKeyDown(true);
        p.moveTo(d.getX() + YoungDragonConfig.fleeDistance() * 0.75, d.getY(), d.getZ());
        h.startSequence()
                .thenExecuteAfter(30, () -> {
                    h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && !d.isStartled(), "it noticed a player sneaking far off");
                    p.setShiftKeyDown(false);
                })
                .thenExecuteAfter(12, () -> h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && d.isStartled(), "it did not freeze first (mode " + d.mode() + ")"))
                .thenWaitUntil(() -> h.assertTrue(d.mode() == YoungDragon.FLEE_MODE, "it never fled"))
                .thenExecute(() -> {
                    d.discard();
                    p.discard();
                })
                .thenSucceed();
    }

    /** Curled up on its perch it sleeps, gets up in time to fly on, and wakes to a player who walks up. */
    @GameTest(template = "empty27", batch = "young14", timeoutTicks = 200)
    public static void aNappingYoungDragonWakes(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.sit(100);
        d.napNow();
        h.assertTrue(d.isAsleep(), "it does not nap");
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(d.getX() + YoungDragonConfig.fleeDistance() + 20, d.getY(), d.getZ());
        h.startSequence()
                .thenExecuteAfter(20, () -> h.assertTrue(d.isAsleep(), "it woke for nothing"))
                .thenExecuteAfter(40, () -> {
                    h.assertTrue(!d.isAsleep() && d.isPerched(), "it does not get up before it has to fly (mode " + d.mode() + ")");
                    d.sit(4000);
                    d.napNow();
                    p.moveTo(d.getX() + YoungDragonConfig.fleeDistance() * 0.75, d.getY(), d.getZ());
                })
                .thenExecuteAfter(12, () -> h.assertTrue(!d.isAsleep() && d.isStartled(), "it slept through a player walking up"))
                .thenExecute(() -> {
                    d.discard();
                    p.discard();
                })
                .thenSucceed();
    }

    /** Asleep it still flinches awake at any blow, and gets up when whoever fed it walks off. */
    @GameTest(template = "empty27", batch = "young15", timeoutTicks = 200)
    public static void aNappingYoungDragonIsWokenByWhatMatters(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.sit(4000);
        d.napNow();
        d.hurt(d.damageSources().generic(), 1);
        h.assertTrue(!d.isAsleep(), "it slept through a blow");
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(d.getX() + 2, d.getY(), d.getZ());
        d.feed(h.getLevel(), p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHORUS_FRUIT));
        d.napNow();
        h.startSequence()
                .thenExecuteAfter(30, () -> {
                    h.assertTrue(d.isAsleep(), "it does not sleep beside whoever fed it");
                    p.moveTo(d.getX() + 24, d.getY(), d.getZ());
                })
                .thenExecuteAfter(15, () -> h.assertTrue(!d.isAsleep(), "it sleeps on while whoever fed it walks off"))
                .thenExecute(() -> {
                    d.discard();
                    p.discard();
                })
                .thenSucceed();
    }

    /** It pounces at a small creature in play, hurting nothing, and sits again where it came down. */
    @GameTest(template = "empty27", batch = "young9", timeoutTicks = 200)
    public static void aYoungDragonPouncesInPlay(GameTestHelper h) {
        YoungDragon d = sitting(h);
        var hen = h.spawn(net.minecraft.world.entity.EntityType.CHICKEN, new BlockPos(20, 21, 13));
        hen.setNoAi(true);
        double far = d.distanceTo(hen);
        hen.setCustomName(net.minecraft.network.chat.Component.literal("Kept"));
        hen.setOnGround(true);
        h.assertFalse(d.goPounce(h.getLevel()), "it pounces at a pet");
        hen.setCustomName(null);
        h.assertTrue(d.goPounce(h.getLevel()), "it sees nothing to pounce at");
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(d.mode() == YoungDragon.PERCH_MODE, "it does not sit down again (mode " + d.mode() + ")"))
                .thenExecute(() -> {
                    h.assertTrue(d.distanceTo(hen) < far * 0.5, "it never got near: " + d.distanceTo(hen));
                    h.assertTrue(hen.isAlive() && hen.getHealth() == hen.getMaxHealth(), "it hurt what it plays with");
                    d.discard();
                    hen.discard();
                })
                .thenSucceed();
    }

    /** Fed, it comes down beside whoever fed it. */
    @GameTest(template = "empty27", batch = "young10", timeoutTicks = 600)
    public static void aFedYoungDragonKeepsNearWhoFedIt(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 21, 2.5)));
        d.settle(d.blockPosition(), 0);
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(16.5, 21, 16.5))); // 20 off; it lands within 8 blocks and swings 2 wide: past the test's edge the world may not tick, and it would hang there
        d.feed(h.getLevel(), p, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.GRAZER_FLANK.get(), 1));
        d.sit(4000);
        noStroll(h, d);
        h.succeedWhen(() -> {
            h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && d.distanceTo(p) < 12, "mode " + d.mode() + ", " + d.distanceTo(p) + " off");
            d.discard();
            p.discard();
        });
    }

    /** Neither a wall between them nor the feeder standing in its way keeps it from landing: it comes in from above. */
    @GameTest(template = "empty27", batch = "young11", timeoutTicks = 600)
    public static void aFedYoungDragonComesOverAWallToWhoFedIt(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 21, 2.5)));
        d.settle(d.blockPosition(), 0);
        for (int z = 0; z < 27; z++) for (int y = 21; y < 25; y++) h.setBlock(6, y, z, net.minecraft.world.level.block.Blocks.END_STONE); // too far from who fed it to land on
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(16.5, 21, 16.5))); // 20 off; it lands within 8 blocks and swings 2 wide: past the test's edge the world may not tick, and it would hang there
        d.feed(h.getLevel(), p, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.GRAZER_FLANK.get(), 1));
        d.sit(4000);
        noStroll(h, d);
        h.succeedWhen(() -> {
            h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && d.distanceTo(p) < 12, "mode " + d.mode() + ", " + d.distanceTo(p) + " off");
            d.discard();
            p.discard();
        });
    }

    /** A tree's crown high over the feeder: it lands beside the crown's shade, not on the leaves. */
    @GameTest(template = "empty27", batch = "young12", timeoutTicks = 600)
    public static void aFedYoungDragonDoesNotLandOnTheTreeOverWhoFedIt(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 21, 2.5)));
        d.settle(d.blockPosition(), 0);
        var leaves = net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int x = 12; x < 21; x++) for (int z = 12; z < 21; z++) h.setBlock(x, 33, z, leaves);
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(16.5, 21, 16.5))); // 20 off; it lands within 8 blocks and swings 2 wide: past the test's edge the world may not tick, and it would hang there
        d.feed(h.getLevel(), p, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.GRAZER_FLANK.get(), 1));
        d.sit(4000);
        noStroll(h, d);
        h.succeedWhen(() -> {
            h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && d.distanceTo(p) < 12, "mode " + d.mode() + ", " + d.distanceTo(p) + " off");
            d.discard();
            p.discard();
        });
    }

    /** A trunk beside its line, where only its wing meets it, does not hold it up. */
    @GameTest(template = "empty27", batch = "young13", timeoutTicks = 600)
    public static void aFedYoungDragonComesPastATrunkAtItsWing(GameTestHelper h) {
        YoungDragon d = sitting(h);
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 21, 2.5)));
        d.settle(d.blockPosition(), 0);
        for (int y = 21; y < 30; y++) h.setBlock(11, y, 9, net.minecraft.world.level.block.Blocks.END_STONE);
        for (int y = 21; y < 30; y++) h.setBlock(9, y, 11, net.minecraft.world.level.block.Blocks.END_STONE);
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(16.5, 21, 16.5))); // 20 off; it lands within 8 blocks and swings 2 wide: past the test's edge the world may not tick, and it would hang there
        d.feed(h.getLevel(), p, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.GRAZER_FLANK.get(), 1));
        d.sit(4000);
        noStroll(h, d);
        h.succeedWhen(() -> {
            h.assertTrue(d.mode() == YoungDragon.PERCH_MODE && d.distanceTo(p) < 12, "mode " + d.mode() + ", " + d.distanceTo(p) + " off");
            d.discard();
            p.discard();
        });
    }

    private static boolean isDrop(net.minecraft.world.entity.Entity e) {
        return e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb;
    }

    @GameTest(template = "empty5", batch = "young4", timeoutTicks = 200)
    public static void hurtingAYoungDragonSendsItsParentAfterYou(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Domain w = nest(h);
        int e = EndLattice.get(end.getServer()).settings().endScale();
        ClusterDragon parent = null;
        YoungDragon d = null;
        try {
            reset(end, w);
            makeOld(end, w);
            var young = YoungDragons.settle(end, w, ANY);
            h.assertTrue(!young.isEmpty(), "no young settled");
            parent = WildDragonGameTests.raise(end, w, e);
            h.assertTrue(parent != null, "no wild dragon rose over the nest");
            parent.setNoAi(true);
            d = raiseYoung(end, young.get(0));
            h.assertTrue(!parent.isHunting(), "the parent hunted before anything happened");
            var p = h.makeMockServerPlayerInLevel();
            d.hurt(end.damageSources().playerAttack(p), 1.0F);
            h.assertTrue(parent.isHunting() && p.getUUID().equals(parent.huntTarget()), "hurting a young dragon did not send its parent");
            h.assertTrue(!parent.calm(), "the parent stayed calm");
            h.assertTrue(parent.fighters().has(p.getUUID()), "the attacker is not in the parent's fight");
            h.assertTrue(d.mode() == YoungDragon.FLEE_MODE, "the young dragon did not flee its attacker");
            p.discard();
            h.succeed();
        } finally {
            if (parent != null && !parent.isRemoved()) parent.discard();
            reset(end, w);
        }
    }

    @GameTest(template = "empty5", batch = "young5", timeoutTicks = 400)
    public static void whenTheParentDiesItsYoungScatterAndTheirDomainsFade(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Domain w = nest(h);
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        int e = EndLattice.get(end.getServer()).settings().endScale();
        try {
            reset(end, w);
            makeOld(end, w);
            var young = YoungDragons.settle(end, w, ANY);
            h.assertTrue(!young.isEmpty(), "no young settled");
            var y = young.get(0);
            YoungDragon d = raiseYoung(end, y);
            reg.setState(w.key(), DomainState.SLAIN, end.getGameTime());
            h.assertTrue(YoungDragons.onParentDied(end, w.key(), d.position().add(40, 0, 0)) == young.size(), "not every young scattered");
            h.assertTrue(reg.peek(y.key()).state() == DomainState.SLAIN && d.isLeaving(), "the young dragon did not scatter");
            double x = y.x() * e + 0.5, z = y.z() * e + 0.5;
            h.assertTrue(Domains.livingAt(end, x, z) == null, "the young domain still lives");
            double s = Domains.strength(reg.peek(y.key()), end.getGameTime() + EndOverhaulConfig.lifeFadeTicks() / 2);
            h.assertTrue(s > 0 && s < 1, "the young domain's life did not fade over life.fadeDays: " + s);
            // first it hangs there, turned to where its parent fell, and calls
            var from = d.position();
            for (int i = 0; i < YoungDragonConfig.mournTicks() - 5; i++) d.tick();
            h.assertTrue(!d.isRemoved() && d.position().distanceTo(from) < 8, "it left its slain parent without a look: " + d.position().distanceTo(from) + " off");
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(d.getYRot() + 90)) < 15, "it does not face its slain parent: " + d.getYRot());
            for (int i = 0; i <= YoungDragonConfig.leaveTicks() + 15 && !d.isRemoved(); i++) d.tick();
            h.assertTrue(d.isRemoved(), "the scattered young dragon did not leave");
            // one only seen after the kill (its island is far from the nest) turns to the nest and calls all the same
            YoungDragon late = raiseYoung(end, reg.young(y.key()));
            for (int i = 0; i < 100; i++) {
                late.tickCount++;
                late.tick();
            }
            h.assertTrue(late.isLeaving() && !late.isRemoved(), "a young dragon first seen after its parent's death did not stop to call");
            float toNest = (float) Math.toDegrees(Math.atan2(w.centerZ() * e - late.getZ(), w.centerX() * e - late.getX())) - 90;
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(late.getYRot() - toNest)) < 15, "it does not face the nest: " + late.getYRot() + ", not " + toNest);
            var there = late.position();
            late.hurt(end.damageSources().generic(), 1);
            for (int i = 0; i < 20; i++) late.tick();
            h.assertTrue(late.position().distanceTo(there) > 3, "hurt, it hangs there to be killed");
            late.discard();
            // once its life has faded, the young domain is forgotten
            long now = end.getGameTime();
            reg.restore(y.key(), new DomainRegistry.Entry(DomainState.SLAIN, now - EndOverhaulConfig.lifeFadeTicks() - 20, now - EndOverhaulConfig.lifeFadeTicks() - 1));
            YoungDragons.tickYoung(end);
            h.assertTrue(reg.young(y.key()) == null && reg.peek(y.key()) == null, "the faded young domain was kept");
            h.assertTrue(!DomainRegistry.youngDomains().contains(y.domain()), "the faded young domain is still asked about");
            h.succeed();
        } finally {
            reset(end, w);
        }
    }

    @GameTest(template = "empty5", batch = "young6")
    public static void ageStepsChangeADragonsSizeSpeedAndBreath(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        int steps = YoungDragonConfig.ageSteps();
        h.assertTrue(steps > 0, "dragonAge.steps is 0");
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        h.assertTrue(d.ageStep() == -1 && d.renderScale() == 1.0F, "a new dragon outside the End is not plain");
        d.setAgeStep(0);
        var young = d.ageParams();
        float youngScale = d.renderScale();
        h.assertTrue(d.ageLook() == DragonAge.YOUNG, "step 0 does not look young");
        d.setAgeStep(steps);
        var old = d.ageParams();
        h.assertTrue(d.ageLook() == DragonAge.OLD, "the last step does not look old");
        h.assertTrue(old.speed() < young.speed() && old.breathLength() > young.breathLength() && old.breathSize() > young.breathSize(),
                "an old dragon is not slower with a longer, heavier breath: " + young + " / " + old);
        h.assertTrue(Math.abs(d.renderScale() / youngScale - old.scale() / young.scale()) < 1e-4, "its size did not follow its age");
        // its perched breath and its fireball pools follow its age
        AreaEffectCloud flame = new AreaEffectCloud(h.getLevel(), 0, 0, 0);
        flame.setOwner(d);
        flame.setRadius(5.0F);
        flame.setDuration(200);
        flame.setParticle(ParticleTypes.DRAGON_BREATH);
        h.assertTrue(DragonBreathAge.age(flame) && Math.abs(flame.getRadius() - 5.0F * old.breathSize()) < 1e-3, "the breath is " + flame.getRadius() + " wide");
        h.assertFalse(DragonBreathAge.age(flame), "a breath cloud was sized twice");
        AreaEffectCloud pool = new AreaEffectCloud(h.getLevel(), 0, 0, 0);
        pool.setOwner(d);
        pool.setRadius(3.0F);
        pool.setDuration(600);
        pool.setRadiusPerTick(4.0F / 600);
        pool.setParticle(ParticleTypes.DRAGON_BREATH);
        DragonBreathAge.age(pool);
        h.assertTrue(pool.getDuration() == (int) Math.round(600 * old.breathLength()), "the fireball pool lasts " + pool.getDuration());
        // in the End its age is its domain's: an old domain's dragon is old, and one that came back starts young
        Domain w = nest(h);
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        try {
            ClusterDragon wild = ModDragon.CLUSTER_DRAGON.get().create(end);
            wild.setCell(w.cell());
            wild.setWild(w.wild());
            makeOld(end, w);
            wild.refreshAge(end);
            h.assertTrue(wild.ageStep() == steps, "an old domain's dragon is step " + wild.ageStep());
            reg.setState(w.key(), DomainState.SLAIN, end.getGameTime());
            reg.setState(w.key(), DomainState.ACTIVE, end.getGameTime());
            wild.refreshAge(end);
            h.assertTrue(wild.ageStep() == 0, "a dragon that came back is step " + wild.ageStep() + ", not young");
            h.assertTrue(Math.abs(wild.renderScale() - EndOverhaulConfig.wildDragonScale() * young.scale()) < 1e-4, "a young wild dragon is " + wild.renderScale());
            h.succeed();
        } finally {
            reset(end, w);
        }
    }
}
