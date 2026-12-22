package io.github.rowena151.endoverhaul.mixin;

import com.mojang.datafixers.util.Pair;
import io.github.rowena151.endoverhaul.command.LocateGoto;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import java.time.Duration;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.LocateCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Vanilla /locate's green coordinates suggest a bare {@code /tp} that keeps your height, or drops you at the height a
 * biome was sampled at. In the Overworld and the End they suggest our {@code goto} instead, which finds safe ground.
 */
@Mixin(LocateCommand.class)
public class LocateCommandMixin {
    @ModifyVariable(method = "showLocateResult(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/core/BlockPos;Lcom/mojang/datafixers/util/Pair;Ljava/lang/String;ZLjava/lang/String;Ljava/time/Duration;)I",
            at = @At("STORE"), ordinal = 0)
    private static Component endoverhaul$landWell(Component coordinates, CommandSourceStack source, BlockPos from, Pair<BlockPos, ? extends Holder<?>> found,
            String translationKey, boolean absoluteY, String elementName, Duration duration) {
        Dim d = Dim.of(source.getLevel().dimension());
        ResourceLocation id = found.getSecond().unwrapKey().map(k -> k.location()).orElse(null);
        if (d == null || id == null) return coordinates;
        BlockPos at = found.getFirst();
        String command = switch (translationKey) {
            case "commands.locate.biome.success" -> LocateGoto.biomeCommand(d, id, at);
            case "commands.locate.structure.success" -> LocateGoto.structureCommand(d, id, at);
            case "commands.locate.poi.success" -> LocateGoto.posCommand(d, at);
            default -> null;
        };
        return command == null ? coordinates : coordinates.copy().withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command)));
    }
}
