package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.entity.DeathLines;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The common creatures' blows (mobCombat, 2026-12-22): wound up, dodged, and one after another in a group. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MobCombatGameTests {
    private MobCombatGameTests() {}

    private static void room(GameTestHelper h) {
        for (int x = 0; x <= 14; x++)
            for (int z = 0; z <= 14; z++)
                for (int y = 0; y <= 5; y++)
                    if (y == 0 || y == 5 || x == 0 || x == 14 || z == 0 || z == 14) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
    }

    private static Pig tank(GameTestHelper h, double x, double z) {
        Pig pig = h.spawn(EntityType.PIG, new BlockPos((int) x, 1, (int) z));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        pig.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return pig;
    }

    private static <T extends Mob> T spawn(GameTestHelper h, EntityType<T> type, double x, double z) {
        T c = h.spawn(type, new BlockPos((int) x, 1, (int) z));
        c.setPersistenceRequired();
        c.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return c;
    }

    /** One of {@code type} beside a pig: it must be seen winding up for {@code ticks} ticks before the pig is hurt. */
    private static void woundUp(GameTestHelper h, EntityType<? extends Mob> type, int ticks, Consumer<Mob> ready) {
        room(h);
        Object[] s = new Object[2];
        int[] wound = {0};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            Pig pig = tank(h, 7.5, 7.5);
            Mob c = spawn(h, type, 5.7, 7.5);
            ready.accept(c);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            Mob c = (Mob) s[1];
            if (pig.getHealth() == 1000) wound[0] = WindUp.of(c) ? wound[0] + 1 : 0;
            if (c.getTarget() == null) c.setTarget(pig);
            h.assertTrue(pig.getHealth() < 1000, "it never struck; wound up " + wound[0] + " ticks, " + c.distanceTo(pig) + " off");
            h.assertTrue(wound[0] >= ticks - 2, "it struck after a warning of only " + wound[0] + " ticks");
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aSeamCrawlersBiteIsWoundUp(GameTestHelper h) {
        woundUp(h, ModCaves.SEAM_CRAWLER.get(), MobCombatConfig.CRAWLER_BITE.get().windup() + 3, m -> ((io.github.rowena151.endoverhaul.crawler.SeamCrawler) m).setPounceCooldown(9999));
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aPeeledsSwipeIsWoundUp(GameTestHelper h) {
        woundUp(h, ModPeeled.PEELED.get(), MobCombatConfig.PEELED_RIGHT.get().windup() + 3, m -> {});
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aShellwardsBashIsWoundUp(GameTestHelper h) {
        woundUp(h, ModKeeperCompanions.SHELLWARD.get(), MobCombatConfig.SHELLWARD_BASH.get().windup() + 3, m -> {
            ((io.github.rowena151.endoverhaul.entity.Shellward) m).wake(null);
            ((io.github.rowena151.endoverhaul.entity.Shellward) m).setGlareCooldown(9999);
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void anAberrantDrawsItsArmBackBeforeItClaws(GameTestHelper h) {
        woundUp(h, ModAberrant.ABERRANT.get(), MobCombatConfig.ABERRANT_CLAW.get().windup() + 3, m -> {});
    }

    /** A strike is sent off early enough to be seen coming down on the tick it hurts. */
    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aStrikeIsSeenAsItHurts(GameTestHelper h) {
        room(h);
        Object[] s = new Object[1];
        long[] at = {-1, -1, -1};
        CaveGameTests.stepped(h, () -> true, () -> {
            var c = spawn(h, EntityType.ZOMBIE, 5.7, 7.5);
            c.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            c.goalSelector.removeAllGoals(g -> true);
            c.targetSelector.removeAllGoals(g -> true);
            c.goalSelector.addGoal(1, new SwingGoal(c, 1.0, io.github.rowena151.endoverhaul.combat.Swing.of(MobCombatConfig.PEELED_RIGHT, "back", "strike", "miss", 3, null, null)) {
                @Override
                protected void clip(String name) {
                    if (name.equals("back") && at[0] < 0) at[0] = h.getTick();
                    if (name.equals("strike") && at[1] < 0) at[1] = h.getTick();
                }

                @Override
                protected void cameDown(io.github.rowena151.endoverhaul.combat.Swing blow) {
                    if (at[2] < 0) at[2] = h.getTick();
                }
            });
            c.setTarget(tank(h, 7.5, 7.5));
            s[0] = c;
        }, t -> {
            h.assertTrue(at[2] >= 0, "it never struck");
            int wound = MobCombatConfig.PEELED_RIGHT.get().windup(), early = io.github.rowena151.endoverhaul.anim.Anims.SEEN_AFTER;
            h.assertTrue(at[2] - at[1] == 3 + early && at[2] - at[0] == wound + 3, "wound up at " + at[0] + ", swung at " + at[1] + ", struck at " + at[2]);
        });
    }

    private static SwingGoal swing(Mob m) {
        return m.goalSelector.getAvailableGoals().stream().map(g -> g.getGoal()).filter(SwingGoal.class::isInstance).map(SwingGoal.class::cast).findFirst().orElseThrow();
    }

    /** A swipe that lands leads into the backhand, and both hurt (vanilla swallows a weaker blow within ten ticks). */
    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aPeeledsBackhandHurtsToo(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        List<Integer> hits = new ArrayList<>();
        float[] health = {1000};
        CaveGameTests.stepped(h, () -> true, () -> {
            Pig pig = tank(h, 7.5, 7.5);
            Mob c = spawn(h, ModPeeled.PEELED.get(), 5.7, 7.5);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            // A Peeled that got pushed out of reach whips first: only a swipe leads into the backhand, so wait for one.
            double most = ((Mob) s[1]).getAttributeValue(Attributes.ATTACK_DAMAGE) * (MobCombatConfig.PEELED_RIGHT.get().damage() + MobCombatConfig.PEELED_WHIP.get().damage()) / 2;
            float took = health[0] - pig.getHealth();
            if (took > 0 && (took < most || !hits.isEmpty())) hits.add((int) (long) t);
            health[0] = pig.getHealth();
            h.assertTrue(hits.size() >= 2, "it was hurt at " + hits);
            int apart = hits.get(1) - hits.get(0), due = MobCombatConfig.PEELED_LEFT.get().windup() + 3;
            if (Math.abs(apart - due) > 2) h.fail("the second blow that hurt came " + apart + " ticks after the first, not " + due);
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void theWindUpIsAWarningYouCanStepOutOf(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        String[] hurt = {null};
        int[] n = {0, 0};
        CaveGameTests.stepped(h, () -> true, () -> {
            Pig pig = tank(h, 7.5, 7.5);
            Mob c = spawn(h, ModPeeled.PEELED.get(), 5.7, 7.5);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            Mob c = (Mob) s[1];
            boolean up = WindUp.of(c);
            if (swing(c).recovering()) n[1]++;
            if (pig.getHealth() < 1000 && hurt[0] == null) // what did it, at the moment it did
                hurt[0] = "it hit a pig that had stepped aside: " + pig.getLastDamageSource() + " at tick " + t + ", after " + n[0] + " of wind-up and " + n[1] + " open, " + c.distanceTo(pig) + " off, pig at " + h.relativeVec(pig.position());
            if (up && ++n[0] == 8) { // the step aside, late but in time: to the corner farthest from it, as it may have gone round the pig first
                Vec3 at = h.relativeVec(c.position());
                pig.moveTo(h.absoluteVec(new Vec3(at.x < 7.5 ? 12.5 : 2.5, 1, at.z < 7.5 ? 12.5 : 2.5)));
            }
            h.assertTrue(n[0] >= 8, "it never wound up");
            h.assertTrue(hurt[0] == null, hurt[0]);
            h.assertTrue(n[1] >= MobCombatConfig.PEELED_RIGHT.get().miss() - 2, "it stood open for only " + n[1] + " ticks");
        });
    }

    /** Once it strikes along marked ground, one step to the side is enough. */
    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aMarkedBlowLandsOnlyOnItsMark(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        int[] n = {0, 0};
        CaveGameTests.stepped(h, () -> true, () -> {
            Pig pig = tank(h, 7.5, 7.5);
            Mob c = spawn(h, ModPeeled.PEELED.get(), 4.4, 7.5);
            c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); // nearer it swipes, and a swipe reaches to the side
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            Mob c = (Mob) s[1];
            if (swing(c).recovering()) n[1]++;
            if (swing(c).committed() && n[0]++ == 0) pig.moveTo(h.absoluteVec(new Vec3(7.5, 1, 8.8)));
            h.assertTrue(pig.getHealth() == 1000, "the whip hit a pig 1.3 blocks to the side of its line");
            h.assertTrue(n[1] >= 5, "it never whipped; committed " + n[0]);
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aPeeledWhipsWhatKeepsItsDistance(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        CaveGameTests.stepped(h, () -> true, () -> {
            Pig pig = tank(h, 7.5, 7.5);
            Mob c = spawn(h, ModPeeled.PEELED.get(), 4.4, 7.5);
            c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            h.assertTrue(pig.getHealth() < 1000, "its arm never reached the pig, " + ((Mob) s[1]).distanceTo(pig) + " off");
            h.assertTrue(((Mob) s[1]).distanceTo(pig) > 2.4, "it walked up instead");
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 400)
    public static void aGroupTakesTurns(GameTestHelper h) {
        room(h);
        List<Mob> pack = new ArrayList<>();
        Pig[] pig = new Pig[1];
        int[] most = {0, 0};
        boolean[] was = new boolean[6], elsewhere = new boolean[6];
        java.util.Set<Integer> bit = new java.util.HashSet<>();
        long[] last = {-100, 100};
        int[] hits = {0};
        float[] health = {1000};
        CaveGameTests.stepped(h, () -> true, () -> {
            pig[0] = tank(h, 7.5, 7.5);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2 * i / 6;
                EntityType<? extends Mob> type = i % 2 == 0 ? ModPeeled.PEELED.get() : ModKeeperCompanions.CHAINBOUND_CRAWLER.get();
                Mob m = spawn(h, type, 7.5 + 4 * Math.cos(a), 7.5 + 4 * Math.sin(a));
                pack.add(m);
            }
        }, t -> {
            if (pig[0].getHealth() < health[0]) hits[0]++;
            health[0] = pig[0].getHealth();
            int up = 0;
            for (int i = 0; i < 6; i++) {
                Mob m = pack.get(i);
                if (m.getTarget() == null) m.setTarget(pig[0]);
                // one struck by another in the crowd fights that one, on its own time, also when it is back at the pig before that blow is over
                if (!WindUp.of(m)) elsewhere[i] = false;
                else if (m.getTarget() != pig[0]) elsewhere[i] = true;
                boolean w = WindUp.of(m) && !elsewhere[i];
                if (w) up++;
                if (w && !was[i]) {
                    bit.add(i);
                    last[1] = Math.min(last[1], t - last[0]);
                    last[0] = t;
                }
                was[i] = w;
            }
            most[0] = Math.max(most[0], up);
            int cap = MobCombatConfig.attackers(h.getLevel().getDifficulty());
            if (most[0] > cap || AttackTurns.attacking(pack.get(0), pig[0]) > cap) h.fail(most[0] + " attacked at once, " + cap + " may");
            if (last[1] < MobCombatConfig.gap()) h.fail("two attacks began " + last[1] + " ticks apart");
            h.assertTrue(t > 250, "still watching");
            h.assertTrue(bit.size() >= 3, "only " + bit.size() + " of 6 ever had a turn");
            h.assertTrue(hits[0] >= 5, "only " + hits[0] + " blows hurt it");
        });
    }

    @GameTest(template = "empty27", batch = "mobfights", timeoutTicks = 300)
    public static void aShelllessLeapsAndSplatsWhenYouStepAside(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        CaveGameTests.stepped(h, () -> true, () -> {
            Pig pig = tank(h, 7.5, 7.5);
            ShelllessShulker c = spawn(h, ModShellless.SHELLLESS.get(), 4.0, 7.5);
            c.setLeapCooldown(0);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            ShelllessShulker c = (ShelllessShulker) s[1];
            if (c.getDeltaMovement().y > 0.2) pig.moveTo(h.absoluteVec(new Vec3(7.5, 1, 12.5)));
            h.assertTrue(c.isSplatted(), "it never splatted");
            h.assertTrue(pig.getHealth() == 1000, "a missed leap hurt the pig");
        });
    }

    /** Every pose of every blow is a clip its creature can play: one left out warns no one, and nothing else tells. */
    @GameTest(template = "empty27", batch = "mobfights")
    public static void everyBlowHasItsClips(GameTestHelper h) {
        room(h);
        List<EntityType<? extends Mob>> types = List.of(ModCaves.SEAM_CRAWLER.get(), ModUnder.CHIME_CRAWLER.get(), ModKeeperCompanions.CHAINBOUND_CRAWLER.get(),
                ModShellless.SHELLLESS.get(), ModPeeled.PEELED.get(), io.github.rowena151.endoverhaul.registry.ModCityFolk.STILLED.get(), ModKeeperCompanions.SHELLWARD.get());
        for (EntityType<? extends Mob> type : types) {
            Mob m = spawn(h, type, 7.5, 7.5);
            var manager = ((software.bernie.geckolib.animatable.GeoEntity) m).getAnimatableInstanceCache().getManagerForId(m.getId());
            java.util.Set<String> clips = new java.util.TreeSet<>(m.goalSelector.getAvailableGoals().stream().map(g -> g.getGoal())
                    .filter(SwingGoal.class::isInstance).findFirst().map(g -> ((SwingGoal) g).clips()).orElse(java.util.Set.of()));
            if (type == ModKeeperCompanions.SHELLWARD.get()) clips.addAll(List.of("bash_windup", "bash", "bash_miss")); // its goal is wrapped
            if (type == ModShellless.SHELLLESS.get()) clips.addAll(List.of("leap_windup", "leap", "splat"));
            if (type == ModCaves.SEAM_CRAWLER.get()) clips.addAll(List.of("pounce_windup", "leap", "sprawl", "drop_windup"));
            h.assertTrue(clips.size() >= 3, type + " has only the clips " + clips);
            for (String c : clips) h.assertTrue(manager.getAnimationControllers().get(io.github.rowena151.endoverhaul.anim.Anims.ACTION).tryTriggerAnimation(c), type + " can't play " + c);
            m.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "mobfights")
    public static void anAberrantHasNoVanillaHitOnTouch(GameTestHelper h) {
        Aberrant a = spawn(h, ModAberrant.ABERRANT.get(), 5.5, 5.5);
        long bare = a.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal().getClass() == net.minecraft.world.entity.ai.goal.MeleeAttackGoal.class).count();
        h.assertTrue(bare == 0, "it still bites on touch");
        h.succeed();
    }

    /** The End's hunters kill with a line of their own in the chat, every line is written, and only theirs are changed. */
    @GameTest(template = "empty27", timeoutTicks = 20)
    public static void deathLinesOfTheEnd(GameTestHelper h) {
        Pig victim = tank(h, 7, 7);
        for (String name : DeathLines.KILLERS) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, name));
            h.assertTrue(type != EntityType.PIG, "no creature called " + name);
            Entity killer = type.create(h.getLevel());
            for (DamageSource s : List.of(h.getLevel().damageSources().mobAttack((LivingEntity) killer), h.getLevel().damageSources().indirectMagic(killer, killer)))
                line(h, s, victim, "death.endoverhaul." + name);
        }
        ClusterDragon ragwing = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        ragwing.setWild(1);
        line(h, h.getLevel().damageSources().mobAttack(ragwing), victim, "death.endoverhaul.wild_dragon");
        for (EntityType<?> dragon : List.of(ModDragon.CLUSTER_DRAGON.get(), BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "sky_dragon"))))
            line(h, h.getLevel().damageSources().indirectMagic(new AreaEffectCloud(h.getLevel(), 0, 0, 0), dragon.create(h.getLevel())), victim, "death.endoverhaul.breath");
        line(h, h.getLevel().damageSources().mobAttack(EntityType.ZOMBIE.create(h.getLevel())), victim, "death.attack.mob");
        for (String name : List.of("trial_floor", "chain")) line(h, DeathLines.nobodys(h.getLevel(), name), victim, "death.endoverhaul." + name);
        h.succeed();
    }

    private static void line(GameTestHelper h, DamageSource source, LivingEntity victim, String key) {
        String got = source.getLocalizedDeathMessage(victim).getContents() instanceof TranslatableContents t ? t.getKey() : "no key";
        h.assertTrue(got.equals(key), "death line " + got + ", expected " + key);
        h.assertTrue(Language.getInstance().has(key), "no text for " + key);
    }
}
