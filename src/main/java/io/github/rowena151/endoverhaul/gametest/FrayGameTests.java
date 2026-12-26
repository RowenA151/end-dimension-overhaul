package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.config.FlyerCombatConfig;
import io.github.rowena151.endoverhaul.config.FrayConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.effect.DazzledEffect;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.fray.Frays;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's creatures turned on each other (fray/Frays, 2026-12-22): who turns on whom, how a player brings it about, and what is theirs. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FrayGameTests {
    private FrayGameTests() {}

    // ---- the pen ----

    /** A dark stone room, 15 by 15 and 7 high inside: Crawlers shun light, and nothing walks out of it. */
    private static void room(GameTestHelper h) {
        for (int x = 0; x <= 16; x++)
            for (int z = 0; z <= 16; z++)
                for (int y = 0; y <= 8; y++)
                    if (y == 0 || y == 8 || x == 0 || x == 16 || z == 0 || z == 16) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
    }

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T m = type.create(h.getLevel());
        m.setPersistenceRequired();
        m.moveTo(h.absoluteVec(new Vec3(x, y, z)));
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** It stands there and can take it. */
    private static <T extends Mob> T post(GameTestHelper h, EntityType<T> type, double x, double z) {
        T m = sturdy(put(h, type, x, 1, z));
        m.setNoAi(true);
        return m;
    }

    private static <T extends Mob> T sturdy(T m) {
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.setHealth(1000);
        return m;
    }

    private static void dark(GameTestHelper h, Runnable setup, IntConsumer check) {
        room(h);
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(8, 1, 8), false), setup, check);
    }

    private static void strike(Mob by, LivingEntity who, float hurt) {
        who.invulnerableTime = 0;
        who.hurt(by.damageSources().mobAttack(by), hurt);
    }

    /** A player in the level whom creatures may hunt and whose kills count. */
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getAbilities().invulnerable = false;
        p.getAbilities().instabuild = false;
        p.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return p;
    }

    private static void gone(ServerPlayer p) {
        p.getServer().getPlayerList().remove(p);
    }

    // ---- who ----

    /** Every creature of the mod is said to fight, to flee or to stay out of it: a new one must choose. */
    @GameTest(template = "empty5")
    public static void everyCreatureHasATemper(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals(EndOverhaul.MODID)) continue;
            Entity e = t.create(h.getLevel());
            int n = (t.is(Frays.FIGHTS) ? 1 : 0) + (t.is(Frays.TIMID) ? 1 : 0) + (t.is(Frays.APART) ? 1 : 0);
            if (n != (e instanceof Mob ? 1 : 0)) wrong.add(BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath() + " is in " + n);
        }
        h.assertTrue(wrong.isEmpty(), "one of the tags fray/fights, timid and apart for each creature: " + wrong);
        h.succeed();
    }

    /** {@code v}, struck by {@code a}, must have it as its target within a few ticks. */
    private static void turns(GameTestHelper h, java.util.function.Supplier<Mob> victim, EntityType<? extends Mob> striker) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = sturdy(victim.get());
            m[1] = post(h, striker, 10.5, 8.5);
            strike(m[1], m[0], 1);
        }, t -> h.assertTrue(m[0].getTarget() == m[1], m[0].getType().toShortString() + " struck by " + m[1].getType().toShortString() + " is after " + m[0].getTarget()));
    }

    @GameTest(template = "empty27", batch = "frays1", timeoutTicks = 100)
    public static void aSeamCrawlerTurnsOnAPeeled(GameTestHelper h) {
        turns(h, () -> put(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 1, 8.5), ModPeeled.PEELED.get());
    }

    @GameTest(template = "empty27", batch = "frays1", timeoutTicks = 100)
    public static void aChorusColonyPuffsAwayWhoStrikesIt(GameTestHelper h) {
        Mob[] m = new Mob[2];
        Vec3[] at = {null};
        dark(h, () -> {
            m[0] = sturdy(put(h, ModCrawlers.CHORUS_CRAWLER.get(), 6.5, 1, 8.5));
            m[0].getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // the blow threw it just out of its puff's reach, now and then
            m[1] = post(h, ModShellless.SHELLLESS.get(), 7.5, 8.5);
            at[0] = m[1].position();
            m[0].getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // the blow would carry it to the very edge of its puff's reach
            strike(m[1], m[0], 1);
        }, t -> {
            h.assertTrue(m[0].getTarget() == null && Frays.foe(m[0]) == null, "it has nothing to fight with, and is after " + m[0].getTarget());
            h.assertTrue(m[1].position().distanceTo(at[0]) > 2, "whoever struck it is still beside it");
        });
    }

    @GameTest(template = "empty27", batch = "frays1", timeoutTicks = 100)
    public static void aChimeCrawlerTurnsOnAStilled(GameTestHelper h) {
        turns(h, () -> put(h, ModUnder.CHIME_CRAWLER.get(), 6.5, 1, 8.5), ModCityFolk.STILLED.get());
    }

    @GameTest(template = "empty27", batch = "frays1", timeoutTicks = 100)
    public static void aShelllessShulkerTurnsOnAnEnderman(GameTestHelper h) {
        turns(h, () -> put(h, ModShellless.SHELLLESS.get(), 6.5, 1, 8.5), EntityType.ENDERMAN);
    }

    @GameTest(template = "empty27", batch = "frays2", timeoutTicks = 100)
    public static void aPeeledTurnsOnASeamCrawler(GameTestHelper h) {
        turns(h, () -> put(h, ModPeeled.PEELED.get(), 6.5, 1, 8.5), ModCaves.SEAM_CRAWLER.get());
    }

    @GameTest(template = "empty27", batch = "frays2", timeoutTicks = 100)
    public static void anAberrantTurnsOnAKnucklebone(GameTestHelper h) {
        turns(h, () -> put(h, ModAberrant.ABERRANT.get(), 6.5, 1, 8.5), ModBoneShoals.KNUCKLEBONE.get());
    }

    @GameTest(template = "empty27", batch = "frays2", timeoutTicks = 100)
    public static void aStilledTurnsOnATearCube(GameTestHelper h) {
        turns(h, () -> put(h, ModCityFolk.STILLED.get(), 6.5, 1, 8.5), ModTearPond.TEAR_CUBE.get());
    }

    @GameTest(template = "empty27", batch = "frays2", timeoutTicks = 100)
    public static void aKnuckleboneTurnsOnASeamCrawler(GameTestHelper h) {
        turns(h, () -> put(h, ModBoneShoals.KNUCKLEBONE.get(), 6.5, 1, 8.5), ModCaves.SEAM_CRAWLER.get());
    }

    @GameTest(template = "empty27", batch = "frays3", timeoutTicks = 100)
    public static void aTearCubeTurnsOnAShelllessShulker(GameTestHelper h) {
        turns(h, () -> {
            TearCube c = put(h, ModTearPond.TEAR_CUBE.get(), 6.5, 1, 8.5);
            c.setSize(2, true);
            return c;
        }, ModShellless.SHELLLESS.get());
    }

    @GameTest(template = "empty27", batch = "frays3", timeoutTicks = 100)
    public static void anAwakeShellwardTurnsOnASeamCrawler(GameTestHelper h) {
        turns(h, () -> {
            Shellward s = put(h, ModKeeperCompanions.SHELLWARD.get(), 6.5, 1, 8.5);
            s.wake(null);
            return s;
        }, ModCaves.SEAM_CRAWLER.get());
    }

    @GameTest(template = "empty27", batch = "frays3", timeoutTicks = 100)
    public static void aChainboundCrawlerTurnsOnAShulker(GameTestHelper h) {
        turns(h, () -> put(h, ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), 6.5, 1, 8.5), EntityType.SHULKER);
    }

    @GameTest(template = "empty27", batch = "frays3", timeoutTicks = 100)
    public static void aWyrmShadowTurnsOnAPeeled(GameTestHelper h) {
        turns(h, () -> put(h, ModWyrms.WYRM_SHADOW.get(), 6.5, 5, 8.5), ModPeeled.PEELED.get());
    }

    @GameTest(template = "empty27", batch = "frays4", timeoutTicks = 200)
    public static void aWyrmWarnsAndThenTurnsOnAPeeled(GameTestHelper h) {
        turns(h, () -> put(h, ModWyrms.WYRM.get(), 6.5, 3, 8.5), ModPeeled.PEELED.get());
    }

    @GameTest(template = "empty27", batch = "frays4", timeoutTicks = 100)
    public static void breathGrazersPackUpAgainstASeamCrawler(GameTestHelper h) {
        Mob[] m = new Mob[4];
        dark(h, () -> {
            for (int i = 0; i < 3; i++) m[i] = put(h, ModGrazers.BREATH_GRAZER.get(), 4.5, 2, 4.5 + i * 4);
            m[3] = post(h, ModCaves.SEAM_CRAWLER.get(), 10.5, 8.5);
            strike(m[3], m[1], 1);
        }, t -> h.assertTrue(m[0].getTarget() == m[3] && m[2].getTarget() == m[3], "the wounded one flees, the others are after " + m[0].getTarget() + " and " + m[2].getTarget()));
    }

    @GameTest(template = "empty27", batch = "frays4", timeoutTicks = 100)
    public static void aCustodianTurnsOnWhoStrikesItOnItsFloors(GameTestHelper h) {
        turns(h, () -> {
            Custodian c = put(h, ModCustodian.CUSTODIAN.get(), 6.5, 1, 8.5);
            c.setHome(c.blockPosition());
            return c;
        }, ModPeeled.PEELED.get());
    }

    @GameTest(template = "empty27", batch = "frays4", timeoutTicks = 100)
    public static void anEndermanTurnsOnASeamCrawler(GameTestHelper h) {
        turns(h, () -> put(h, EntityType.ENDERMAN, 6.5, 1, 8.5), ModCaves.SEAM_CRAWLER.get());
    }

    /** Its own kind's stray blow is forgiven; a dragon and the Keeper neither turn on anyone nor are turned on. */
    @GameTest(template = "empty27", batch = "frays5", timeoutTicks = 100)
    public static void kinAndDragonsAndTheKeeperStayOutOfIt(GameTestHelper h) {
        Mob[] m = new Mob[6];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 3.5, 1, 3.5));
            m[1] = post(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 3.5);
            m[2] = sturdy(put(h, ModSkyLife.SKY_DRAGON.get(), 12.5, 3, 12.5));
            m[2].setNoAi(true);
            m[3] = sturdy(put(h, ModPeeled.PEELED.get(), 4.5, 1, 12.5));
            m[4] = sturdy(put(h, ModEntities.THRESHOLD_KEEPER.get(), 12.5, 1, 4.5));
            m[5] = post(h, ModShellless.SHELLLESS.get(), 8.5, 8.5);
            strike(m[1], m[0], 1);
            strike(m[2], m[3], 1);
            strike(m[5], m[4], 1);
            strike(m[5], m[2], 1);
        }, t -> {
            h.assertTrue(m[0].getTarget() != m[1] && m[3].getTarget() != m[2], "it turned on its own kind, or on a dragon");
            h.assertTrue(m[4].getTarget() != m[5] && ((ThresholdKeeper) m[4]).phase() == ThresholdKeeper.DORMANT, "the Keeper minds a Shellless Shulker");
            h.assertTrue(!((io.github.rowena151.endoverhaul.skylife.SkyDragon) m[2]).isHunting(), "a sky dragon hunts what grazed it");
            h.assertTrue(Frays.foe(m[0]) == null && Frays.foe(m[3]) == null && Frays.foe(m[4]) == null, "one of them holds a grudge");
            h.assertTrue(t > CaveGameTests.SETUP + 30, "waiting to see that they still don't");
        });
    }

    // ---- the fight ----

    /** Both fight with their own attacks until one is dead, and the winner has no foe left. */
    private static void toTheDeath(GameTestHelper h, EntityType<? extends Mob> one, EntityType<? extends Mob> other) {
        Mob[] m = new Mob[2];
        float[] low = {1, 1};
        int[] again = {0};
        dark(h, () -> {
            m[0] = put(h, one, 6.5, 1, 8.5);
            m[1] = put(h, other, 9.5, 1, 8.5);
            strike(m[0], m[1], 1);
        }, t -> {
            for (int i = 0; i < 2; i++) low[i] = Math.min(low[i], m[i].getHealth() / m[i].getMaxHealth());
            // one that is only swung at, and missed, never notices, and the other tires of it: twice more at most. A fight that both are in must not stop
            if ((low[0] == 1 || low[1] == 1) && again[0] < 2 && t % 50 == 0 && m[0].isAlive() && m[1].isAlive() && Frays.foe(m[0]) == null && Frays.foe(m[1]) == null) {
                again[0]++;
                strike(m[0], m[1], 0.1F);
            }
            h.assertTrue(!m[0].isAlive() || !m[1].isAlive(), "they still stand: " + m[0].getHealth() + " after " + m[0].getTarget() + ", " + m[1].getHealth() + " after " + m[1].getTarget());
            h.assertTrue(low[0] < 1 && low[1] < 1, "one of them never landed a blow");
            Mob winner = m[0].isAlive() ? m[0] : m[1];
            h.assertTrue(Frays.foe(winner) == null, "it still fights the dead");
        });
    }

    @GameTest(template = "empty27", batch = "frays6", timeoutTicks = 1200)
    public static void aSeamCrawlerAndAShelllessShulkerFightItOut(GameTestHelper h) {
        toTheDeath(h, ModCaves.SEAM_CRAWLER.get(), ModShellless.SHELLLESS.get());
    }

    @GameTest(template = "empty27", batch = "frays6", timeoutTicks = 1600)
    public static void aPeeledAndAStilledFightItOut(GameTestHelper h) {
        toTheDeath(h, ModPeeled.PEELED.get(), ModCityFolk.STILLED.get());
    }

    @GameTest(template = "empty27", batch = "frays6", timeoutTicks = 1600)
    public static void anAberrantAndAChainboundCrawlerFightItOut(GameTestHelper h) {
        toTheDeath(h, ModAberrant.ABERRANT.get(), ModKeeperCompanions.CHAINBOUND_CRAWLER.get());
    }

    /** A big Tear Cube has only its touch and its slam, and both hurt what it fights. */
    @GameTest(template = "empty27", batch = "frays6", timeoutTicks = 600)
    public static void aTearCubeHurtsWhatItFights(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            TearCube c = sturdy(put(h, ModTearPond.TEAR_CUBE.get(), 6.5, 1, 8.5));
            c.setSize(2, true); // too small to slam
            m[0] = sturdy(c);
            m[1] = post(h, ModPeeled.PEELED.get(), 10.5, 8.5);
            strike(m[1], c, 1);
        }, t -> h.assertTrue(m[1].getHealth() < 1000, "its touch never hurt; it is after " + m[0].getTarget() + ", " + m[0].distanceTo(m[1]) + " off"));
    }

    // The next two have a batch each: shot at, an Enderman lands up to 32 blocks off, and a test that ends clears its own room of
    // every creature, a guest from next door too.

    /** An open Shulker shoots back, and one that never opened is beaten open. */
    @GameTest(template = "empty27", batch = "frays16", timeoutTicks = 1600)
    public static void anEndermanBeatsAShulkerOpen(GameTestHelper h) {
        Mob[] m = new Mob[2];
        boolean[] opened = {false};
        dark(h, () -> {
            m[0] = sturdy(put(h, EntityType.ENDERMAN, 6.5, 1, 8.5));
            m[1] = put(h, EntityType.SHULKER, 9.5, 1, 8.5);
            h.assertTrue(Frays.setOn(m[0], m[1], null), "it wouldn't go for the Shulker");
        }, t -> {
            opened[0] |= m[1].getAttributeValue(Attributes.ARMOR) == 0;
            h.assertTrue(m[1].getHealth() <= m[1].getMaxHealth() * 0.6, "the Shulker still has " + m[1].getHealth() + " (opened: " + opened[0] + ")"); // near half it blinks off, maybe out of the room
            h.assertTrue(opened[0], "it was beaten shut");
        });
    }

    /** A shot sends it off, often to where it can't walk back from; it blinks back, and beats the Shulker all the same. */
    @GameTest(template = "empty27", batch = "frays17", timeoutTicks = 1600)
    public static void anEndermanShotAwayComesBack(GameTestHelper h) {
        Mob[] m = new Mob[2];
        boolean[] shot = {false};
        dark(h, () -> {
            m[0] = sturdy(put(h, EntityType.ENDERMAN, 6.5, 1, 8.5));
            m[1] = put(h, EntityType.SHULKER, 9.5, 1, 8.5);
            h.assertTrue(Frays.setOn(m[0], m[1], null), "it wouldn't go for the Shulker");
        }, t -> {
            if (!shot[0] && m[1].getHealth() < m[1].getMaxHealth()) {
                shot[0] = true;
                m[0].hurt(h.getLevel().damageSources().thrown(new Snowball(h.getLevel(), m[1]), m[1]), 1);
            }
            h.assertTrue(shot[0], "it never got a blow in");
            h.assertTrue(m[1].getHealth() <= m[1].getMaxHealth() * 0.6, "the Shulker still has " + m[1].getHealth() + ", the Enderman is " + m[0].distanceTo(m[1]) + " off, after " + m[0].getTarget());
        });
    }

    /** A wall between them is as good as far; and an Aberrant in reach of its own blink is never fetched there by this. */
    @GameTest(template = "empty27", batch = "frays18", timeoutTicks = 200)
    public static void anEndermanBlinksRoundAWall(GameTestHelper h) {
        Mob[] m = new Mob[3];
        boolean[] marked = {false};
        dark(h, () -> {
            for (int x = 1; x < 16; x++) for (int y = 1; y < 8; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
            m[0] = sturdy(put(h, EntityType.ENDERMAN, 8.5, 1, 4.5));
            m[1] = post(h, EntityType.PIG, 8.5, 9.0);
            m[2] = sturdy(put(h, ModAberrant.ABERRANT.get(), 2.5, 1, 14.5)); // 8 blocks off
            for (Mob o : new Mob[] {m[0], m[2]}) {
                o.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                h.assertTrue(Frays.setOn(o, m[1], null), "it wouldn't go for the pig");
            }
        }, t -> {
            Aberrant a = (Aberrant) m[2];
            marked[0] |= a.mood() == Aberrant.MARKING;
            if (!marked[0] && a.distanceTo(m[1]) < 6) h.fail("the Aberrant is there without its warning");
            h.assertTrue(marked[0], "the Aberrant never wound up its blink");
            h.assertTrue(m[0].hasLineOfSight(m[1]) && m[0].distanceTo(m[1]) < 6, "the Enderman is still behind the wall, " + m[0].distanceTo(m[1]) + " off");
        });
    }

    /** The mock-up's own: you step aside, the Shulker's bullet hits the Seam Crawler behind you, and it goes for the Shulker. */
    @GameTest(template = "empty27", batch = "frays7", timeoutTicks = 1200)
    public static void aStrayBulletSetsASeamCrawlerOnTheShulker(GameTestHelper h) {
        Mob[] m = new Mob[2];
        boolean[] lifted = {false}, bitten = {false};
        dark(h, () -> {
            m[0] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 5.5, 1, 8.5));
            m[1] = post(h, EntityType.SHULKER, 12.5, 8.5); // held there: a bullet that comes back to it would send it off through the roof
        }, t -> {
            if (!lifted[0] && t % 100 == 20) { // a bullet's first turn is anyone's guess, and some lose their way
                ShulkerBullet b = new ShulkerBullet(h.getLevel(), m[1], m[0], Direction.Axis.X);
                b.moveTo(m[1].getX() - 2, m[1].getY() + 0.5, m[1].getZ(), 0, 0);
                h.getLevel().addFreshEntity(b);
            }
            lifted[0] |= m[0].hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            h.assertTrue(lifted[0], "the bullet never found it");
            h.assertTrue(bitten[0] |= m[1].getLastHurtByMob() == m[0], "the Crawler never bit the Shulker: after " + m[0].getTarget() + ", " + m[0].distanceTo(m[1]) + " off");
        });
    }

    /** An Enderman is gone before a shot arrives, and still comes for whoever fired it. */
    @GameTest(template = "empty27", batch = "frays7", timeoutTicks = 200)
    public static void anEndermanComesForWhoShotAtIt(GameTestHelper h) {
        Mob[] m = new Mob[2];
        boolean[] came = {false};
        dark(h, () -> {
            m[0] = put(h, EntityType.ENDERMAN, 5.5, 1, 8.5);
            m[1] = post(h, EntityType.SHULKER, 12.5, 8.5);
            // an arrow, for it flies straight: a bullet's first turn is anyone's guess
            Arrow a = new Arrow(h.getLevel(), m[1], new ItemStack(Items.ARROW), null);
            a.setPos(m[0].getX() + 2.5, m[0].getY() + 1.4, m[0].getZ());
            a.shoot(-1, 0, 0, 1.5F, 0);
            h.getLevel().addFreshEntity(a);
        }, t -> h.assertTrue((came[0] |= Frays.foe(m[0]) == m[1] && m[0].getTarget() == m[1]) && m[0].getHealth() == m[0].getMaxHealth(), "it is after " + m[0].getTarget() + " with " + m[0].getHealth()));
    }

    // ---- how you bring it about ----

    /**
     * A Peeled strikes at a pig with {@code between} standing in front of it. It is put back on its place whenever it isn't
     * striking: it drifts otherwise, and from round the side nobody is in the way.
     */
    private static void cover(GameTestHelper h, EntityType<? extends Mob> between, double at, double pig, java.util.function.BiConsumer<Mob, Mob> check) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModPeeled.PEELED.get(), 6.0, 1, 8.5));
            m[1] = post(h, EntityType.PIG, pig, 8.5);
            m[2] = post(h, between, at, 8.5);
            m[0].setTarget(m[1]);
        }, t -> {
            SwingGoal s = m[0].goalSelector.getAvailableGoals().stream().map(g -> g.getGoal()).filter(SwingGoal.class::isInstance).map(SwingGoal.class::cast).findFirst().orElseThrow();
            if (!s.committed()) m[0].moveTo(h.absoluteVec(new Vec3(6.0, 1, 8.5)));
            if (m[0].getTarget() == null) m[0].setTarget(m[1]);
            check.accept(m[2], m[1]);
        });
    }

    /** A swipe at someone behind a creature that covers them lands on that one, and not on them. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 400)
    public static void aBlowLandsOnWhoeverIsInItsWay(GameTestHelper h) {
        cover(h, ModCityFolk.STILLED.get(), 6.92, 8.0, (cover, pig) -> {
            if (pig.getHealth() < 1000) h.fail("the blow went through the one in the way");
            h.assertTrue(cover.getHealth() < 1000, "the one in the way was never hit");
        });
    }

    /** The same when it stands right against the attacker, whose step carries it into the one in its way. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 400)
    public static void aBlowLandsOnWhoeverItTouches(GameTestHelper h) {
        cover(h, ModCityFolk.STILLED.get(), 6.6, 8.0, (cover, pig) -> {
            if (pig.getHealth() < 1000) h.fail("the blow went through the one it touches");
            h.assertTrue(cover.getHealth() < 1000, "the one it touches was never hit");
        });
    }

    /** A low creature is no cover from a tall one's swipe. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 400)
    public static void aSwipePassesOverALowCreature(GameTestHelper h) {
        cover(h, ModPrey.SCUTTER.get(), 6.92, 8.0, (low, pig) -> {
            if (low.getHealth() < 1000) h.fail("a Scutter took a swipe that goes over it");
            h.assertTrue(pig.getHealth() < 1000, "the pig was never hit");
        });
    }

    /** A whip comes down along a line: on a low creature a swipe would pass over, and on whoever is behind it. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 400)
    public static void aWhipLandsOnAllInItsLine(GameTestHelper h) {
        cover(h, ModPrey.SCUTTER.get(), 7.2, 8.4, (low, pig) ->
                h.assertTrue(low.getHealth() < 1000 && pig.getHealth() < 1000, "the one in the way has " + low.getHealth() + ", the one behind it " + pig.getHealth()));
    }

    /** One that misses lands on whoever stands there. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 400)
    public static void aDodgedBlowLandsOnWhoeverStandsThere(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModPeeled.PEELED.get(), 6.0, 1, 8.5));
            m[1] = post(h, EntityType.PIG, 7.3, 8.5);
            m[2] = post(h, ModShellless.SHELLLESS.get(), 7.4, 9.6);
            m[0].setTarget(m[1]);
        }, t -> {
            SwingGoal s = m[0].goalSelector.getAvailableGoals().stream().map(g -> g.getGoal()).filter(SwingGoal.class::isInstance).map(SwingGoal.class::cast).findFirst().orElseThrow();
            if (m[2].getHealth() == 1000) {
                // the pig is off as soon as the Peeled no longer turns with it, and back for the next try
                m[1].moveTo(h.absoluteVec(new Vec3(s.committed() ? 2.5 : 7.3, 1, 8.5)));
                if (m[0].getTarget() == null) m[0].setTarget(m[1]);
            }
            h.assertTrue(m[2].getHealth() < 1000 && m[1].getHealth() == 1000, "the bystander has " + m[2].getHealth() + ", the one that dodged " + m[1].getHealth());
        });
    }

    /** Named, on a lead, of the attacker's kind, a boss or no creature of the End: a stray blow spares them. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 100)
    public static void aStrayBlowSparesWhatIsYours(GameTestHelper h) {
        dark(h, () -> {
            Mob by = post(h, ModPeeled.PEELED.get(), 8.5, 8.5), wild = post(h, ModPrey.SCUTTER.get(), 7.5, 8.5), named = post(h, ModPrey.SCUTTER.get(), 9.5, 8.5);
            named.setCustomName(net.minecraft.network.chat.Component.literal("Pip"));
            h.assertTrue(Strays.fair(by, wild), "a wild Scutter is spared");
            h.assertFalse(Strays.fair(by, named), "a named one is not");
            h.assertFalse(Strays.fair(by, post(h, EntityType.PIG, 8.5, 7.5)), "a pig is not");
            h.assertFalse(Strays.fair(by, post(h, ModPeeled.PEELED.get(), 8.5, 10.5)), "its own kind is not");
            h.assertFalse(Strays.fair(by, post(h, ModEntities.THRESHOLD_KEEPER.get(), 12.5, 12.5)), "the Keeper is not");
        }, t -> {});
    }

    /** A Seam Crawler's pounce ends on whoever stands behind the one who stepped aside. */
    @GameTest(template = "empty27", batch = "frays8", timeoutTicks = 600)
    public static void aPounceLandsOnWhoeverItFliesInto(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 3.5, 1, 8.5));
            m[0].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); // only its leap brings it there
            m[1] = post(h, EntityType.PIG, 8.5, 8.5);
            m[2] = post(h, ModShellless.SHELLLESS.get(), 8.5, 9.2);
            ((SeamCrawler) m[0]).setPounceCooldown(0);
            m[0].setTarget(m[1]);
        }, t -> {
            if (m[2].getHealth() == 1000) {
                boolean flies = !m[0].onGround() && m[0].getDeltaMovement().horizontalDistance() > 0.15;
                if (flies) m[1].moveTo(h.absoluteVec(new Vec3(14.5, 1, 2.5))); // aside, once it is in the air
                else if (m[0].tickCount % 110 == 0) {
                    m[0].moveTo(h.absoluteVec(new Vec3(3.5, 1, 8.5)));
                    m[1].moveTo(h.absoluteVec(new Vec3(8.5, 1, 8.5)));
                    ((SeamCrawler) m[0]).setPounceCooldown(0);
                    m[0].setTarget(m[1]);
                }
            }
            h.assertTrue(m[2].getHealth() < 1000, "it never landed on the one beside it; the pig has " + m[1].getHealth());
        });
    }

    /** An Aberrant's blink finds its mark empty but for another creature: that one takes the claws. */
    @GameTest(template = "empty27", batch = "frays9", timeoutTicks = 200)
    public static void aDodgedBlinkClawsWhoeverStandsThere(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            Aberrant a = sturdy(put(h, ModAberrant.ABERRANT.get(), 3.5, 1, 8.5));
            m[0] = a;
            m[1] = post(h, EntityType.PIG, 9.5, 8.5);
            h.assertTrue(a.beginBlink(m[1]), "it found no spot");
            Vec3 mark = a.mark();
            m[1].moveTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)));
            m[2] = post(h, ModShellless.SHELLLESS.get(), 2.5, 13.5);
            m[2].moveTo(mark.add(0.9, 0, 0));
        }, t -> {
            h.assertTrue(((Aberrant) m[0]).lastBlinkHit() != null, "it has not landed yet");
            h.assertTrue(m[2].getHealth() < 1000, "the one at the mark is unhurt");
        });
    }

    /** A Shellward's Glare stops at the first in its light. */
    @GameTest(template = "empty27", batch = "frays9", timeoutTicks = 400)
    public static void aGlareBurnsTheFirstInItsLight(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            Shellward s = sturdy(put(h, ModKeeperCompanions.SHELLWARD.get(), 3.5, 1, 8.5));
            s.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            s.wake(null);
            m[0] = s;
            m[1] = post(h, EntityType.PIG, 12.5, 8.5);
            m[2] = post(h, ModPeeled.PEELED.get(), 8.5, 8.5);
            s.setTarget(m[1]);
        }, t -> {
            if (m[0].getTarget() == null) m[0].setTarget(m[1]);
            h.assertTrue(m[2].getHealth() < 1000 && m[1].getHealth() == 1000, "in the light: " + m[2].getHealth() + ", behind: " + m[1].getHealth());
        });
    }

    /** A Wyrm's dive bites whoever is on its way. */
    @GameTest(template = "empty27", batch = "frays9", timeoutTicks = 600)
    public static void aDiveBitesWhoeverIsInItsWay(GameTestHelper h) {
        Mob[] m = new Mob[6];
        dark(h, () -> {
            Wyrm w = sturdy(put(h, ModWyrms.WYRM.get(), 8.5, 4, 3.5));
            m[0] = w;
            m[1] = post(h, EntityType.PIG, 8.5, 8.5);
            for (int i = 0; i < 4; i++) m[2 + i] = post(h, ModPeeled.PEELED.get(), 8.5 + (i % 2 == 0 ? (i - 1) * 1.1 : 0), 8.5 + (i % 2 == 1 ? (i - 2) * 1.1 : 0));
            w.provoke(m[1]);
        }, t -> h.assertTrue(java.util.Arrays.stream(m, 2, 6).anyMatch(o -> o.getHealth() < 1000), "it bit none of those round the pig, which has " + m[1].getHealth()));
    }

    /** A Tear Cube's slam comes down on everyone there. */
    @GameTest(template = "empty27", batch = "frays9", timeoutTicks = 500)
    public static void aSlamHurtsEveryoneThere(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            TearCube c = put(h, ModTearPond.TEAR_CUBE.get(), 5.5, 1, 8.5);
            c.setSize(3, true);
            m[0] = c;
            m[1] = post(h, EntityType.PIG, 5.5 + c.getBbWidth() / 2 + FlyerCombatConfig.slamMin() + 1.2, 8.5);
            m[2] = post(h, ModPeeled.PEELED.get(), 5.5 + c.getBbWidth() / 2 + FlyerCombatConfig.slamMin() + 1.2, 9.9);
            c.setTarget(m[1]);
        }, t -> {
            if (m[0].getTarget() == null) m[0].setTarget(m[1]);
            h.assertTrue(m[2].getHealth() < 1000, "the bystander is unhurt; the pig has " + m[1].getHealth());
        });
    }

    /** Knocked hard into another, both are hurt and blame each other. */
    @GameTest(template = "empty27", batch = "frays10", timeoutTicks = 100)
    public static void aFlungCreatureCrashesIntoAnother(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModShellless.SHELLLESS.get(), 5.5, 1, 8.5));
            m[1] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 7.5, 1, 8.5));
            m[0].knockback(1.4, -1, 0);
        }, t -> {
            h.assertTrue(m[0].getHealth() < 1000 && m[1].getHealth() < 1000, "they have " + m[0].getHealth() + " and " + m[1].getHealth() + ", " + m[0].distanceTo(m[1]) + " apart");
            h.assertTrue(Frays.foe(m[0]) == m[1] && Frays.foe(m[1]) == m[0], "they don't blame each other");
        });
    }

    /** An ordinary knock is no crash. */
    @GameTest(template = "empty27", batch = "frays10", timeoutTicks = 100)
    public static void aPlainKnockIsNoCrash(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = post(h, ModShellless.SHELLLESS.get(), 6.5, 8.5);
            m[0].setNoAi(false);
            m[1] = post(h, ModPeeled.PEELED.get(), 7.5, 8.5);
            m[0].knockback(0.4, -1, 0);
        }, t -> {
            h.assertTrue(m[0].getHealth() == 1000 && m[1].getHealth() == 1000, "a shove hurt them");
            h.assertTrue(t > CaveGameTests.SETUP + FrayConfig.crashTicks(), "waiting");
        });
    }

    /** Dazzled, it strikes at the nearest, its own kind too, and sees again when it is over. */
    @GameTest(template = "empty27", batch = "frays10", timeoutTicks = 300)
    public static void aDazzledCreatureStrikesAtTheNearest(GameTestHelper h) {
        Mob[] m = new Mob[2];
        boolean[] at = {false};
        dark(h, () -> {
            m[0] = sturdy(put(h, EntityType.ENDERMAN, 5.5, 1, 8.5));
            m[1] = post(h, EntityType.ENDERMAN, 9.5, 8.5);
            m[0].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            m[0].setTarget(post(h, EntityType.PIG, 2.5, 2.5));
            Frays.dazzle(m[0], 60, null);
            h.assertTrue(m[0].getTarget() == null, "it still has its target");
        }, t -> {
            at[0] |= m[0].getTarget() == m[1];
            h.assertTrue(at[0], "it never struck out at the one beside it");
            h.assertTrue(!Frays.dazzled(m[0]) && Frays.foe(m[0]) == null && m[0].getTarget() != m[1], "it is still at it");
        });
    }

    // ---- and what it is worth ----

    private static int orbs(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, h.getBounds().inflate(1)).size();
    }

    /** You hit one, it was killed by the other: yours, with experience and the advancement. */
    @GameTest(template = "empty27", batch = "frays11", timeoutTicks = 200)
    public static void aKillInAFightYouStartedIsYours(GameTestHelper h) {
        ServerPlayer[] p = {null};
        dark(h, () -> {
            p[0] = player(h, 2.5, 2.5);
            Mob a = post(h, ModPeeled.PEELED.get(), 8.5, 8.5), v = post(h, ModShellless.SHELLLESS.get(), 10.5, 8.5);
            strike(a, v, 1);
            a.hurt(p[0].damageSources().playerAttack(p[0]), 1); // you hit the other one
            strike(a, v, 5000);
            h.assertTrue(v.isDeadOrDying() && v.getKillCredit() == p[0], "the kill counts for " + v.getKillCredit());
            var done = p[0].server.getAdvancements().get(EndOverhaul.id("not_your_fight"));
            h.assertTrue(done != null && p[0].getAdvancements().getOrStartProgress(done).isDone(), "no advancement for it");
        }, t -> {
            h.assertTrue(orbs(h) > 0, "no experience fell");
            gone(p[0]);
        });
    }

    /** Yours only if you had a hand in it: not for being hunted, nor for a blow long before, nor for what the winner does next. */
    @GameTest(template = "empty27", batch = "frays12", timeoutTicks = 500)
    public static void aFightYouOnlyWatchIsNotYours(GameTestHelper h) {
        ServerPlayer[] p = {null};
        Mob[] m = new Mob[3];
        dark(h, () -> {
            p[0] = player(h, 2.5, 2.5);
            Mob a = put(h, ModPeeled.PEELED.get(), 8.5, 1, 12.5), v = post(h, ModShellless.SHELLLESS.get(), 10.5, 12.5);
            a.setTarget(p[0]);
            h.assertTrue(a.getTarget() == p[0], "the Peeled won't hunt the test's player");
            strike(a, v, 1);
            strike(v, a, 1);
            h.assertTrue(Frays.foe(a) == v && a.getTarget() == v, "the Peeled is still after the player: " + a.getTarget());
            a.setTarget(p[0]);
            h.assertTrue(a.getTarget() == v, "it took its eyes off its foe");
            strike(v, a, 5000);
            h.assertTrue(a.getKillCredit() != p[0], "a fight you only watched is yours");
            v.discard();
            m[0] = post(h, ModPeeled.PEELED.get(), 8.5, 8.5);
            m[1] = post(h, ModShellless.SHELLLESS.get(), 10.5, 8.5);
            m[2] = post(h, ModCityFolk.STILLED.get(), 8.5, 10.5);
            m[0].hurt(p[0].damageSources().playerAttack(p[0]), 1);
            strike(m[0], m[1], 5000);
            h.assertTrue(m[1].getKillCredit() == p[0], "the first kill is not yours");
        }, t -> {
            h.assertTrue(t > CaveGameTests.SETUP + FrayConfig.creditTicks() + 5, "waiting");
            strike(m[0], m[2], 5000);
            h.assertTrue(m[2].getKillCredit() != p[0], "its next kill, long after your blow, is yours too");
            gone(p[0]);
        });
    }

    /** Hit while it hunted nobody by one it can't reach: it gives up for good, and has eyes for a player who comes by. */
    @GameTest(template = "empty27", batch = "frays14", timeoutTicks = 600)
    public static void onceItGaveUpItSeesYouComing(GameTestHelper h) {
        ServerPlayer[] p = {null};
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModShellless.SHELLLESS.get(), 6.5, 1, 6.5));
            m[0].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            m[0].getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0);
            m[1] = post(h, EntityType.PIG, 13.5, 13.5);
            strike(m[1], m[0], 1);
            h.assertTrue(Frays.foe(m[0]) == m[1], "it did not turn on what struck it");
        }, t -> {
            int over = CaveGameTests.SETUP + FrayConfig.patience() + 10;
            if (t == over) {
                h.assertTrue(Frays.foe(m[0]) == null && m[0].getTarget() == null, "it can't let go of " + m[0].getTarget());
                p[0] = player(h, 9.5, 6.5);
            }
            if (p[0] != null) p[0].setHealth(p[0].getMaxHealth());
            h.assertTrue(t > over && m[0].getTarget() == p[0], "it is after " + m[0].getTarget());
            gone(p[0]);
        });
    }

    /** A Stilled called up against a creature drops it for the player who hits it. */
    @GameTest(template = "empty27", batch = "frays14", timeoutTicks = 200)
    public static void aCalledStilledTurnsToYou(GameTestHelper h) {
        dark(h, () -> {
            ServerPlayer p = player(h, 6.5, 6.5);
            Mob struck = put(h, ModCityFolk.STILLED.get(), 8.5, 1, 8.5), called = put(h, ModCityFolk.STILLED.get(), 11.5, 1, 8.5), by = post(h, ModPeeled.PEELED.get(), 8.5, 11.5);
            strike(by, struck, 1);
            h.assertTrue(called.getTarget() == by && Frays.foe(called) == by, "it did not come: it is after " + called.getTarget());
            called.hurt(p.damageSources().playerAttack(p), 1);
            h.assertTrue(called.getTarget() == p, "you hit it, and it is after " + called.getTarget());
            gone(p);
        }, t -> {});
    }

    /** A Wyrm and its shadow forgive each other, and one drawn off you by a creature comes back for you. */
    @GameTest(template = "empty27", batch = "frays14", timeoutTicks = 400)
    public static void aWyrmForgivesItsShadowAndRemembersYou(GameTestHelper h) {
        Object[] s = new Object[3];
        dark(h, () -> {
            ServerPlayer p = player(h, 8.5, 5.5);
            Wyrm w = sturdy(put(h, ModWyrms.WYRM.get(), 8.5, 4, 12.5));
            Mob shadow = put(h, ModWyrms.WYRM_SHADOW.get(), 11.5, 5, 12.5);
            h.assertTrue(!Strays.fair(w, shadow) && !Strays.fair(shadow, w), "a stray bite hurts the other");
            Mob by = post(h, ModPeeled.PEELED.get(), 11.5, 8.5);
            h.assertTrue(Strays.fair(w, by), "a stray bite spares a Peeled");
            w.provoke(p);
            strike(by, w, 1);
            s[0] = p;
            s[1] = w;
            s[2] = by;
        }, t -> {
            ServerPlayer p = (ServerPlayer) s[0];
            p.setHealth(p.getMaxHealth());
            Wyrm w = (Wyrm) s[1];
            Mob by = (Mob) s[2];
            if (by.isAlive() && w.getTarget() == by) by.kill();
            h.assertTrue(!by.isAlive() && w.getTarget() == p, "it is after " + w.getTarget());
            gone(p);
        });
    }

    /** A thrown mote's flash: they lose the player and go for each other. */
    @GameTest(template = "empty27", batch = "frays15", timeoutTicks = 200)
    public static void aMotesFlashSetsThemOnEachOther(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            ServerPlayer p = player(h, 2.5, 2.5);
            m[0] = sturdy(put(h, ModShellless.SHELLLESS.get(), 8.5, 1, 8.5));
            m[1] = sturdy(put(h, ModPeeled.PEELED.get(), 11.5, 1, 8.5));
            for (Mob o : m) o.setTarget(p);
            h.assertTrue(DazzledEffect.flash(h.getLevel(), h.absoluteVec(new Vec3(10, 2, 9.5)), p) == 2, "the flash missed them");
            h.assertTrue(m[0].getTarget() == null && Frays.dazzled(m[0]), "it is still after " + m[0].getTarget());
            gone(p);
        }, t -> h.assertTrue(m[0].getHealth() < 1000 && m[1].getHealth() < 1000, "they never came to blows: after " + m[0].getTarget() + " and " + m[1].getTarget()));
    }

    /** What clings to its back is out of its reach: it doesn't gape at that while an Enderman beats it. */
    @GameTest(template = "empty27", batch = "frays15", timeoutTicks = 200)
    public static void itLetsWhatClingsToItBe(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = post(h, ModShellless.SHELLLESS.get(), 8.5, 8.5);
            m[1] = post(h, EntityType.ENDERMITE, 9.5, 8.5);
            strike(m[1], m[0], 1);
            h.assertTrue(Frays.foe(m[0]) == m[1], "it did not turn on what struck it");
            m[1].startRiding(m[0], true);
        }, t -> {
            h.assertTrue(Frays.foe(m[0]) == null, "it is still after what clings to it");
            Mob man = post(h, EntityType.ENDERMAN, 10.5, 8.5);
            strike(man, m[0], 1);
            h.assertTrue(Frays.foe(m[0]) == man, "it won't turn on the Enderman");
        });
    }

    /** A Tear Cube struck in its sleep wakes to it, though asleep it sees no one. */
    @GameTest(template = "empty27", batch = "frays14", timeoutTicks = 400)
    public static void aBlowWakesASleeper(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModTearPond.TEAR_CUBE.get(), 6.5, 1, 6.5));
            ((TearCube) m[0]).setSize(3, true);
            m[1] = post(h, ModPeeled.PEELED.get(), 9.5, 6.5);
        }, t -> {
            TearCube c = (TearCube) m[0];
            if (!c.company().asleep()) c.company().settle();
            h.assertTrue(c.company().asleep(), "it won't sleep");
            strike(m[1], c, 1);
            h.assertTrue(Frays.foe(c) == m[1] && c.getTarget() == m[1], "struck asleep, it is after " + c.getTarget());
        });
    }

    /** Strike one yourself and it is you again; and one that can't get at its foe lets it be and remembers you. */
    @GameTest(template = "empty27", batch = "frays13", timeoutTicks = 600)
    public static void itComesBackToYou(GameTestHelper h) {
        Object[] s = new Object[3];
        dark(h, () -> {
            ServerPlayer p = player(h, 8.5, 8.5);
            SeamCrawler a = put(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 1, 6.5);
            Mob v = post(h, EntityType.SHULKER, 10.5, 10.5);
            a.setPounceCooldown(9999);
            sturdy(a).getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            a.setTarget(p);
            strike(v, a, 1);
            h.assertTrue(a.getTarget() == v, "it did not turn on the Shulker");
            a.invulnerableTime = 0;
            a.hurt(p.damageSources().playerAttack(p), 1);
            h.assertTrue(a.getTarget() == p && Frays.foe(a) == null, "you struck it, and it is after " + a.getTarget());
            strike(v, a, 1);
            h.assertTrue(a.getTarget() == v, "it did not turn on the Shulker again");
            s[0] = p;
            s[1] = a;
            s[2] = v;
        }, t -> {
            ServerPlayer p = (ServerPlayer) s[0];
            p.setHealth(p.getMaxHealth());
            Mob a = (Mob) s[1];
            if (t < CaveGameTests.SETUP + FrayConfig.patience() - 5) h.assertTrue(Frays.foe(a) == s[2] && t < 0, "waiting");
            h.assertTrue(Frays.foe(a) == null && a.getTarget() == p, "it is after " + a.getTarget());
            gone(p);
        });
    }

    /** Of two that strike it, it stays with the first while they trade blows. */
    @GameTest(template = "empty27", batch = "frays13", timeoutTicks = 100)
    public static void itFightsOneAtATime(GameTestHelper h) {
        dark(h, () -> {
            Mob v = sturdy(put(h, ModPeeled.PEELED.get(), 8.5, 1, 8.5)), one = post(h, ModShellless.SHELLLESS.get(), 10.5, 8.5), two = post(h, ModBoneShoals.KNUCKLEBONE.get(), 6.5, 8.5);
            strike(one, v, 1);
            strike(two, v, 1);
            h.assertTrue(v.getTarget() == one && Frays.foe(v) == one, "it is after " + v.getTarget());
        }, t -> {});
    }

    /** A Wyrm's shadow bites whoever is under its swoop. */
    @GameTest(template = "empty27", batch = "frays13", timeoutTicks = 800)
    public static void aSwoopBitesWhoeverIsUnderIt(GameTestHelper h) {
        Mob[] m = new Mob[3];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModWyrms.WYRM_SHADOW.get(), 8.5, 6, 3.5));
            m[1] = post(h, ModPrey.SCUTTER.get(), 8.5, 12.5); // low, behind the tall one
            m[2] = post(h, ModPeeled.PEELED.get(), 8.5, 11.5);
            for (double[] at : new double[][] {{8.5, 13.5}, {9.5, 12.5}, {7.5, 12.5}}) post(h, ModPeeled.PEELED.get(), at[0], at[1]);
            m[0].setTarget(m[1]);
        }, t -> {
            if (m[0].getTarget() == null) m[0].setTarget(m[1]);
            h.assertTrue(h.getLevel().getEntitiesOfClass(Mob.class, h.getBounds(), o -> o.getType() == ModPeeled.PEELED.get()).stream().anyMatch(o -> o.getHealth() < 1000),
                    "none of those round its prey was bitten; that has " + m[1].getHealth());
        });
    }

    // ---- sides ----

    /** One side's creatures forgive each other, and a kind may stand on two sides. */
    @GameTest(template = "empty5")
    public static void oneSideNeverFightsItself(GameTestHelper h) {
        h.assertTrue(Frays.kin(ModCaves.SEAM_CRAWLER.get(), EntityType.ENDERMITE) && Frays.kin(EntityType.SHULKER, ModCityFolk.STILLED.get())
                && Frays.kin(EntityType.ENDERMAN, ModAberrant.ABERRANT.get()) && Frays.kin(ModWyrms.WYRM.get(), ModWyrms.WYRM_SHADOW.get()), "a side falls out with itself");
        h.assertTrue(Frays.kin(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), ModKeeperCompanions.SHELLWARD.get()) && Frays.kin(ModKeeperCompanions.SHELLWARD.get(), EntityType.SHULKER)
                && Frays.kin(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), ModCaves.SEAM_CRAWLER.get()), "the Keeper's own stand on two sides");
        h.assertTrue(!Frays.kin(ModCaves.SEAM_CRAWLER.get(), EntityType.SHULKER) && !Frays.kin(EntityType.ENDERMAN, EntityType.ENDERMITE) && !Frays.kin(ModTearPond.TEAR_CUBE.get(), ModPeeled.PEELED.get()), "two sides are at peace");
        Mob a = post(h, ModCaves.SEAM_CRAWLER.get(), 1.5, 1.5), b = post(h, EntityType.ENDERMITE, 3.5, 3.5);
        h.assertTrue(!Strays.fair(a, b), "a stray blow meets its own side");
        h.succeed();
    }

    /** Struck, it has two of its side come to its help, not three, and none that is after a player or that somebody keeps. */
    @GameTest(template = "empty27", batch = "frays19", timeoutTicks = 200)
    public static void itsSideComesToItsHelp(GameTestHelper h) {
        Mob[] m = new Mob[6];
        dark(h, () -> {
            m[0] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 1, 8.5));
            m[1] = sturdy(put(h, ModUnder.CHIME_CRAWLER.get(), 4.5, 1, 6.5));
            m[2] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 4.5, 1, 10.5));
            m[3] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 1.5, 1, 8.5));
            m[4] = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 1, 6.5));
            m[4].setCustomName(net.minecraft.network.chat.Component.literal("Kept"));
            m[5] = post(h, ModPeeled.PEELED.get(), 11.5, 8.5);
            strike(m[5], m[0], 1);
            h.assertTrue(Frays.foe(m[1]) == m[5] && Frays.foe(m[2]) == m[5], "the two nearest are after " + m[1].getTarget() + " and " + m[2].getTarget());
            h.assertTrue(Frays.foe(m[3]) == null, "a third came too");
            h.assertTrue(Frays.foe(m[4]) == null, "somebody's own came too");
        }, t -> h.assertTrue(m[5].getHealth() < 1000, "none of them has landed a blow"));
    }

    /** Whoever hit the one has the kill when its helper makes it. */
    @GameTest(template = "empty27", batch = "frays20", timeoutTicks = 200)
    public static void aHelpersKillIsYoursToo(GameTestHelper h) {
        ServerPlayer[] p = new ServerPlayer[1];
        dark(h, () -> {
            p[0] = player(h, 2.5, 2.5);
            try {
                Mob a = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 6.5, 1, 8.5)), b = sturdy(put(h, ModCaves.SEAM_CRAWLER.get(), 5.5, 1, 6.5)), c = post(h, ModPeeled.PEELED.get(), 9.5, 8.5);
                Frays.stir(a, p[0]);
                strike(c, a, 1);
                h.assertTrue(Frays.foe(b) == c, "nobody came");
                strike(b, c, 5000);
                h.assertTrue(!c.isAlive() && c.getKillCredit() == p[0], "the kill went to nobody");
            } finally {
                gone(p[0]);
            }
        }, t -> {});
    }

    // ---- quarrels ----

    /** Two that can't stand each other face off and fight; one gives way and runs, and both live. */
    private static void quarrel(GameTestHelper h, EntityType<? extends net.minecraft.world.entity.PathfinderMob> one, EntityType<? extends Mob> other) {
        quarrel(h, one, other, () -> {}, m -> {});
    }

    private static void quarrel(GameTestHelper h, EntityType<? extends net.minecraft.world.entity.PathfinderMob> one, EntityType<? extends Mob> other, Runnable also, java.util.function.Consumer<Mob[]> always) {
        Mob[] m = new Mob[2];
        boolean[] fought = {false};
        float[] low = {1};
        int[] over = {0};
        dark(h, () -> {
            m[0] = put(h, one, 6.5, 1, 8.5);
            m[1] = put(h, other, 9.5, 1, 8.5);
            if (m[1] instanceof TearCube c) c.setSize(3, true);
            also.run();
            h.assertTrue(Feuds.square((net.minecraft.world.entity.PathfinderMob) m[0], m[1]), "they have no quarrel");
        }, t -> {
            always.accept(m);
            for (Mob x : m) low[0] = Math.min(low[0], x.getHealth() / Math.max(x.getMaxHealth(), 5)); // it mends again
            if (fought[0] && !Feuds.feuding(m[0]) && over[0] == 0) over[0] = t;
            // the stare can be broken off (one blinks away, a hit), and then nothing would set them on each other again
            if (!fought[0] && t % 40 == 0 && !Feuds.squaring(m[0]) && !Feuds.feuding(m[0])) Feuds.square((net.minecraft.world.entity.PathfinderMob) m[0], m[1]);
            fought[0] |= Feuds.feuding(m[0]) && m[0].getTarget() == m[1];
            h.assertTrue(m[0].isAlive() && m[1].isAlive(), "one of them died of it");
            h.assertTrue(fought[0], "they haven't come to blows: " + state(m[0]) + "; " + state(m[1]));
            h.assertTrue(!Feuds.feuding(m[0]) && !Feuds.feuding(m[1]) && Frays.foe(m[0]) == null && Frays.foe(m[1]) == null, "still at it: " + m[0].getHealth() + " and " + m[1].getHealth());
            h.assertTrue(low[0] <= 0.4, "nobody gave way: " + m[0].getHealth() + " and " + m[1].getHealth());
            h.assertTrue(t >= over[0] + 100, "waiting to see that it stays over");
        });
    }

    private static String state(Mob m) {
        return m.getType().toShortString() + " after " + (m.getTarget() == null ? null : m.getTarget().getType().toShortString()) + ", foe " + (Frays.foe(m) == null ? null : Frays.foe(m).getType().toShortString()) + ", feuding " + Feuds.feuding(m)
                + ", hurt " + m.hurtTime + ", health " + m.getHealth() + ", doing " + m.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList();
    }

    @GameTest(template = "empty27", batch = "frays21", timeoutTicks = 1200)
    public static void anEndermanAndATearCubeQuarrel(GameTestHelper h) {
        quarrel(h, EntityType.ENDERMAN, ModTearPond.TEAR_CUBE.get());
    }

    @GameTest(template = "empty27", batch = "frays22", timeoutTicks = 1200)
    public static void aPeeledAndATearCubeQuarrel(GameTestHelper h) {
        quarrel(h, ModPeeled.PEELED.get(), ModTearPond.TEAR_CUBE.get());
    }

    @GameTest(template = "empty27", batch = "frays23", timeoutTicks = 1200)
    public static void aShelllessShulkerAndAnEndermanQuarrel(GameTestHelper h) {
        quarrel(h, ModShellless.SHELLLESS.get(), EntityType.ENDERMAN);
    }

    @GameTest(template = "empty27", batch = "frays24", timeoutTicks = 1200)
    public static void aSeamCrawlerAndAnEndermanQuarrel(GameTestHelper h) {
        quarrel(h, ModCaves.SEAM_CRAWLER.get(), EntityType.ENDERMAN);
    }

    @GameTest(template = "empty27", batch = "frays25", timeoutTicks = 1200)
    public static void aKnuckleboneAndAnEndermanQuarrel(GameTestHelper h) {
        Mob[] rest = new Mob[2];
        boolean[] met = {false};
        quarrel(h, ModBoneShoals.KNUCKLEBONE.get(), EntityType.ENDERMAN, () -> {
            for (int i = 0; i < 2; i++) rest[i] = put(h, ModBoneShoals.KNUCKLEBONE.get(), 4.5, 1, 6.5 + 4 * i);
        }, m -> {
            for (Mob k : rest) if (k.getTarget() != null) h.fail("another Knucklebone took a hand in it");
            var k = (io.github.rowena151.endoverhaul.boneshoals.Knucklebone) m[0];
            met[0] |= Feuds.squaring(k) && k.company().meet((io.github.rowena151.endoverhaul.boneshoals.Knucklebone) rest[0]);
            h.assertTrue(!met[0], "it left off staring to greet a neighbour");
        });
    }

    /** A quarrel that comes to nothing is over for both, also for one that was never struck. */
    @GameTest(template = "empty27", batch = "frays27", timeoutTicks = 200)
    public static void aQuarrelThatFizzlesIsOverForBoth(GameTestHelper h) {
        Mob[] m = new Mob[2];
        dark(h, () -> {
            m[0] = put(h, ModPeeled.PEELED.get(), 6.5, 1, 8.5);
            m[1] = put(h, ModTearPond.TEAR_CUBE.get(), 12.5, 1, 8.5);
            ((TearCube) m[1]).setSize(3, true);
            h.assertTrue(Feuds.begin(m[0], m[1]), "they won't quarrel");
            m[0].discard();
        }, t -> h.assertTrue(!Feuds.feuding(m[1]), "it still quarrels with one that is gone"));
    }

    /** Nobody helps against the First, who don't fight back, nor against one that clings to a back. */
    @GameTest(template = "empty27", batch = "frays28", timeoutTicks = 200)
    public static void helpersKnowWhomToLeaveBe(GameTestHelper h) {
        dark(h, () -> {
            Mob a = sturdy(put(h, ModPeeled.PEELED.get(), 6.5, 1, 8.5)), b = sturdy(put(h, ModPeeled.PEELED.get(), 5.5, 1, 6.5));
            Mob first = put(h, io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), 9.5, 1, 8.5);
            strike(first, a, 1);
            h.assertTrue(Frays.foe(b) == null, "it went for one of the First");
            Mob mite = put(h, EntityType.ENDERMITE, 8.5, 1, 6.5);
            h.assertTrue(io.github.rowena151.endoverhaul.sling.Clinging.hold(mite, a, null), "it won't cling");
            strike(mite, a, 1);
            h.assertTrue(Frays.foe(b) == null, "it went for one on another's back");
            Mob crawler = put(h, ModCaves.SEAM_CRAWLER.get(), 9.5, 1, 6.5);
            crawler.addTag(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG);
            strike(crawler, a, 1);
            h.assertTrue(Frays.foe(b) == null, "it took a hand in a trial");
        }, t -> {});
    }

    /** Hit one of two that quarrel and it is a fight like any other: they can die of it. */
    @GameTest(template = "empty27", batch = "frays26", timeoutTicks = 200)
    public static void aQuarrelYouJoinIsInEarnest(GameTestHelper h) {
        ServerPlayer[] p = new ServerPlayer[1];
        dark(h, () -> {
            p[0] = player(h, 2.5, 2.5);
            try {
                Mob a = put(h, ModPeeled.PEELED.get(), 6.5, 1, 8.5), b = put(h, ModTearPond.TEAR_CUBE.get(), 9.5, 1, 8.5);
                ((TearCube) b).setSize(3, true);
                h.assertTrue(Feuds.begin(a, b), "they won't quarrel");
                strike(a, b, 500);
                h.assertTrue(b.isAlive() && b.getHealth() == 1, "it died of a quarrel, or was spared too much: " + b.getHealth());
                h.assertTrue(!Feuds.feuding(b), "at its last it still won't give way");
                strike(b, a, 1); // a slam that was on its way
                strike(a, b, 500);
                h.assertTrue(b.isAlive() && Frays.foe(a) == null && Frays.foe(b) == null, "a last blow set them off again");
                Mob c = put(h, ModTearPond.TEAR_CUBE.get(), 9.5, 1, 5.5);
                ((TearCube) c).setSize(3, true);
                h.assertTrue(Feuds.begin(a, c), "it won't quarrel with another");
                c.hurt(c.damageSources().playerAttack(p[0]), 1);
                h.assertTrue(!Feuds.feuding(a) && !Feuds.feuding(c), "you broke in and they still quarrel");
                strike(a, c, 500);
                h.assertTrue(!c.isAlive() && c.getKillCredit() == p[0], "it was spared, or isn't yours");
            } finally {
                gone(p[0]);
            }
        }, t -> {});
    }
}
