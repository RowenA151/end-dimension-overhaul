package io.github.rowena151.endoverhaul.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

/** {@code endoverhaul:end_moment}: one of the End's {@link Moment}s happened to the player. */
public final class EndMomentTrigger extends SimpleCriterionTrigger<EndMomentTrigger.Instance> {
    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, Moment moment) {
        trigger(player, i -> i.moment() == moment);
    }

    public record Instance(Optional<ContextAwarePredicate> player, Moment moment) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Moment.CODEC.fieldOf("moment").forGetter(Instance::moment)).apply(i, Instance::new));
    }
}
