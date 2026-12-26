package io.github.rowena151.endoverhaul.alive.antic;

import static io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;

import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.Tuned;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Crawlers: what each does about a player ({@link Antics}). The hunters size one up, threaten and test while they are not
 * after anybody (a Seam Crawler about to hunt finishes sizing you up first); the Chorus Crawler is only curious, or alarmed.
 * Clips: scripts/models/crawler_antics.py; the ticks below that something happens at are read off them.
 */
final class CrawlerAntics {
    private CrawlerAntics() {}

    static void fill(Antics.Table t) {
        t.of(ModCaves.SEAM_CRAWLER.get(),
                new Antic("size_up", Cue.SEEN, 18, 60).when((m, p) -> !small(m)).act((m, p, n) -> {
                    if (n == 27) call(m, ModSounds.SEAM_CRAWLER_AMBIENT.get(), 0.8F, 0.8F);
                }),
                new Antic("bluff", Cue.SEEN, 14, 50).when((m, p) -> small(m)).act((m, p, n) -> {
                    if (n == 14) call(m, ModSounds.SEAM_CRAWLER_REAR.get(), 0.6F, 1.6F);
                    if (n == 35) dust(m, 5);
                }),
                new Antic("rear_threat", Cue.NEAR, 4.5, 54).moving((m, p, n) -> {
                    if (n < 36) face(m, p);
                    if (n == 6) call(m, ModSounds.SEAM_CRAWLER_REAR.get(), 0.9F, 0.9F);
                    if (n == 32) {
                        call(m, ModSounds.SEAM_CRAWLER_DROP.get(), 0.6F, 1.1F);
                        dust(m, 14);
                    }
                    if (n == 38) dash(m, away(m, p), 0.42);
                    if (n == 45) dust(m, 6);
                }),
                new Antic("feint_crouch", Cue.BOW, 9, 56).act((m, p, n) -> {
                    if (n == 27) call(m, ModSounds.SEAM_CRAWLER_POUNCE.get(), 0.5F, 1.25F);
                    if (n == 37) {
                        call(m, ModSounds.SEAM_CRAWLER_DROP.get(), 0.5F, 1.2F);
                        dust(m, 12);
                    }
                }),
                new Antic("sidle_still", Cue.STARED, 10, 66).moving((m, p, n) -> {
                    face(m, p);
                    Vec3 off = away(m, p), left = new Vec3(-off.z, 0, off.x);
                    if (n == 12 || n == 26) dash(m, left, 0.36);
                    if (n == 43) dash(m, left.scale(-1), 0.52);
                    if (n == 12 || n == 15 || n == 26 || n == 29 || n == 43 || n == 46 || n == 49) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.4F, 1.1F);
                }),
                new Antic("probe_foot", Cue.STILL, 5, 66).act((m, p, n) -> {
                    if (n == 12 || n == 18 || n == 25) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.6F, 1.3F);
                    if (n == 30) call(m, ModSounds.SEAM_CRAWLER_AMBIENT.get(), 0.5F, 1.4F);
                }));
        t.clips(ModCaves.SEAM_CRAWLER.get(), "prod_tap", "prod_drum", "teach_show", "teach_nudge");
        t.movingClips(ModCaves.SEAM_CRAWLER.get(), "prod_start", "teach_try");

        t.of(ModUnder.CHIME_CRAWLER.get(),
                new Antic("crystal_rattle", Cue.SEEN, 18, 60).when((m, p) -> !((ChimeCrawler) m).isTuned() && !((ChimeCrawler) m).inPack()).act((m, p, n) -> {
                    if (n == 10 || n == 21 || n == 33) chime(m, 0.7F, Tuned.step(n / 10 - 1), 3 + n / 5);
                }),
                new Antic("post_stamp", Cue.NEAR, 4.5, 52).when((m, p) -> !((ChimeCrawler) m).isTuned()).act((m, p, n) -> {
                    if (n == 2) call(m, ModSounds.CHIME_CRAWLER_REAR.get(), 0.7F, 1);
                    if (n != 11 && n != 23 && n != 37) return;
                    call(m, ModSounds.CHIME_CRAWLER_STEP.get(), 1.0F, 0.6F);
                    dust(m, n == 37 ? 22 : 10);
                    if (n == 37) chime(m, 0.6F, Tuned.step(-2), 5);
                }),
                new Antic("low_ring", Cue.BOW, 9, 68).act((m, p, n) -> {
                    if (n == 25) chime(m, 0.9F, ((ChimeCrawler) m).isTuned() ? Tuned.step(1) : Tuned.step(-2), 12);
                }),
                new Antic("knock_wait", Cue.STILL, 5, 62).when((m, p) -> ((ChimeCrawler) m).isTuned()).act((m, p, n) -> {
                    if (n == 9 || n == 27 || n == 32) {
                        call(m, ModSounds.CHIME_CRAWLER_STEP.get(), 0.9F, 0.8F);
                        dust(m, 4);
                    }
                    if (n == 46) chime(m, 0.7F, Tuned.step(2), 8);
                }));

        t.clips(ModUnder.CHIME_CRAWLER.get(), "pack_freeze", "crystals_lift");

        t.of(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(),
                new Antic("chain_strain", Cue.SEEN, 20, 60).act((m, p, n) -> {
                    if (n == 8 || n == 30) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.8F, n == 8 ? 0.8F : 0.95F);
                        dust(m, 7);
                    }
                    if (n == 11) call(m, ModSounds.CHAINBOUND_REAR.get(), 0.7F, 0.9F);
                    if (n == 43) call(m, ModSounds.CHAINBOUND_AMBIENT.get(), 0.7F, 0.8F);
                }),
                new Antic("plates_shut", Cue.NEAR, 4.5, 60).act((m, p, n) -> {
                    if (n == 3) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.9F, 0.7F);
                        dust(m, 8);
                    }
                    if (n == 25) call(m, ModSounds.CHAINBOUND_STEP.get(), 0.6F, 0.7F);
                }),
                new Antic("collar_yield", Cue.BOW, 9, 70).act((m, p, n) -> {
                    if (n == 15 || n == 22) call(m, ModSounds.CHAINBOUND_STEP.get(), 0.7F, 0.9F);
                    if (n == 29) call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.5F, 0.6F); // the chain comes to lie
                }),
                new Antic("chain_rattle", Cue.STARED, 10, 50).act((m, p, n) -> {
                    if (n == 4) call(m, ModSounds.CHAINBOUND_WINDUP.get(), 0.6F, 1);
                    if (n == 16 || n == 20 || n == 24 || n == 28) call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.35F, 1.3F);
                    if (n == 35) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 1.0F, 0.75F);
                        dust(m, 10);
                    }
                }));

        t.of(ModCrawlers.CHORUS_CRAWLER.get(),
                new Antic("post_look", Cue.SEEN, 9, 62).act((m, p, n) -> {
                    if (n == 18) call(m, ModSounds.CHORUS_CRAWLER_AMBIENT.get(), 0.7F, voice(m));
                }),
                new Antic("coil_up", Cue.NEAR, 3.7, 58).act((m, p, n) -> {
                    if (n == 1) call(m, ModSounds.CHORUS_CRAWLER_SQUEAK.get(), 0.25F, 1.4F * voice(m));
                }),
                new Antic("wave_back", Cue.BOW, 8, 68).act((m, p, n) -> {
                    if (n >= 23 && n <= 41 && n % 3 == 2) call(m, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.5F, voice(m) * (0.8F + (n - 23) * 0.03F));
                }),
                new Antic("knead_air", Cue.TREAT, 5, 64).when((m, p) -> p.isHolding(Items.CHORUS_FRUIT)).act((m, p, n) -> {
                    if (n == 10 || n == 24 || n == 40) call(m, ModSounds.CHORUS_CRAWLER_NIBBLE.get(), 0.6F, voice(m) * 1.1F);
                }),
                new Antic("jump_along", Cue.JUMP, 6, 54).when((m, p) -> m.isBaby()).act((m, p, n) -> {
                    if (n == 7 || n == 17 || n == 28) call(m, ModSounds.CHORUS_CRAWLER_AMBIENT.get(), 0.4F, voice(m) * (1 + n * 0.008F));
                    if (n == 38) dust(m, 5);
                }));
        t.clips(ModCrawlers.CHORUS_CRAWLER.get(), "creep_feel", "comb", "combed");
        t.movingClips(ModCrawlers.CHORUS_CRAWLER.get(), "creep_grab");
        t.clips(ModPrey.CHORUS_MOTH.get(), "creep_wary");
    }

    private static boolean small(Mob m) {
        return m instanceof SeamCrawler c && c.isHatchling();
    }

    private static float voice(Mob m) {
        return m.isBaby() ? 1.5F : 1;
    }

    private static void call(Mob m, SoundEvent s, float volume, float pitch) {
        m.playSound(s, volume, pitch);
    }

    /** Its crystals sound, and {@code n} glints come off them. */
    private static void chime(Mob m, float volume, float pitch, int n) {
        call(m, ModSounds.CHIME_CRAWLER_CHIME.get(), volume, pitch);
        Vec3 at = m.position().subtract(Vec3.directionFromRotation(0, m.yBodyRot).scale(0.45));
        if (!(m.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, n, 0.25, 0.2, 0.25, 0.03);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()), at.x, at.y + 1.0, at.z, n, 0.25, 0.2, 0.25, 0.05);
    }

    /** Bits of what it stands on, thrown up before it. */
    private static void dust(Mob m, int n) {
        Vec3 at = m.position().add(Vec3.directionFromRotation(0, m.yBodyRot).scale(m.getBbWidth() * 0.5));
        if (m.level() instanceof ServerLevel level) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, m.getBlockStateOn()), at.x, at.y + 0.1, at.z, n, m.getBbWidth() * 0.4, 0.05, m.getBbWidth() * 0.4, 0.08);
    }

    private static void face(Mob m, Player p) {
        m.getLookControl().setLookAt(p, 30, 40);
        float yaw = (float) (Mth.atan2(p.getZ() - m.getZ(), p.getX() - m.getX()) * Mth.RAD_TO_DEG) - 90;
        if (Math.abs(Mth.wrapDegrees(yaw - m.getYRot())) < 8) return;
        m.setYRot(Mth.approachDegrees(m.getYRot(), yaw, 10));
        m.yBodyRot = m.getYRot();
    }

    /** The way from {@code p} to it, along the ground. */
    private static Vec3 away(Mob m, Player p) {
        Vec3 d = m.position().subtract(p.position()).multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, m.getYRot()).scale(-1) : d.normalize();
    }

    /** A push along the ground, about twice {@code speed} blocks far; none over an edge or into a wall. */
    private static void dash(Mob m, Vec3 way, double speed) {
        if (!m.onGround()) return;
        Vec3 to = m.position().add(way.scale(speed * 2.2 + m.getBbWidth() / 2));
        BlockPos under = BlockPos.containing(to.x, m.getY() - 0.5, to.z);
        if (!m.level().getBlockState(under).isFaceSturdy(m.level(), under, Direction.UP) || !m.level().noCollision(m, m.getBoundingBox().move(way.scale(speed * 2.2)))) return;
        m.setDeltaMovement(way.x * speed, m.getDeltaMovement().y, way.z * speed);
        m.hasImpulse = true;
    }
}
