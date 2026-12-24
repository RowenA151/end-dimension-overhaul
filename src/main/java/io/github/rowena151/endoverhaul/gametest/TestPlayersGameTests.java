package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gravity.Push;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the other game tests count on from {@link TestPlayers}. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TestPlayersGameTests {
    @GameTest(template = "empty5")
    public static void aTestPlayerLivesLikeARealOne(GameTestHelper h) {
        Vec3 at = new Vec3(2.5, 2, 2.5);
        ServerPlayer p = TestPlayers.survivor(h, at);
        h.assertFalse(p.isCreative() || p.isSpectator() || p.getAbilities().instabuild, "not in survival");
        p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 5));
        PacketDistributor.sendToPlayer(p, new Push.Near(Optional.empty()));
        int before = p.tickCount;
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.tickCount - before >= 15, "it ticked " + (p.tickCount - before) + " times in 20 ticks");
            h.assertFalse(p.hasEffect(MobEffects.GLOWING), "its effect did not run out");
            h.assertTrue(p.position().distanceTo(h.absoluteVec(at)) < 0.01, "it moved without a client to " + p.position());
            h.assertTrue(TestPlayers.sent(p, Push.Near.class).size() == 1, "payloads seen: " + TestPlayers.sent(p, Push.Near.class).size());
            h.succeed();
        });
    }
}
