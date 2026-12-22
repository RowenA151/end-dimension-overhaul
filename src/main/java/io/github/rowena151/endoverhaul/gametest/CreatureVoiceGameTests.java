package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.sound.SmallTable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rowen, 2026-12-22: every creature has its own sounds. What each really plays when it calls, is hurt and dies. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CreatureVoiceGameTests {
    private CreatureVoiceGameTests() {}

    /** Every sound the level plays while {@code run} runs. Listening stops before this returns. */
    private static List<ResourceLocation> heard(Runnable run) {
        List<ResourceLocation> out = new ArrayList<>();
        Consumer<PlayLevelSoundEvent> ear = e -> {
            if (e.getSound() != null) out.add(e.getSound().value().getLocation());
        };
        Consumer<PlayLevelSoundEvent.AtEntity> atEntity = ear::accept;
        Consumer<PlayLevelSoundEvent.AtPosition> atPosition = ear::accept;
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, PlayLevelSoundEvent.AtEntity.class, atEntity);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, atPosition);
        try {
            run.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(atEntity);
            NeoForge.EVENT_BUS.unregister(atPosition);
        }
        return out;
    }

    private static List<String> borrowed(List<ResourceLocation> heard) {
        return heard.stream().filter(s -> s.getNamespace().equals("minecraft") && s.getPath().startsWith("entity.")).map(ResourceLocation::toString).toList();
    }

    /** The client looks a creature's small sounds up by its entity type; one it can't find there would be silent between its calls. */
    @GameTest(template = "empty5")
    public static void everyCreatureHasItsSmallSounds(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(EndOverhaul.MODID) || !(type.create(h.getLevel()) instanceof Mob m)
                    || m instanceof io.github.rowena151.endoverhaul.skylayer.EmptySkin) continue; // there is nobody in it
            if (SmallTable.of(SmallTable.creature(id.getPath(), false)) == null) bad.add(id.toString());
        }
        h.assertTrue(bad.isEmpty(), "No small sounds for " + bad);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void noCreatureCallsHurtsOrDiesInAVanillaVoice(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        int mobs = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(EndOverhaul.MODID)) continue;
            if (!(type.create(h.getLevel()) instanceof Mob mob)) continue;
            mobs++;
            mob.moveTo(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
            var hurt = h.getLevel().damageSources().generic();
            List<ResourceLocation> heard = heard(() -> {
                mob.playAmbientSound();
                for (String m : new String[] {"getHurtSound", "getDeathSound"}) {
                    SoundEvent s = voice(mob, m, hurt);
                    if (s != null) mob.playSound(s, 1.0F, 1.0F);
                    else bad.add(id + " has no " + m);
                }
            });
            for (String s : borrowed(heard)) bad.add(id + " plays " + s);
            // Then a real blow and a real death: whatever hurt() and die() play on top.
            ResourceLocation death = voice(mob, "getDeathSound", hurt).getLocation();
            mob.setHealth(mob.getMaxHealth());
            List<ResourceLocation> blow = heard(() -> mob.hurt(hurt, 0.5F));
            mob.invulnerableTime = 0;
            List<ResourceLocation> last = heard(() -> mob.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE));
            for (String s : borrowed(blow)) bad.add(id + " struck plays " + s);
            for (String s : borrowed(last)) bad.add(id + " dying plays " + s);
            if (last.stream().filter(death::equals).count() > 1) bad.add(id + " dies twice over: " + last);
            mob.discard();
        }
        h.assertTrue(mobs >= 28, "only " + mobs + " creatures found");
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    /** The protected getter, wherever in the creature's classes it was last overridden. */
    private static SoundEvent voice(Mob mob, String name, net.minecraft.world.damagesource.DamageSource source) {
        for (Class<?> c = mob.getClass(); c != null; c = c.getSuperclass())
            for (var m : c.getDeclaredMethods())
                if (m.getName().equals(name) && !m.isBridge()) {
                    m.setAccessible(true);
                    try {
                        return (SoundEvent) (m.getParameterCount() == 0 ? m.invoke(mob) : m.invoke(mob, source));
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
        return null;
    }

    /** The sounds vanilla's own code plays through a creature built on a vanilla mob. */
    @GameTest(template = "empty5")
    public static void soundsInheritedFromVanillaMobsAreSwapped(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        inherited(h, bad, "tear_frog", (m) -> {
            for (SoundEvent s : new SoundEvent[] {SoundEvents.FROG_LONG_JUMP, SoundEvents.FROG_TONGUE, SoundEvents.FROG_EAT, SoundEvents.FROG_STEP})
                h.getLevel().playSound(null, m, s, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }, 4);
        inherited(h, bad, "threshold_keeper", m -> {
            m.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.0F);
            m.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
        }, 2);
        inherited(h, bad, "tear_cube", m -> m.playSound(SoundEvents.SLIME_ATTACK, 1.0F, 1.0F), 1);
        inherited(h, bad, "wyrm_shadow", m -> m.playSound(SoundEvents.PHANTOM_SWOOP, 1.0F, 1.0F), 1);
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    private static void inherited(GameTestHelper h, List<String> bad, String name, Consumer<Mob> play, int count) {
        Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(name)).create(h.getLevel());
        mob.moveTo(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        List<ResourceLocation> heard = heard(() -> play.accept(mob));
        long own = heard.stream().filter(s -> s.getPath().startsWith("entity." + name + ".")).count();
        if (own < count || !borrowed(heard).isEmpty()) bad.add(name + " played " + heard);
        mob.discard();
    }

    /** The wild dragon (Ragwing) has a voice of its own; the Eyrie's keeps its. */
    @GameTest(template = "empty5")
    public static void aWildDragonSpeaksInItsOwnVoice(GameTestHelper h) {
        var dragon = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        dragon.moveTo(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        for (int wild = 0; wild < 2; wild++) {
            dragon.setWild(wild);
            String own = wild == 1 ? "entity.wild_dragon." : "entity.cluster_dragon.";
            List<ResourceLocation> heard = heard(() -> {
                dragon.playAmbientSound();
                dragon.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_RAKE.get(), 1, 1);
                dragon.playSound(voice(dragon, "getHurtSound", h.getLevel().damageSources().generic()), 1, 1);
            });
            h.assertTrue(heard.size() == 3 && heard.stream().allMatch(s -> s.getPath().startsWith(own)), (wild == 1 ? "a wild dragon played " : "an Eyrie dragon played ") + heard);
        }
        // the Tower Sweep is the Eyrie dragon's alone, so there is no wild call for it
        h.assertTrue(io.github.rowena151.endoverhaul.sound.DragonVoice.of(dragon, io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_TOWER_SWEEP.get())
                == io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_TOWER_SWEEP.get(), "a sound with no wild one was lost");
        h.succeed();
    }

    /** The growl as a dragon's chain catches a player sounds at the player, but is still that dragon's. */
    @GameTest(template = "empty27")
    public static void aWildDragonsChainGrowlsAsAWildDragon(GameTestHelper h) {
        var dragon = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        for (int wild = 0; wild < 2; wild++) {
            dragon.setWild(wild);
            var p = h.makeMockServerPlayerInLevel();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(13.5, 6, 13.5));
            p.moveTo(at.x, at.y, at.z);
            var shot = io.github.rowena151.endoverhaul.chain.ChainShot.fire(h.getLevel(), io.github.rowena151.endoverhaul.chain.ChainShot.Kind.DRAGON,
                    at.add(0, 4, 0), p, 1.2, 0, 20, null).thrownBy(dragon);
            List<String> growls = heard(() -> {
                for (int i = 0; i < 10 && !shot.hasCaught(); i++) shot.tick();
            }).stream().map(ResourceLocation::getPath).filter(s -> s.contains("_dragon.")).toList();
            shot.discard();
            p.discard();
            h.assertTrue(growls.equals(List.of(wild == 1 ? "entity.wild_dragon.growl" : "entity.cluster_dragon.growl")),
                    (wild == 1 ? "a wild dragon's" : "an Eyrie dragon's") + " chain caught with " + growls);
        }
        h.succeed();
    }

    /** Entities are equal by their number alone: a creature that takes another's number must not take its footsteps too. */
    @GameTest(template = "empty5")
    public static void aCreatureWithAnotherOnesNumberHasItsOwnSteps(GameTestHelper h) {
        Mob dragon = h.spawnWithNoFreeWill(io.github.rowena151.endoverhaul.registry.ModYoungDragons.YOUNG_DRAGON.get(), new BlockPos(2, 2, 2));
        io.github.rowena151.endoverhaul.sound.MotionSounds.pose(dragon, (bone, axis) -> 0);
        h.assertTrue(io.github.rowena151.endoverhaul.sound.MotionSounds.drawn(dragon), "a drawn dragon does not count as drawn");
        int id = dragon.getId();
        dragon.discard();
        Mob walker = io.github.rowena151.endoverhaul.registry.ModCustodian.CUSTODIAN.get().create(h.getLevel());
        walker.setId(id);
        walker.moveTo(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        h.assertTrue(!io.github.rowena151.endoverhaul.sound.MotionSounds.drawn(walker), "it took the dragon's steps with its number");
        h.getLevel().addFreshEntity(walker);
        io.github.rowena151.endoverhaul.sound.MotionSounds.pose(walker, (bone, axis) -> 0); // two legs, where the dragon had one wing
        walker.discard();
        h.succeed();
    }

    /** The Peeled and the Aberrant teleport in their own sounds; an Enderman still sounds like an Enderman. */
    @GameTest(template = "empty5")
    public static void theEndermansKinTeleportInTheirOwnSoundsAndTheEndermanInVanillas(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2), to = new BlockPos(3, 1, 3);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 0, z, net.minecraft.world.level.block.Blocks.END_STONE);
        List<String> bad = new ArrayList<>();
        for (var kin : java.util.Map.of("endoverhaul:peeled", "entity.peeled.teleport", "endoverhaul:aberrant_enderman", "entity.aberrant.blink",
                "minecraft:enderman", "entity.enderman.teleport").entrySet()) {
            var m = (net.minecraft.world.entity.monster.EnderMan) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(kin.getKey())).create(h.getLevel());
            m.moveTo(h.absolutePos(at).getBottomCenter());
            var goal = h.absolutePos(to).getBottomCenter();
            List<ResourceLocation> heard = heard(() -> teleport(m, goal.x, goal.y + 0.5, goal.z));
            if (heard.stream().noneMatch(s -> s.getPath().equals(kin.getValue())) || kin.getKey().startsWith("endo") && !borrowed(heard).isEmpty())
                bad.add(kin.getKey() + " played " + heard);
            m.discard();
        }
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    private static void teleport(net.minecraft.world.entity.monster.EnderMan m, double x, double y, double z) {
        try {
            var t = net.minecraft.world.entity.monster.EnderMan.class.getDeclaredMethod("teleport", double.class, double.class, double.class);
            t.setAccessible(true);
            t.invoke(m, x, y, z);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
