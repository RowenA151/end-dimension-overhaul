package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Those the dragons keep, among themselves and with you ({@link FolkCompany}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FolkCompanyGameTests {
    private FolkCompanyGameTests() {}

    private static final String BATCH = "folkcompany";

    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 26; x++) for (int z = 0; z <= 16; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
    }

    private static <T extends Mob & FolkCompany.Folk> T folk(GameTestHelper h, EntityType<T> type, int x, int z) {
        T m = h.spawn(type, new BlockPos(x, 2, z));
        m.setYRot(180);
        return m;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        put(h, p, x, z);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(at.x, at.y, at.z);
        p.setOnGround(true);
    }

    private static void shows(GameTestHelper h, Supplier<FolkCompany.Folk> who, String mood) {
        h.assertTrue(mood.equals(who.get().company().shown()), who.get() + " shows " + who.get().company().shown() + ", not " + mood);
    }

    /** One in irons starts at a stranger who walks up, and not at one who sneaks. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 200)
    public static void oneInIronsStartsAtWhoeverWalksUp(GameTestHelper h) {
        floor(h);
        Yoked y = folk(h, ModCityFolk.YOKED.get(), 6, 8);
        y.setHome(y.blockPosition());
        ServerPlayer p = player(h, 24.5, 8.5);
        p.setShiftKeyDown(true);
        h.runAfterDelay(20, () -> put(h, p, 11.5, 8.5));
        h.runAfterDelay(50, () -> {
            h.assertTrue(y.company().shown() == null, "it started at one who sneaks: " + y.company().shown());
            p.setShiftKeyDown(false);
        });
        h.runAfterDelay(80, () -> {
            shows(h, () -> y, "perk");
            p.discard();
            h.succeed();
        });
    }

    /** Two of different kinds greet, each as it stands: one in irons, one free. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 100)
    public static void oneInIronsAndOneFreeGreet(GameTestHelper h) {
        floor(h);
        var s = folk(h, ModCityFolk.STILLED.get(), 6, 8);
        var w = folk(h, ModCityFolk.WICK.get(), 9, 8);
        w.setHome(w.blockPosition());
        w.setOpen();
        h.runAfterDelay(25, () -> h.assertTrue(s.company().greet(h.getLevel()), "nobody to greet"));
        h.runAfterDelay(50, () -> {
            shows(h, () -> s, "greet");
            shows(h, () -> w, "free_greet");
            h.assertTrue(s.company().holding() && w.company().holding(), "one of them walks off in the middle of it");
            h.succeed();
        });
    }

    /** It is glad when its friend comes home after long enough, on its feet or told to wait; not when they only stepped out. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 240)
    public static void itIsGladWhenItsFriendComesHome(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, 9.5, 8.5);
        Yoked y = folk(h, ModCityFolk.YOKED.get(), 6, 8);
        y.setOpen();
        p.interactOn(y, InteractionHand.MAIN_HAND);
        h.assertTrue(y.knows(p), "it is not its friend");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!"glad".equals(y.company().shown()), "it was glad of one who never left");
            y.company().miss();
        });
        h.runAfterDelay(50, () -> {
            shows(h, () -> y, "glad");
            p.interactOn(y, InteractionHand.MAIN_HAND);
            h.assertTrue(y.isKneeling(), "it does not kneel");
            y.company().miss();
        });
        h.runAfterDelay(175, () -> {
            shows(h, () -> y, "kneel_glad");
            h.assertTrue(y.isKneeling(), "it got up");
            p.discard();
            h.succeed();
        });
    }

    /** A dragon overhead: one in irons ducks, a free one looks up. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 100)
    public static void aDragonOverheadIsMinded(GameTestHelper h) {
        floor(h);
        for (int x = 2; x < 15; x++) for (int z = 2; z < 15; z++) for (int y = 5; y < 27; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR); // nothing between them and the sky
        ServerPlayer p = player(h, 20.5, 8.5);
        p.setShiftKeyDown(true);
        var s = folk(h, ModCityFolk.STILLED.get(), 6, 6);
        var w = folk(h, ModCityFolk.WICK.get(), 10, 10);
        w.setOpen();
        Mob dragon = net.minecraft.world.entity.EntityType.ENDER_DRAGON.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(8, 14, 8));
        dragon.moveTo(at.x, at.y, at.z);
        dragon.setNoAi(true);
        h.getLevel().addFreshEntity(dragon);
        h.runAfterDelay(40, () -> {
            dragon.discard();
            shows(h, () -> s, "cringe");
            shows(h, () -> w, "free_look_up");
            p.discard();
            h.succeed();
        });
    }
}
