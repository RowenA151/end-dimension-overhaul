package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.under.CrystalChoir;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * A Crystal Hollow's crystals ringing ({@link CrystalChoir}): from where one was touched a front of pale light runs through
 * it, block by block, and leaves it glowing and wavering until its note dies. Like the Heart's beat it is the crystal's own
 * faces lit full bright, with glints thrown off the front.
 */
public final class CrystalSong {
    private CrystalSong() {}


    /** The colour of a ringing crystal, and of the front that runs through it: red and green (blue is full in both). */
    private static final int HELD_RED = 142, HELD_GREEN = 84, FRONT_RED = 222, FRONT_GREEN = 200;

    /** One crystal's light: its open-sided blocks, nearest the touch first, and how far each lies from it. */
    private static final class Song {
        long[] cells;
        float[] dist;
        byte[] faces;
        float glow, far;
        int age, hold;
        /** Ticks the crystal was still to glow when it was rung again: what the new front has not reached keeps that light. */
        int before;
        int noted;
    }

    private static final Map<Long, Song> SONGS = new HashMap<>();
    private static ClientLevel of;

    static void register() {
        CrystalChoir.client = CrystalSong::start;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) draw(e);
        });
    }

    private static void start(CrystalChoir.Sing s) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || s.cells().length == 0) return;
        if (of != level) SONGS.clear();
        of = level;
        long key = Arrays.stream(s.cells()).min().getAsLong();
        Song old = SONGS.get(key), song = new Song();
        if (old != null && s.hold() == 0) return; // a murmur never puts out a ringing crystal
        Long[] order = Arrays.stream(s.cells()).boxed().filter(c -> HeartPulse.open(level, c) != 0).toArray(Long[]::new);
        Arrays.sort(order, java.util.Comparator.comparingDouble(c -> BlockPos.of(c).distSqr(s.from())));
        int n = order.length;
        if (n == 0) return;
        song.cells = new long[n];
        song.dist = new float[n];
        song.faces = new byte[n];
        for (int i = 0; i < n; i++) {
            song.cells[i] = order[i];
            song.dist[i] = (float) Math.sqrt(BlockPos.of(order[i]).distSqr(s.from()));
            song.faces[i] = HeartPulse.open(level, order[i]);
        }
        song.far = song.dist[n - 1];
        song.glow = s.glow();
        song.hold = s.hold();
        song.before = old == null ? 0 : Math.max(0, old.hold - old.age);
        SONGS.put(key, song);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != of) {
            SONGS.clear();
            of = null;
        }
        if (SONGS.isEmpty() || mc.isPaused()) return;
        double speed = UnderConfig.choirWaveSpeed(), tail = UnderConfig.choirWaveLength();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        SONGS.values().removeIf(s -> {
            s.age++;
            for (; s.noted < s.cells.length && s.dist[s.noted] <= s.age * speed; s.noted++) {
                if (level.random.nextInt(3) != 0 || s.glow < 1) continue;
                Direction d = Direction.getRandom(level.random);
                if ((s.faces[s.noted] & 1 << d.get3DDataValue()) == 0) continue;
                m.set(s.cells[s.noted]);
                level.addParticle(ParticleTypes.WAX_OFF, m.getX() + 0.5 + side(d.getStepX(), level), m.getY() + 0.5 + side(d.getStepY(), level), m.getZ() + 0.5 + side(d.getStepZ(), level), 0, 0, 0);
            }
            return s.age * speed > s.far + tail && s.age > s.hold;
        });
    }

    private static double side(int step, ClientLevel level) {
        return step != 0 ? step * 0.58 : level.random.nextDouble() - 0.5;
    }

    private static void draw(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (SONGS.isEmpty() || mc.level != of) return;
        double fade = Math.max(1, UnderConfig.choirFade()), range = UnderConfig.choirSeenFrom(), front = UnderConfig.choirFrontGlow(), stay = UnderConfig.choirHoldGlow(), speed = UnderConfig.choirWaveSpeed(), tail = UnderConfig.choirWaveLength();
        if (front <= 0 && stay <= 0) return;
        var eye = e.getCamera().getPosition();
        Matrix4f pose = e.getPoseStack().last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer c = null;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (Song s : SONGS.values()) {
            double age = s.age + partial, held = Math.max(0, Math.min(1, (s.hold - age) / fade)), was = Math.max(0, Math.min(1, (s.before - age) / fade));
            for (int i = 0; i < s.cells.length; i++) {
                double behind = age * speed - s.dist[i];
                double wave = 0.75 + 0.25 * Math.sin(age * 0.12 - s.dist[i] * 0.6);
                double a = stay * wave * (behind >= 0 ? held : was);
                double pale = behind >= 0 && behind < tail ? (1 - behind / tail) * (1 - behind / tail) : 0;
                a = Math.max(a, front * pale);
                int alpha = (int) (255 * Math.min(1, a * s.glow));
                if (alpha < 4) continue;
                at.set(s.cells[i]);
                float x = (float) (at.getX() + 0.5 - eye.x), y = (float) (at.getY() + 0.5 - eye.y), z = (float) (at.getZ() + 0.5 - eye.z);
                if (x * x + y * y + z * z > range * range) continue;
                if (!of.getBlockState(at).is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)) continue; // dug out while it rang
                int red = (int) (HELD_RED + (FRONT_RED - HELD_RED) * pale), green = (int) (HELD_GREEN + (FRONT_GREEN - HELD_GREEN) * pale);
                if (c == null) c = buffers.getBuffer(RenderType.lightning());
                for (Direction d : Direction.values()) if ((s.faces[i] & 1 << d.get3DDataValue()) != 0) HeartPulse.face(c, pose, x, y, z, d, red, green, 255, alpha);
            }
        }
        if (c != null) buffers.endBatch(RenderType.lightning());
    }
}
