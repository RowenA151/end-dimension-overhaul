package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.FlyerCombatConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Wyrm's dive, the Wyrm-shadow's flare and the big Tear Cube's slam (2026-12-22): called, dodged, and open after. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FlyerCombatGameTests {
    private FlyerCombatGameTests() {}

    private static final int MID = 13;

    private static void floor(GameTestHelper h) {
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= 25; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T m = type.create(h.getLevel());
        m.setPersistenceRequired();
        m.moveTo(h.absoluteVec(new Vec3(x, y, z)));
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static <T extends Mob> T tank(GameTestHelper h, EntityType<T> type) {
        T t = put(h, type, MID + 0.5, 1, MID + 0.5);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        t.setHealth(1000);
        t.setNoAi(true);
        return t;
    }

    /** Something that must never happen did: the test fails for good, whatever comes after. */
    private static final class Broken extends RuntimeException {
        Broken(String why) {
            super(why);
        }
    }

    private static void stop(String why) {
        throw new Broken(why);
    }

    /** {@link CaveGameTests#stepped}, but {@link #stop} is final. */
    private static void stepped(GameTestHelper h, Runnable setup, IntConsumer check) {
        String[] broken = {null};
        CaveGameTests.stepped(h, () -> true, setup, t -> {
            if (broken[0] == null) try {
                check.accept(t);
            } catch (Broken e) {
                broken[0] = e.getMessage() + " (tick " + t + ")";
            }
            if (broken[0] != null) h.fail(broken[0]);
        });
    }

    /** {@code setup} makes the attacker; then {@code each} sees it and its prey every tick (throw to go on waiting). */
    private interface Each {
        void see(Mob attacker, LivingEntity prey, int t);
    }

    private static void fight(GameTestHelper h, java.util.function.Function<LivingEntity, Mob> setup, Each each) {
        floor(h);
        Object[] s = new Object[2];
        stepped(h, () -> {
            LivingEntity prey = tank(h, EntityType.PIG);
            s[0] = setup.apply(prey);
            s[1] = prey;
        }, t -> each.see((Mob) s[0], (LivingEntity) s[1], t));
    }

    private static Mob angryWyrm(GameTestHelper h, LivingEntity prey) {
        Wyrm w = put(h, ModWyrms.WYRM.get(), MID + 0.5, 4, MID - 6);
        w.provoke(prey);
        return w;
    }

    private static Mob cube(GameTestHelper h, int size, double gap) {
        TearCube c = put(h, ModTearPond.TEAR_CUBE.get(), MID + 0.5, 1, MID + 0.5);
        c.setSize(size, true);
        c.moveTo(h.absoluteVec(new Vec3(MID + 0.5, 1, MID + 0.5 - 0.45 - c.getBbWidth() / 2 - gap)));
        return c;
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 400)
    public static void anAngryWyrmRearsBeforeItDives(GameTestHelper h) {
        int[] wound = {0}, hitAt = {0}, reared = {0};
        fight(h, prey -> angryWyrm(h, prey), (w, prey, t) -> {
            boolean rears = ((Wyrm) w).isRearing(); // what its neck and its lit jaws show
            if (rears) reared[0]++;
            if (rears && !WindUp.of(w)) stop("it still rears with no blow to come");
            if (prey.getHealth() < 1000 && hitAt[0] == 0 && (rears || reared[0] < FlyerCombatConfig.rearTicks() - 1)) stop("it reared for " + reared[0] + " ticks, and " + (rears ? "still does" : "let go"));
            if (hitAt[0] == 0) {
                if (WindUp.of(w)) wound[0]++;
                else if (prey.getHealth() == 1000) wound[0] = 0;
                h.assertTrue(prey.getHealth() < 1000, "it never bit; wound up " + wound[0] + " ticks, " + w.distanceTo(prey) + " off");
                if (wound[0] < FlyerCombatConfig.rearTicks()) stop("it bit after a warning of only " + wound[0] + " ticks");
                hitAt[0] = t;
                prey.setHealth(1000);
            }
            // One pass, one bite: then it climbs away and comes round again.
            if (prey.getHealth() < 1000) stop("hurt again by " + prey.getLastDamageSource() + " to " + prey.getHealth() + ", " + (t - hitAt[0]) + " ticks later");
            h.assertTrue(t - hitAt[0] >= FlyerCombatConfig.climbTicks() + FlyerCombatConfig.rearTicks(), "watching for a second bite");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 400)
    public static void aWyrmsDodgedDiveLeavesItReeling(GameTestHelper h) {
        boolean[] dived = {false};
        int[] still = {0};
        fight(h, prey -> angryWyrm(h, prey), (w, prey, t) -> {
            if (!dived[0] && WindUp.of(w) && w.getDeltaMovement().length() > 0.6) { // away it goes: a long step to the side
                dived[0] = true;
                Vec3 way = w.getDeltaMovement().multiply(1, 0, 1).normalize();
                prey.moveTo(prey.position().add(-way.z * 4, 0, way.x * 4));
            }
            h.assertTrue(dived[0], "it never dived");
            if (prey.getHealth() < 1000) stop("the dive hit where nobody stood any more");
            still[0] = !WindUp.of(w) && w.getDeltaMovement().length() < 0.15 ? still[0] + 1 : 0;
            h.assertTrue(still[0] >= FlyerCombatConfig.reelTicks() / 2, "it hung still only " + still[0] + " ticks after missing");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 600)
    public static void aWyrmShadowHangsStillBeforeItSwoops(GameTestHelper h) {
        int[] flared = {0}, gaped = {0};
        fight(h, prey -> {
            WyrmShadow s = put(h, ModWyrms.WYRM_SHADOW.get(), MID + 0.5, 6, MID - 6);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999)); // the test world has a sun
            s.setTarget(prey);
            return s;
        }, (m, prey, t) -> {
            WyrmShadow s = (WyrmShadow) m;
            if (s.getTarget() == null) s.setTarget(prey);
            if (s.isFlaring()) {
                flared[0]++;
                if (flared[0] > 5 && s.getDeltaMovement().length() > 0.3) stop("it flew on at " + s.getDeltaMovement().length() + " while it flared");
            }
            if (s.isGaping()) gaped[0] = t;
            h.assertTrue(prey.getHealth() < 1000, "it never struck; it flared for " + flared[0] + " ticks");
            if (gaped[0] == 0) stop("it bit with its jaws shut");
            if (s.isGaping()) stop("its jaws stay open after the bite");
            if (flared[0] < FlyerCombatConfig.flareTicks() - 1) stop("it swooped after flaring for only " + flared[0] + " ticks");
        });
    }

    /** Whoever is gone when it arrives hears its jaws clap on nothing, and it doesn't fly on with them open. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 600)
    public static void aWyrmShadowsJawsClapOnNothing(GameTestHelper h) {
        int[] gaped = {0};
        fight(h, prey -> {
            WyrmShadow s = put(h, ModWyrms.WYRM_SHADOW.get(), MID + 0.5, 9, MID - 9);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999));
            s.setTarget(prey);
            return s;
        }, (m, prey, t) -> {
            WyrmShadow s = (WyrmShadow) m;
            if (gaped[0] == 0 && s.getTarget() == null) s.setTarget(prey);
            if (gaped[0] == 0 && s.isGaping()) {
                gaped[0] = t;
                prey.moveTo(prey.getX() + 6, prey.getY(), prey.getZ());
                s.setTarget(null); // vanilla would bend the swoop after them
            }
            h.assertTrue(gaped[0] > 0 && t > gaped[0] + 2, "its jaws never opened");
            if (s.isGaping()) stop("its jaws are still open");
            if (s.missedForTests() != 1) stop("its jaws clapped on nothing " + s.missedForTests() + " times");
            if (prey.getHealth() < 1000) stop("it bit someone who was gone");
        });
    }

    /** A swoop broken off by a blow gives its turn up at once. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 300)
    public static void aStruckWyrmShadowGivesUpItsTurn(GameTestHelper h) {
        int[] struck = {0};
        fight(h, prey -> {
            WyrmShadow s = put(h, ModWyrms.WYRM_SHADOW.get(), MID + 0.5, 9, MID - 9);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999));
            s.setTarget(prey);
            return s;
        }, (m, prey, t) -> {
            if (struck[0] == 0 && AttackTurns.attacking(m, prey) > 0) {
                struck[0] = t;
                m.hurt(m.damageSources().generic(), 1);
            }
            h.assertTrue(struck[0] > 0 && t >= struck[0] + 4, "it never took a turn");
            if (AttackTurns.attacking(m, prey) > 0) stop("it still holds its turn");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 200)
    public static void aWyrmShadowDoesNotBiteAsItHangsThere(GameTestHelper h) {
        boolean[] tried = {false};
        fight(h, prey -> {
            WyrmShadow s = put(h, ModWyrms.WYRM_SHADOW.get(), MID + 0.5, 6, MID - 6);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999)); // the test world has a sun
            s.setTarget(prey);
            return s;
        }, (m, prey, t) -> {
            WyrmShadow s = (WyrmShadow) m;
            if (!tried[0] && s.isFlaring()) {
                tried[0] = true;
                if (s.doHurtTarget(prey) || prey.getHealth() < 1000) stop("it bit out of its warning");
                if (s.isFlaring()) stop("it still hangs there after breaking off");
            }
            h.assertTrue(tried[0], "it never flared");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 300)
    public static void aBigTearCubeSlamsWhereYouStand(GameTestHelper h) {
        int[] wound = {0};
        fight(h, prey -> {
            Mob c = cube(h, 4, 3);
            c.setTarget(prey);
            return c;
        }, (m, prey, t) -> {
            TearCube c = (TearCube) m;
            if (c.getTarget() == null) c.setTarget(prey);
            if (WindUp.of(c)) wound[0]++;
            h.assertTrue(prey.getHealth() < 1000, "it never hurt it; crouched " + wound[0] + " ticks, slamming " + c.isSlamming());
            if (!c.isSlamming()) stop("something other than the slam hurt it");
            if (wound[0] < FlyerCombatConfig.slamWindup()) stop("it slammed after a crouch of only " + wound[0] + " ticks");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 300)
    public static void aSlamYouLeaveInTimeMissesAndTheCubeLiesSplatted(GameTestHelper h) {
        boolean[] sprung = {false};
        int[] flat = {0};
        fight(h, prey -> {
            Mob c = cube(h, 4, 3);
            c.setTarget(prey);
            return c;
        }, (m, prey, t) -> {
            TearCube c = (TearCube) m;
            if (!sprung[0] && c.isSlamming() && !c.onGround()) {
                sprung[0] = true;
                prey.moveTo(prey.position().add(5, 0, 0));
            }
            h.assertTrue(sprung[0], "it never sprang");
            if (prey.getHealth() < 1000) stop("the slam hit five blocks from where it came down");
            if (c.onGround() && c.isSlamming()) flat[0]++;
            h.assertTrue(flat[0] >= FlyerCombatConfig.slamSplat() - 2, "it lay splatted only " + flat[0] + " ticks");
        });
    }

    /** In a Drift field's weak gravity it hangs in the air far longer, and still comes down on you. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 400)
    public static void aSlamInWeakGravityStillLands(GameTestHelper h) {
        fight(h, prey -> {
            Mob c = cube(h, 3, 2);
            c.getAttribute(Attributes.GRAVITY).setBaseValue(0.02);
            c.setTarget(prey);
            return c;
        }, (m, prey, t) -> {
            TearCube c = (TearCube) m;
            if (c.getTarget() == null) c.setTarget(prey);
            if (prey.getHealth() == 1000 && !c.isSlamming() && t > 60) stop("its slam ended " + (c.getY() - prey.getY()) + " blocks up");
            h.assertTrue(prey.getHealth() < 1000, "it never came down");
        });
    }

    /** Slung flint takes it out of the air before it comes down on you: no slam. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 300)
    public static void flintStopsASlam(GameTestHelper h) {
        int[] hit = {0};
        fight(h, prey -> {
            Mob c = cube(h, 3, 2);
            c.getAttribute(Attributes.GRAVITY).setBaseValue(0.02); // long enough in the air to be shot there
            c.setTarget(prey);
            return c;
        }, (m, prey, t) -> {
            TearCube c = (TearCube) m;
            if (hit[0] == 0) {
                if (c.getTarget() == null) c.setTarget(prey);
                h.assertTrue(c.isSlamming() && c.getY() > prey.getY() + 1.5, "it never leapt");
                hit[0] = t;
                var flint = new io.github.rowena151.endoverhaul.sling.SlingPellet(h.getLevel(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FLINT), 1);
                flint.setPos(c.getX(), c.getY() + c.getBbHeight() + 1, c.getZ());
                flint.setDeltaMovement(0, -1.5, 0);
                h.getLevel().addFreshEntity(flint);
                c.setTarget(null);
            }
            if (prey.getHealth() < 1000) stop("it slammed all the same");
            h.assertTrue(t > hit[0] + 30 && c.getHealth() < c.getMaxHealth() && !c.isSlamming(), "not out of its leap yet");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 200)
    public static void aSlammingCubeNeitherJoinsNorDrinks(GameTestHelper h) {
        TearCube[] other = {null};
        fight(h, prey -> {
            TearCube c = (TearCube) cube(h, 3, 3);
            c.setTarget(prey);
            c.setMergeCooldown(0);
            other[0] = put(h, ModTearPond.TEAR_CUBE.get(), MID - 6, 1, MID - 6);
            other[0].setSize(1, true);
            other[0].setNoAi(true);
            other[0].setMergeCooldown(0);
            return c;
        }, (m, prey, t) -> {
            TearCube c = (TearCube) m;
            if (c.getTarget() == null) c.setTarget(prey);
            h.assertTrue(c.isSlamming(), "it never slammed");
            if (c.canJoin(other[0]) || other[0].canJoin(c) || c.wantsToDrink()) stop("it would join or drink in mid-slam");
        });
    }

    /** It hunts at a slime's pace: vanilla hops three times as often when it means harm. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 600)
    public static void aHuntingTearCubeHopsAsFastAsASlime(GameTestHelper h) {
        int[] hops = {0};
        boolean[] ground = {true};
        fight(h, prey -> {
            TearCube c = (TearCube) cube(h, 2, 4);
            c.setTarget(prey);
            return c;
        }, (m, prey, t) -> {
            if (m.getTarget() == null) m.setTarget(prey);
            if (ground[0] && !m.onGround()) hops[0]++;
            ground[0] = m.onGround();
            h.assertTrue(t >= 420, "counting");
            if (hops[0] < 14) stop("it hopped only " + hops[0] + " times in 400 ticks");
        });
    }

    /** Its touch hurts as it hops into you, not while it stands against you. */
    @GameTest(template = "empty27", batch = "flyerfights", timeoutTicks = 500)
    public static void aTearCubeHurtsOnlyAsItHopsIntoYou(GameTestHelper h) {
        floor(h);
        Object[] s = new Object[2];
        int[] air = {-100}, hits = {0};
        stepped(h, () -> {
            s[1] = tank(h, EntityType.IRON_GOLEM);
            TearCube c = (TearCube) cube(h, 3, 1);
            c.setSlamCooldown(9999);
            c.setTarget((LivingEntity) s[1]);
            s[0] = c;
        }, t -> {
            TearCube c = (TearCube) s[0];
            LivingEntity golem = (LivingEntity) s[1];
            if (c.getTarget() == null) c.setTarget(golem);
            if (!c.onGround()) air[0] = t;
            if (golem.getHealth() < 1000) {
                hits[0]++;
                golem.setHealth(1000);
                if (t - air[0] > FlyerCombatConfig.contactTicks() + 1) stop("it hurt the golem " + (t - air[0]) + " ticks after it landed");
            }
            h.assertTrue(hits[0] >= 2 && t > 160, "hurt " + hits[0] + " times in " + t + " ticks");
        });
    }

    @GameTest(template = "empty27", batch = "flyerfights")
    public static void theFlyersBlowsHaveTheirClips(GameTestHelper h) {
        Map<EntityType<? extends Mob>, List<String>> all = Map.of(ModWyrms.WYRM.get(), List.of("lunge", "bite", "reel"),
                ModWyrms.WYRM_SHADOW.get(), List.of("flare", "gape", "bite", "bite_miss"), ModTearPond.TEAR_CUBE.get(), List.of("slam_windup", "slam"));
        List<Mob> made = new ArrayList<>();
        all.forEach((type, clips) -> {
            Mob m = put(h, type, MID, 3, MID);
            made.add(m);
            var controller = ((software.bernie.geckolib.animatable.GeoEntity) m).getAnimatableInstanceCache().getManagerForId(m.getId()).getAnimationControllers().get(Anims.ACTION);
            for (String c : clips) h.assertTrue(controller.tryTriggerAnimation(c), type + " can't play " + c);
        });
        made.forEach(Mob::discard);
        h.succeed();
    }
}
