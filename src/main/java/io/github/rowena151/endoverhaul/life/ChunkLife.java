package io.github.rowena151.endoverhaul.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The life a chunk shows, saved with the chunk (attachment {@code endoverhaul:chunk_life}): {@code shown} is the
 * signature ({@link LifeLook}) its blocks were last brought to, its "applied life"; {@code key} the life key it was last
 * checked at; {@code target} and {@code progress} a catch-up under way (target == shown when none), so a chunk
 * unloaded half way picks up where it stopped; {@code redoAt} the game time something in it is due to change by itself
 * (coral's bleach clock, -1 none).
 */
public record ChunkLife(long shown, long key, long target, int progress, long redoAt) {
    public static final Codec<ChunkLife> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("shown").forGetter(ChunkLife::shown),
            Codec.LONG.fieldOf("key").forGetter(ChunkLife::key),
            Codec.LONG.fieldOf("target").forGetter(ChunkLife::target),
            Codec.INT.fieldOf("progress").forGetter(ChunkLife::progress),
            Codec.LONG.fieldOf("redoAt").forGetter(ChunkLife::redoAt)).apply(i, ChunkLife::new));

    /** Whether a catch-up is under way. */
    public boolean catchingUp() {
        return target != shown;
    }
}
