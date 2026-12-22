package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.telegraph.Telegraph;
import io.github.rowena151.endoverhaul.telegraph.TelegraphParticle;
import io.netty.buffer.Unpooled;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Attack warnings (telegraph/Telegraph): every shape survives the trip to the client, and the command's form of it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TelegraphGameTests {
    @GameTest(template = "empty")
    public static void telegraphShapesReachTheClientWhole(GameTestHelper h) {
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (var shape : TelegraphParticle.Shape.values()) {
            var p = new TelegraphParticle(shape, 7, -1, 3.5F, -1F, 12F, 4F, Telegraph.CYAN, 30, 8);
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
            ParticleTypes.STREAM_CODEC.encode(buf, p);
            ParticleOptions sent = ParticleTypes.STREAM_CODEC.decode(buf);
            h.assertTrue(p.equals(sent) && buf.readableBytes() == 0, shape + " came back as " + sent);
            buf.release();
            var saved = ParticleTypes.CODEC.encodeStart(ops, p).getOrThrow();
            h.assertTrue(p.equals(ParticleTypes.CODEC.parse(ops, saved).getOrThrow()), shape + " does not save");
        }
        h.succeed();
    }
}
