package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.GuardedVaultBlock;
import io.github.rowena151.endoverhaul.block.TopVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.custodian.CustodianRules;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Custodian (docs/19): watched it is rigid, slow and armoured; unwatched it blinks beside you and stands open;
 * Pinned it never blinks; its top vault opens only on its death; its domain's death turns it into a Peeled.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CustodianGameTests {
    private static final BlockPos AT = new BlockPos(13, 1, 20), PLAYER = new BlockPos(13, 1, 10);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.SMOOTH_STONE);
    }

    private static Custodian custodian(GameTestHelper h, BlockPos at) {
        Custodian c = h.spawn(ModCustodian.CUSTODIAN.get(), at);
        c.setPersistenceRequired();
        c.setHome(h.absolutePos(at));
        return c;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(PLAYER));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    /** Aims the player's crosshair at the middle of its body every tick (true), or straight away from it (false). */
    private static void aim(GameTestHelper h, ServerPlayer p, Custodian c, boolean at) {
        h.onEachTick(() -> {
            Vec3 body = c.position().add(0, c.getBbHeight() / 2, 0);
            Vec3 look = at ? body : p.getEyePosition().scale(2).subtract(body);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, look);
            p.setYHeadRot(p.getYRot());
        });
    }

    private static void done(GameTestHelper h, ServerPlayer p, Custodian c) {
        h.getLevel().getServer().getPlayerList().remove(p);
        c.discard();
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 200)
    public static void watchedItIsSlowAndArmouredAndNeverBlinks(GameTestHelper h) {
        floor(h);
        Custodian c = custodian(h, AT);
        ServerPlayer p = player(h);
        aim(h, p, c, true);
        boolean[] opened = {false};
        h.onEachTick(() -> opened[0] |= c.phase() == Custodian.Phase.WINDUP || c.phase() == Custodian.Phase.OPEN);
        h.runAfterDelay(60, () -> {
            h.assertTrue(c.isWatched(), "a player's crosshair on it does not count as watching it");
            h.assertTrue(c.getTarget() == p, "it did not take the player on its floors");
            h.assertFalse(opened[0], "it wound up or blinked while watched");
            double want = EndOverhaulConfig.custodianSpeed() * EndOverhaulConfig.custodianWatchedSpeed();
            h.assertTrue(Math.abs(c.getAttributeValue(Attributes.MOVEMENT_SPEED) - want) < 1e-6,
                    "watched, its speed is " + c.getAttributeValue(Attributes.MOVEMENT_SPEED) + ", not the slow walk " + want);
            float before = c.getHealth();
            c.hurt(h.getLevel().damageSources().playerAttack(p), 10);
            float lost = before - c.getHealth();
            h.assertTrue(Math.abs(lost - 10 * CustodianRules.damageShare(false, EndOverhaulConfig.custodianShutDamage())) < 0.01,
                    "shut, a 10 hit took " + lost);
            done(h, p, c);
        });
    }

    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 300)
    public static void unwatchedItBlinksBesideYouAndStandsOpen(GameTestHelper h) {
        floor(h);
        Custodian c = custodian(h, AT);
        ServerPlayer p = player(h);
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 4));
        aim(h, p, c, false);
        boolean[] checked = {false};
        h.onEachTick(() -> {
            if (checked[0] || c.phase() != Custodian.Phase.OPEN) return;
            checked[0] = true;
            h.assertFalse(c.isWatched(), "it counts as watched with the player looking away");
            h.assertTrue(c.distanceTo(p) < 3.5, "it landed " + c.distanceTo(p) + " blocks from the player, not beside them");
            float before = c.getHealth();
            c.hurt(h.getLevel().damageSources().playerAttack(p), 10);
            h.assertTrue(Math.abs(before - c.getHealth() - 10) < 0.01, "open, a 10 hit took " + (before - c.getHealth()));
            h.runAfterDelay(EndOverhaulConfig.custodianOpenTicks() + 2, () -> {
                h.assertTrue(c.phase() != Custodian.Phase.OPEN, "its plates never shut again");
                done(h, p, c);
            });
        });
    }

    /** Its slab is raised before it falls: whoever steps out of reach in time is not hit. */
    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 200)
    public static void aStepBackSlipsItsSlab(GameTestHelper h) {
        floor(h);
        Custodian c = custodian(h, AT);
        ServerPlayer p = player(h);
        aim(h, p, c, true); // watched, it cannot blink after them
        p.moveTo(c.getX(), c.getY(), c.getZ() - 2);
        boolean[] raised = {false};
        h.onEachTick(() -> {
            if (raised[0] || !c.isSwinging()) return;
            raised[0] = true;
            float health = p.getHealth();
            h.assertTrue(health == p.getMaxHealth(), "it hit as it raised its slab");
            p.moveTo(p.getX(), p.getY(), p.getZ() - 4);
            h.runAfterDelay(EndOverhaulConfig.custodianSwingWindup() + 3, () -> {
                h.assertFalse(c.isSwinging(), "the slab never came down");
                double toward = Math.toDegrees(Math.atan2(-(p.getX() - c.getX()), p.getZ() - c.getZ()));
                h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(c.yBodyRot - toward)) < 45, "it swung facing " + c.yBodyRot + ", not " + toward);
                h.assertTrue(p.getHealth() == health, "it hit someone out of its reach");
                done(h, p, c);
            });
        });
    }

    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 200)
    public static void aPinnedCustodianNeverBlinks(GameTestHelper h) {
        floor(h);
        Custodian c = custodian(h, AT);
        c.addEffect(new MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModOvercharge.PINNED, 400));
        ServerPlayer p = player(h);
        aim(h, p, c, false);
        boolean[] moved = {false};
        h.onEachTick(() -> moved[0] |= c.phase() == Custodian.Phase.WINDUP || c.phase() == Custodian.Phase.OPEN);
        h.runAfterDelay(EndOverhaulConfig.custodianWakeTicks() + EndOverhaulConfig.custodianBlinkWindup() + 60, () -> {
            h.assertTrue(c.isPinned(), "the Pinned effect does not pin it");
            h.assertFalse(moved[0], "a Pinned Custodian wound up or blinked");
            double want = EndOverhaulConfig.custodianSpeed() * EndOverhaulConfig.custodianWatchedSpeed();
            h.assertTrue(Math.abs(c.getAttributeValue(Attributes.MOVEMENT_SPEED) - want) < 1e-6, "Pinned, it does not keep to the slow walk");
            done(h, p, c);
        });
    }

    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 100)
    public static void itsTopVaultOpensOnItsDeathNotItsAbsence(GameTestHelper h) {
        floor(h);
        var l = h.getLevel();
        BlockPos vault = new BlockPos(3, 1, 3);
        h.setBlock(vault, ModEnchanting.TOP_VAULT.get());
        BlockPos abs = h.absolutePos(vault);
        TopVaultBlockEntity v = (TopVaultBlockEntity) l.getBlockEntity(abs);
        // Lured away: it stands at the edge of its floors, out of sight of the vault.
        Custodian c = custodian(h, new BlockPos(13, 1, 13));
        c.setHome(abs);
        v.bindCustodian(c.getUUID());
        h.assertTrue(v.check(l), "the top vault opened while its Custodian lives, away from it");
        // Trying its vault turns it on you; opening anything else in its tower (a barrel, a door) is none of its business (plan 2026-12-28).
        ServerPlayer p = player(h);
        BlockPos barrel = new BlockPos(5, 1, 3);
        h.setBlock(barrel, Blocks.BARREL);
        net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(p, net.minecraft.world.InteractionHand.MAIN_HAND, h.absolutePos(barrel),
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(h.absolutePos(barrel)), net.minecraft.core.Direction.UP, h.absolutePos(barrel), false));
        h.assertTrue(c.getTarget() == null, "opening a barrel angered it");
        net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(p, net.minecraft.world.InteractionHand.MAIN_HAND, abs,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false));
        h.assertTrue(c.getTarget() == p && c.phase() == Custodian.Phase.WAKE, "trying its vault did not wake it");
        c.kill();
        h.assertFalse(v.check(l), "the top vault stayed chained after its Custodian died");
        h.assertFalse(l.getBlockState(abs).getValue(GuardedVaultBlock.SEALED), "the chains did not fall");
        l.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 100)
    public static void whenItsDomainDiesItComesLooseAndWalksOutAPeeled(GameTestHelper h) {
        floor(h);
        var l = h.getLevel();
        Custodian c = custodian(h, AT);
        c.setNoAi(true);
        // A domain of its own that no lattice cell has: the registry keeps it like any other.
        long key = 0x7C057D1A0L;
        c.setDomainKey(key);
        var reg = DomainRegistry.get(l.getServer());
        long now = l.getGameTime(), decay = EndOverhaulConfig.cityDecayDays() * 24000L;
        c.loosen(l);
        h.assertTrue(c.shed() == 0 && c.isAlive(), "it came loose with its domain never recorded dead");
        reg.restore(key, new DomainRegistry.Entry(DomainState.SLAIN, now - decay, now - decay / 2));
        c.loosen(l);
        int half = CustodianRules.platesShed(0.5, Custodian.PLATES.length);
        h.assertTrue(c.shed() == half && c.isAlive(), "half way through the decay it has shed " + c.shed() + " plates, not " + half);
        reg.restore(key, new DomainRegistry.Entry(DomainState.SLAIN, now - 2 * decay, now - decay - 1));
        Vec3 was = c.position();
        c.loosen(l);
        h.assertTrue(c.isRemoved(), "at the end of the decay the Custodian is still there");
        var peeled = l.getEntitiesOfClass(Peeled.class, new AABB(was, was).inflate(1), Peeled::isAlive);
        h.assertTrue(peeled.size() == 1, "no Peeled walked out where it stood (found " + peeled.size() + ")");
        peeled.forEach(Peeled::discard);
        reg.restore(key, new DomainRegistry.Entry(DomainState.ACTIVE, now, now));
        h.succeed();
    }

    /** The city's hook (EndCities.vault, as a fat tower's top room is placed): a Domain City's top vault comes with its Custodian. */
    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 100)
    public static void aDomainCitysTopVaultIsPlacedWithItsCustodian(GameTestHelper h) {
        floor(h);
        var l = h.getLevel();
        BlockPos chest = h.absolutePos(new BlockPos(13, 1, 13));
        l.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        var box = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(26, 10, 26)));
        io.github.rowena151.endoverhaul.city.EndCities.vault(l, chest, io.github.rowena151.endoverhaul.city.CityState.DOMAIN, box, true);
        h.assertTrue(l.getBlockState(chest).is(ModEnchanting.TOP_VAULT.get()), "the chest did not become the top vault");
        var keepers = l.getEntitiesOfClass(Custodian.class, new AABB(chest).inflate(4));
        h.assertTrue(keepers.size() == 1, keepers.size() + " Custodians stand by the new top vault, not one");
        Custodian c = keepers.get(0);
        h.assertTrue(((TopVaultBlockEntity) l.getBlockEntity(chest)).custodian().equals(c.getUUID()), "the top vault is not bound to its Custodian");
        h.assertTrue(chest.equals(c.home()) && c.isPersistenceRequired(), "the Custodian's home is not its vault, or it may despawn");
        h.assertTrue(c.blockPosition().equals(chest.relative(net.minecraft.core.Direction.SOUTH, 2)), "it does not stand in front of its vault: " + c.blockPosition());
        c.discard();
        // A decaying city's chest is a Cracked Vault, and nobody keeps it.
        BlockPos other = h.absolutePos(new BlockPos(3, 1, 3));
        l.setBlock(other, Blocks.CHEST.defaultBlockState(), 3);
        io.github.rowena151.endoverhaul.city.EndCities.vault(l, other, io.github.rowena151.endoverhaul.city.CityState.DECAYING, box, true);
        h.assertTrue(l.getEntitiesOfClass(Custodian.class, new AABB(other).inflate(4)).isEmpty(), "a Decaying City got a Custodian");
        h.succeed();
    }

    /**
     * Audit 2026-12-19 (combat D): only the gaze of the player it is after holds it shut. A friend watching it does
     * not, so it still blinks to its quarry and stands open; and two players on its floors give it more health.
     */
    @GameTest(template = "empty27", batch = "custodian_coop", timeoutTicks = 300)
    public static void aFriendsGazeDoesNotHoldItShutAndCoopScalesItsHealth(GameTestHelper h) {
        floor(h);
        Custodian c = custodian(h, AT);
        ServerPlayer p = player(h);
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 4));
        ServerPlayer q = player(h);
        Vec3 side = h.absoluteVec(new Vec3(4.5, 1, 12.5));
        q.moveTo(side.x, side.y, side.z, 0, 0);
        c.provoke(p, false);
        h.assertTrue(c.getTarget() == p && c.fightersCounted() == 2, "it counts " + c.fightersCounted() + " fighters on its floors, not 2");
        double want = EndOverhaulConfig.custodianHealth()
                * CustodianRules.healthMultiplier(2, EndOverhaulConfig.custodianHealthPerFighter(), EndOverhaulConfig.custodianMaxFighters());
        h.assertTrue(Math.abs(c.getMaxHealth() - want) < 0.01 && Math.abs(c.getHealth() - want) < 0.01,
                "with two fighters its health is " + c.getHealth() + "/" + c.getMaxHealth() + ", not " + want);
        aim(h, p, c, false);
        aim(h, q, c, true);
        h.succeedWhen(() -> {
            h.assertTrue(c.watchedBy(q), "the friend's crosshair is not on it");
            h.assertTrue(c.phase() == Custodian.Phase.OPEN, "watched only by a friend it never blinked open");
            h.assertFalse(c.isWatched(), "a friend's gaze counts as watching it");
            h.getLevel().getServer().getPlayerList().remove(q);
            done(h, p, c);
        });
    }

    /** Audit 2026-12-19 (combat D): on Peaceful it keeps its round and turns on nobody. */
    @GameTest(template = "empty27", batch = "custodian_peaceful", timeoutTicks = 100)
    public static void onPeacefulItTurnsOnNobody(GameTestHelper h) {
        floor(h);
        var server = h.getLevel().getServer();
        var was = h.getLevel().getDifficulty();
        server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
        Custodian c = custodian(h, AT);
        ServerPlayer p = player(h);
        c.provoke(p, true);
        h.assertTrue(c.getTarget() == null, "on Peaceful it turned on a player who opened its vault");
        h.runAfterDelay(40, () -> {
            boolean none = c.getTarget() == null && c.phase() == Custodian.Phase.STILL && c.isAlive();
            server.setDifficulty(was, true);
            h.assertTrue(none, "on Peaceful it took the player on its floors, or is gone");
            done(h, p, c);
        });
    }

    /** A walled room, 9 by 9 inside, {@code high} blocks to its ceiling, a vault in its middle, a passage along its east wall. */
    private static BlockPos hall(GameTestHelper h, int high) {
        floor(h);
        for (int x = 8; x <= 18; x++)
            for (int z = 8; z <= 18; z++)
                for (int y = 1; y <= high + 1; y++)
                    if (x == 8 || x == 18 || z == 8 || z == 18 || y == high + 1) h.setBlock(new BlockPos(x, y, z), Blocks.PURPUR_BLOCK);
        BlockPos vault = new BlockPos(13, 1, 13);
        h.setBlock(vault, ModEnchanting.TOP_VAULT.get());
        return vault;
    }

    /** Plan 2026-12-28: it minds only who comes into its room, whatever its size; not who passes behind a wall. It wakes first, for all to see. */
    @GameTest(template = "empty27", batch = "custodian_room", timeoutTicks = 200)
    public static void itWakesOnlyForWhoeverComesIntoItsRoom(GameTestHelper h) {
        BlockPos vault = hall(h, 6);
        h.setBlock(new BlockPos(13, 1, 8), Blocks.IRON_DOOR); // shut: a door is a wall to it
        h.setBlock(new BlockPos(13, 2, 8), Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        Custodian c = custodian(h, new BlockPos(13, 1, 15));
        c.setHome(h.absolutePos(vault));
        ServerPlayer p = player(h);
        aim(h, p, c, true);
        Vec3 out = h.absoluteVec(new Vec3(20.5, 1, 13.5)), in = h.absoluteVec(new Vec3(10.5, 1, 10.5));
        p.moveTo(out.x, out.y, out.z);
        BlockPos low = h.absolutePos(new BlockPos(9, 1, 9)), high = h.absolutePos(new BlockPos(17, 6, 17));
        float[] health = {0};
        h.startSequence().thenExecuteAfter(40, () -> {
            var room = c.room();
            h.assertTrue(room != null && room.equals(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(low, high)), "its room is " + room + ", not " + low + " to " + high);
            h.assertTrue(c.getTarget() == null, "someone behind the wall, " + c.distanceTo(p) + " blocks off, woke it");
            p.moveTo(in.x, in.y, in.z);
        }).thenWaitUntil(() -> h.assertTrue(c.phase() == Custodian.Phase.WAKE, "someone in its room did not wake it")).thenExecute(() -> health[0] = p.getHealth())
                .thenExecuteAfter(EndOverhaulConfig.custodianWakeTicks() - 2, () -> h.assertTrue(c.phase() == Custodian.Phase.WAKE && p.getHealth() == health[0] && !c.isSwinging(),
                        "it struck before it was awake")).thenExecuteAfter(4, () -> {
                    h.assertTrue(c.phase() != Custodian.Phase.WAKE && c.getTarget() == p, "it never finished waking");
                    done(h, p, c);
                });
    }

    /** Struck in its sleep, by whatever it was, it wakes for all to see before it does anything about it. */
    @GameTest(template = "empty27", batch = "custodian_struck", timeoutTicks = 100)
    public static void struckInItsSleepItWakesFirst(GameTestHelper h) {
        BlockPos vault = hall(h, 6);
        Custodian c = custodian(h, new BlockPos(13, 1, 15));
        c.setHome(h.absolutePos(vault));
        var husk = h.spawn(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(11, 1, 10));
        husk.setNoAi(true);
        h.runAfterDelay(20, () -> {
            h.assertTrue(c.phase() == Custodian.Phase.STILL, "it does not sleep");
            c.hurt(h.getLevel().damageSources().mobAttack(husk), 2);
            h.assertTrue(c.getTarget() == husk && c.phase() == Custodian.Phase.WAKE, "struck it goes for them out of its sleep: " + c.phase());
        });
        h.runAfterDelay(20 + EndOverhaulConfig.custodianWakeTicks() + 4, () -> {
            h.assertTrue(c.phase() != Custodian.Phase.WAKE && c.getTarget() == husk, "it never finished waking");
            husk.discard();
            c.discard();
            h.succeed();
        });
    }

    /** Plan 2026-12-28: no healing in a fight, however long nobody can get at each other; it mends once left alone for long enough. */
    @GameTest(template = "empty27", batch = "custodian_mends", timeoutTicks = 700)
    public static void itMendsOnlyLongAfterEveryoneIsGone(GameTestHelper h) {
        BlockPos vault = hall(h, 6);
        Custodian c = custodian(h, new BlockPos(13, 1, 15));
        c.setHome(h.absolutePos(vault));
        c.addEffect(new MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModOvercharge.PINNED, 400));
        ServerPlayer p = player(h);
        aim(h, p, c, true);
        // out of its reach on a pillar of its own room, as from where it used to heal 4 a second
        BlockPos perch = new BlockPos(9, 3, 9);
        h.setBlock(perch, Blocks.PURPUR_BLOCK);
        Vec3 on = h.absoluteVec(new Vec3(9.5, 4, 9.5)), away = h.absoluteVec(new Vec3(24.5, 1, 24.5));
        p.moveTo(on.x, on.y, on.z);
        p.setNoGravity(true);
        c.setHealth(40);
        int after = EndOverhaulConfig.custodianHealAfterTicks();
        float[] shot = new float[1];
        h.startSequence().thenExecuteAfter(120, () -> {
            h.assertTrue(c.getTarget() == p, "it did not turn on whoever stood in its room");
            h.assertTrue(c.getHealth() == 40, "it healed in a fight: " + c.getHealth());
            p.moveTo(away.x, away.y, away.z);
        }).thenExecuteAfter(after - 20, () -> h.assertTrue(c.getTarget() == null && c.getHealth() == 40, "it healed before it had been left alone long enough: " + c.getHealth()))
                .thenExecuteAfter(80, () -> {
                    h.assertTrue(c.getHealth() > 45, "left alone it does not mend: " + c.getHealth());
                    // shot at from where it can never follow, it goes on mending: nobody wears it down through a window
                    c.hurt(h.getLevel().damageSources().playerAttack(p), 4);
                    shot[0] = c.getHealth();
                    h.assertTrue(c.getTarget() == null, "it goes for someone it can never reach");
                }).thenExecuteAfter(30, () -> {
                    h.assertTrue(c.getHealth() > shot[0], "a shot from outside stopped its mending: " + c.getHealth());
                    done(h, p, c);
                });
    }

    /** Plan 2026-12-28: the vanilla top room is three high and it is 3.4: it used to choke in the ceiling and could neither walk nor blink. */
    @GameTest(template = "empty27", batch = "custodian_low", timeoutTicks = 500)
    public static void inALowRoomItStoopsAndStillFights(GameTestHelper h) {
        BlockPos vault = hall(h, 3);
        var l = h.getLevel();
        Custodian.placeAtVault(l, h.absolutePos(vault), net.minecraft.core.Direction.SOUTH,
                net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(26, 10, 26))));
        Custodian c = l.getEntitiesOfClass(Custodian.class, new AABB(h.absolutePos(vault)).inflate(4)).getFirst();
        float full = c.getHealth();
        ServerPlayer p = player(h);
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 600, 4));
        Vec3 in = h.absoluteVec(new Vec3(9.6, 1, 9.6));
        Vec3 was = c.position();
        h.startSequence().thenExecuteAfter(40, () -> {
            h.assertTrue(c.isStooped() && l.noCollision(c), "it stands in the ceiling: " + c.getBoundingBox());
            h.assertTrue(c.getHealth() == full, "the ceiling hurt it: " + c.getHealth());
            h.assertFalse(c.hurt(l.damageSources().inWall(), 5), "a wall hurts it");
            p.moveTo(in.x, in.y, in.z);
            aim(h, p, c, false);
        }).thenWaitUntil(() -> h.assertTrue(c.phase() == Custodian.Phase.OPEN, "in a low room it never blinks, so its plates never open")).thenExecute(() -> {
            h.assertTrue(l.noCollision(c) && c.position().distanceTo(was) > 1, "it blinked into the stone, or nowhere: " + c.position());
            done(h, p, c);
        });
    }

    /** Plan 2026-12-28: its death takes its plates off one by one, and they lie there a while. */
    @GameTest(template = "empty27", batch = "custodian_death", timeoutTicks = 200)
    public static void itsPlatesFallOneByOneAsItDies(GameTestHelper h) {
        floor(h);
        var l = h.getLevel();
        Custodian c = custodian(h, AT);
        c.setNoAi(true);
        AABB round = c.getBoundingBox().inflate(4);
        c.kill();
        int[] most = {0};
        h.onEachTick(() -> {
            if (c.isRemoved()) return;
            h.assertTrue(c.shed() <= most[0] + 1, "more than one plate fell at once");
            most[0] = c.shed();
        });
        h.startSequence().thenExecuteAfter(30, () -> h.assertTrue(!c.isRemoved() && c.shed() > 2 && c.shed() < Custodian.PLATES.length, "after 30 ticks " + c.shed() + " plates are off"))
                .thenWaitUntil(() -> h.assertTrue(c.isRemoved(), "it never broke apart")).thenExecute(() -> {
                    var plates = l.getEntitiesOfClass(io.github.rowena151.endoverhaul.custodian.FallenPlate.class, round);
                    h.assertTrue(plates.size() == Custodian.PLATES.length, plates.size() + " plates lie there, not " + Custodian.PLATES.length);
                    h.assertTrue(plates.stream().map(io.github.rowena151.endoverhaul.custodian.FallenPlate::bone).distinct().count() == plates.size(), "a plate fell twice");
                    plates.forEach(net.minecraft.world.entity.Entity::discard);
                }).thenSucceed();
    }

    /** Its round: at a wall it puts a piece back, at a window it looks out, by its vault it remembers. */
    @GameTest(template = "empty27", batch = "custodian", timeoutTicks = 3000)
    public static void itsRoundTakesItToWallsWindowsAndItsVault(GameTestHelper h) {
        floor(h);
        for (int x = 6; x <= 20; x++)
            for (int z = 6; z <= 20; z++)
                for (int y = 1; y <= 5; y++)
                    if (x == 6 || x == 20 || z == 6 || z == 20) h.setBlock(new BlockPos(x, y, z), y == 2 && (x + z) % 2 == 0 ? Blocks.MAGENTA_STAINED_GLASS : Blocks.PURPUR_BLOCK);
        BlockPos vault = new BlockPos(13, 1, 13);
        h.setBlock(vault, ModEnchanting.GUARDED_VAULT.get());
        Custodian c = h.spawn(ModCustodian.CUSTODIAN.get(), new BlockPos(9, 1, 9));
        c.setHome(h.absolutePos(vault));
        java.util.Set<String> did = new java.util.TreeSet<>();
        h.onEachTick(() -> {
            String now = c.manners().shown();
            if (now != null && now.startsWith("idle_") && c.manners().holding() && did.add(now)) {
                Vec3 look = Vec3.directionFromRotation(0, c.getYRot()); // its body: the head comes round after it
                if (now.equals("idle_window")) look = look.yRot(32 * net.minecraft.util.Mth.DEG_TO_RAD); // the clip turns its frame the rest of the way
                BlockPos before = BlockPos.containing(c.position().add(look));
                boolean wall = !h.getLevel().getBlockState(before).isAir() || !h.getLevel().getBlockState(before.above()).isAir();
                h.assertTrue(now.equals("idle_remember") || wall, "it does " + now + " before nothing, at " + c.position() + ", turned to " + c.getYRot());
            }
        });
        var way = h.startSequence();
        for (String clip : java.util.List.of("idle_tend", "idle_window", "idle_remember"))
            way = way.thenExecute(() -> c.sendTo(clip)).thenWaitUntil(() -> h.assertTrue(did.contains(clip), "it never came to " + clip));
        way.thenSucceed();
    }
}
