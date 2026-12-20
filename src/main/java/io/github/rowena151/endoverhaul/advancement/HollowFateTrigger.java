package io.github.rowena151.endoverhaul.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;

/**
 * {@code endoverhaul:hollow_fate}: what became of a Hollow the player had a part in. {@code saved}: the one it followed
 * (after a freed mote steadied it) brought it to a well and it became a First again; {@code witnessed}: they saw it fade.
 * Without {@code fate}, either.
 */
public final class HollowFateTrigger extends SimpleCriterionTrigger<HollowFateTrigger.Instance> {
    public enum Fate implements StringRepresentable {
        SAVED("saved"), WITNESSED("witnessed");

        public static final Codec<Fate> CODEC = StringRepresentable.fromEnum(Fate::values);
        private final String name;

        Fate(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, Fate fate) {
        trigger(player, i -> i.fate().isEmpty() || i.fate().get() == fate);
    }

    public record Instance(Optional<ContextAwarePredicate> player, Optional<Fate> fate) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Fate.CODEC.optionalFieldOf("fate").forGetter(Instance::fate)).apply(i, Instance::new));
    }
}
