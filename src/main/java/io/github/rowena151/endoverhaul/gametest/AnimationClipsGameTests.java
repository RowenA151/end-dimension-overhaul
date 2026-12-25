package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * T13a: every clip the code can play is in its model's animation file. For each of the mod's GeckoLib creatures its
 * controllers are registered (as a client would), then every clip name is gathered: the base poses and idle sets held
 * in its classes' static fields, the one-shots its controllers can be triggered with, and every name the code has built
 * through {@link Anims}. A name with no clip would play nothing (GeckoLib only logs it).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AnimationClipsGameTests {
    @GameTest(template = "empty")
    public static void everyClipTheCodePlaysIsInItsAnimationFile(GameTestHelper h) {
        Set<String> names = new TreeSet<>();
        int creatures = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(EndOverhaul.MODID)) continue;
            Entity e = type.create(h.getLevel());
            if (!(e instanceof GeoEntity geo)) continue;
            creatures++;
            h.assertTrue(e instanceof io.github.rowena151.endoverhaul.anim.SafeGeoEntity,
                    e.getClass().getSimpleName() + " is a GeoEntity but not a SafeGeoEntity (its triggered animations would throw for a watcher without GeckoLib)");
            var manager = geo.getAnimatableInstanceCache().getManagerForId(e.getId());
            for (AnimationController<?> c : manager.getAnimationControllers().values()) names.addAll(triggerables(c));
            for (Class<?> k = e.getClass(); k != null && k != Entity.class; k = k.getSuperclass()) names.addAll(staticClips(k));
        }
        names.addAll(Anims.NAMED);
        for (String model : GaitController.FLYERS) for (String clip : new String[] {"stagger", "reel", "pitch"}) names.add(Anims.name(model, clip));
        for (String model : GaitController.EDGES)
            for (String clip : new String[] {"idle", "fall", "reel", "land", "paddle", "stagger", "regain", "recover", "pitch", "rock"})
                if (GaitController.HEAVY.contains(model) ? !Set.of("stagger", "regain", "recover", "pitch").contains(clip) : !clip.equals("rock") && (!clip.equals("paddle") || !GaitController.SWIMMERS.contains(model))) names.add(Anims.name(model, clip));
        h.assertTrue(creatures >= 15, "only " + creatures + " GeckoLib creatures found");
        Map<String, Set<String>> files = new HashMap<>(); // only the names: all the files at once don't fit in memory
        StringBuilder missing = new StringBuilder();
        for (String n : names) {
            String[] parts = n.split("\\.");
            if (parts.length != 3 || !parts[0].equals("animation")) {
                missing.append(' ').append(n).append(" (not animation.<model>.<clip>)");
                continue;
            }
            Set<String> anims = files.computeIfAbsent(parts[1], model -> load(model) instanceof JsonObject all ? new TreeSet<>(all.keySet()) : Set.of());
            if (!anims.contains(n)) missing.append(' ').append(n);
        }
        h.assertTrue(missing.isEmpty(), "clips the code plays but no animation file has:" + missing);
        h.assertTrue(names.size() > 150, "only " + names.size() + " clip names gathered");
        h.succeed();
    }

    /** What a creature does about a player lasts as long as its clip: a shorter row cuts it off, a longer one leaves it standing about. */
    @GameTest(template = "empty")
    public static void everyAnticLastsAsLongAsItsClip(GameTestHelper h) {
        StringBuilder off = new StringBuilder();
        for (EntityType<?> type : io.github.rowena151.endoverhaul.alive.antic.Antics.kinds()) {
            if (!(type.create(h.getLevel()) instanceof GeoEntity geo)) continue;
            Set<String> names = new TreeSet<>();
            for (AnimationController<?> c : geo.getAnimatableInstanceCache().getManagerForId(((Entity) geo).getId()).getAnimationControllers().values()) names.addAll(triggerables(c));
            for (var a : io.github.rowena151.endoverhaul.alive.antic.Antics.of(type)) {
                String n = names.stream().filter(s -> s.endsWith("." + a.clip())).findFirst().orElse(null);
                JsonObject file = n == null ? null : load(n.split("\\.")[1]);
                if (file == null || !file.has(n)) {
                    off.append(' ').append(EntityType.getKey(type).getPath()).append('.').append(a.clip()).append(" has no clip");
                    continue;
                }
                double ticks = file.getAsJsonObject(n).get("animation_length").getAsDouble() * 20;
                if (a.ticks() < ticks - 1 || a.ticks() > ticks + 60) off.append(' ').append(n).append(" is ").append(ticks).append(" ticks, its row ").append(a.ticks());
            }
        }
        for (EntityType<?> type : io.github.rowena151.endoverhaul.alive.antic.Antics.potterers()) {
            if (!(type.create(h.getLevel()) instanceof GeoEntity geo)) continue;
            Set<String> names = new TreeSet<>();
            for (AnimationController<?> c : geo.getAnimatableInstanceCache().getManagerForId(((Entity) geo).getId()).getAnimationControllers().values()) names.addAll(triggerables(c));
            for (var p : io.github.rowena151.endoverhaul.alive.antic.Pastimes.of(type)) {
                String n = names.stream().filter(s -> s.endsWith("." + p.clip())).findFirst().orElse(null);
                JsonObject file = n == null ? null : load(n.split("\\.")[1]);
                double ticks = file == null || !file.has(n) ? -1 : file.getAsJsonObject(n).get("animation_length").getAsDouble() * 20;
                // one may go on after its clip: it plays others itself
                if (ticks < 0 || p.ticks() < ticks - 1) off.append(' ').append(EntityType.getKey(type).getPath()).append('.').append(p.clip()).append(" is ").append(ticks).append(" ticks, its pastime ").append(p.ticks());
            }
        }
        h.assertTrue(off.isEmpty(), "antics that don't fit their clips:" + off);
        h.succeed();
    }

    /**
     * The dragon at rest stirs now and then (T13a): it gets up where it lies, stays up a while (its perch idles), lies
     * down again without its sit starting over; provoked while up, it roars into the fight at once.
     */
    // Its own batch: no other test's dragon or player about.
    @GameTest(template = "empty5", batch = "dragon_stir", timeoutTicks = 200)
    public static void aCalmDragonStirsOnItsPerchAndLiesDownAgain(GameTestHelper h) {
        var d = h.spawn(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), new net.minecraft.core.BlockPos(2, 20, 2));
        d.setNoAi(true);
        d.setPersistenceRequired();
        d.setFightOrigin(h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)));
        d.restNow();
        d.stirNow(30);
        h.assertTrue(!d.isResting() && d.isStirring(), "it did not get up to stir");
        h.runAfterDelay(25, () -> {
            h.assertTrue(d.isStirring() && d.calm(), "its stir ended at once, or stirring provoked it");
            h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING,
                    "it left its perch while stirring");
            // it lies down at its next rest check after the stir (once a second)
            h.succeedWhen(() -> {
                h.assertTrue(d.isResting() && !d.isStirring(), "it did not lie down again after its stir");
                d.stirNow(400);
                d.provoke();
                h.assertFalse(d.isStirring(), "provoked, it went on stirring");
                h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING,
                        "provoked while up, it did not roar into the fight");
                d.discard();
            });
        });
    }

    /** Wild Brewers only come in the biomes they live in (the test world is none of them). */
    @GameTest(template = "empty5")
    public static void wildBrewersKeepToTheirBiomes(GameTestHelper h) {
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        var r = net.minecraft.util.RandomSource.create(7);
        for (int i = 0; i < 40; i++)
            h.assertTrue(io.github.rowena151.endoverhaul.brewer.WildBrewerSpawner.trySpawnNear(h.getLevel(), p, r, false).isEmpty(), "a wild Brewer outside its biomes");
        p.discard();
        h.succeed();
    }

    private static Set<String> triggerables(AnimationController<?> c) {
        Set<String> out = new TreeSet<>();
        try {
            Field f = AnimationController.class.getDeclaredField("triggerableAnimations");
            f.setAccessible(true);
            for (Object raw : ((Map<?, ?>) f.get(c)).values()) out.addAll(stages((RawAnimation) raw));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        return out;
    }

    private static Set<String> staticClips(Class<?> k) {
        Set<String> out = new TreeSet<>();
        for (Field f : k.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers())) continue;
            try {
                if (f.getType() == RawAnimation.class) {
                    f.setAccessible(true);
                    out.addAll(stages((RawAnimation) f.get(null)));
                } else if (f.getType() == RawAnimation[].class) {
                    f.setAccessible(true);
                    for (RawAnimation r : (RawAnimation[]) f.get(null)) out.addAll(stages(r));
                } else if (f.getType() == Anims.Idles.class) {
                    f.setAccessible(true);
                    for (RawAnimation r : ((Anims.Idles) f.get(null)).clips()) out.addAll(stages(r));
                }
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
            }
        }
        return out;
    }

    private static Set<String> stages(RawAnimation r) {
        Set<String> out = new TreeSet<>();
        if (r != null) for (RawAnimation.Stage s : r.getAnimationStages()) if (!s.animationName().equals("internal.wait")) out.add(s.animationName());
        return out;
    }

    private static JsonObject load(String model) {
        try {
            Path p = net.neoforged.fml.ModList.get().getModFileById(EndOverhaul.MODID).getFile()
                    .findResource("assets", EndOverhaul.MODID, "animations", model + ".animation.json");
            if (!Files.isRegularFile(p)) return null;
            return JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonObject("animations");
        } catch (java.io.IOException ex) {
            return null;
        }
    }

    /**
     * A triggered animation never throws for a watcher whose connection lacks GeckoLib's channel (a mock player of a
     * neighbouring test, or a client without GeckoLib): SafeGeoEntity sends only to the watchers that can take it.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aTriggeredAnimationSkipsWatchersWithoutGeckoLib(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        h.getLevel().getChunkSource().move(p); // a mock player sends no move packets: update its chunk and entity tracking
        var mote = h.spawn(io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), new net.minecraft.core.BlockPos(2, 2, 2));
        mote.setNoAi(true);
        h.assertFalse(p.connection.hasChannel(software.bernie.geckolib.network.packet.EntityAnimTriggerPacket.TYPE),
                "the mock player has GeckoLib's channel, so this proves nothing");
        h.succeedWhen(() -> {
            h.assertTrue(h.getLevel().getChunkSource().chunkMap.getPlayersWatching(mote).contains(p), "the mock player is not tracking the mote yet");
            mote.triggerAnim(Anims.ACTION, "startle");
            mote.stopTriggeredAnim(Anims.ACTION, "fade");
            mote.stopTriggeredAnim(null, null);
        });
    }

    /** Whoever cannot be told (a test's player) is left out: telling them anyway stops the server. */
    @GameTest(template = "empty5", batch = "clips_leave", timeoutTicks = 100)
    public static void aCreatureLeavesBeforeAPlayerWhoCannotBeTold(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z);
        h.getLevel().getChunkSource().move(p);
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 1, 1, 1);
        h.runAfterDelay(20, () -> {
            h.assertTrue(h.getLevel().getChunkSource().chunkMap.getPlayersWatching(cow).contains(p), "nobody watches it");
            try {
                io.github.rowena151.endoverhaul.anim.Parting.leave(cow, "leave", 10);
            } catch (UnsupportedOperationException e) {
                h.fail("it stops the server: " + e.getMessage());
            } finally {
                p.server.getPlayerList().remove(p);
            }
            cow.discard();
            h.succeed();
        });
    }
}
