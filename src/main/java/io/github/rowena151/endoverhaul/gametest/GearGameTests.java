package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GearConfig;
import io.github.rowena151.endoverhaul.gear.ChainedArrow;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.gear.Rebound;
import io.github.rowena151.endoverhaul.overcharge.EndEnchants;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.registry.ModPinstone;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Ranged gear and shields (Rowen, 2026-12-22): chains that stake and reel, shots sent back, and Endermen that can't dodge. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GearGameTests {
    private static void floor(GameTestHelper h, int size) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double y, double z, boolean ai) {
        T m = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, 90, 0);
        m.setNoAi(!ai);
        m.setPersistenceRequired();
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** A cow that no single arrow kills. */
    private static Mob cow(GameTestHelper h, double x) {
        Mob cow = mob(h, EntityType.COW, x, 1, 13.5, false);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60);
        cow.setHealth(60);
        return cow;
    }

    /** A survival mock player looking along +x. */
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double y, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        p.moveTo(at.x, at.y, at.z, -90, 0);
        p.setYHeadRot(-90);
        return p;
    }

    private static void enchant(GameTestHelper h, ItemStack s, ResourceKey<Enchantment> key, int level) {
        s.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key), level);
    }

    private static <T extends Projectile> T shoot(T shot, Entity owner, Vec3 from, Vec3 at, float speed) {
        shot.setOwner(owner);
        shot.setPos(from);
        Vec3 d = at.subtract(from);
        shot.shoot(d.x, d.y, d.z, speed, 0);
        shot.level().addFreshEntity(shot);
        return shot;
    }

    private static Arrow arrow(GameTestHelper h) {
        return new Arrow(EntityType.ARROW, h.getLevel());
    }

    private static Vec3 mid(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    // ---- chains

    @GameTest(template = "empty27", timeoutTicks = 260)
    public static void aChainedArrowStakesWhatItHitsForAWhile(GameTestHelper h) {
        floor(h, 27);
        var pig = mob(h, EntityType.PIG, 13.5, 1, 13.5, false);
        shoot(new ChainedArrow(ModGear.CHAINED_ARROW_ENTITY.get(), h.getLevel()), null, mid(pig).add(-4, 0.2, 0), mid(pig).add(0, 0.2, 0), 1.5F);
        Vec3 home = pig.position();
        double[] far = {0};
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(GearChain.on(pig).size() == 1, "the arrow staked nothing"))
                .thenExecuteFor(60, () -> {
                    pig.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.3, 0, 0)); // it runs, always the same way
                    far[0] = Math.max(far[0], pig.position().subtract(home).horizontalDistance());
                })
                .thenExecute(() -> {
                    h.assertTrue(far[0] > 1.0, "there was no slack in the chain: it got " + far[0]);
                    h.assertTrue(far[0] < GearConfig.slack() + 1.0, "it ran " + far[0] + " blocks on a chain of " + GearConfig.slack());
                })
                .thenWaitUntil(() -> h.assertTrue(GearChain.on(pig).isEmpty(), "the chain never let go"))
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aChainedArrowPullsAFlierDownAndNoDragon(GameTestHelper h) {
        floor(h, 27);
        var flier = mob(h, EntityType.PHANTOM, 13.5, 13, 13.5, false);
        flier.setNoGravity(true);
        GearChain.stake(h.getLevel(), flier);
        var shulker = mob(h, EntityType.SHULKER, 5.5, 1, 5.5, false);
        GearChain.stake(h.getLevel(), shulker);
        h.assertTrue(GearChain.on(shulker).isEmpty(), "a shulker was chained");
        h.assertTrue(!GearChain.holds(EntityType.ENDER_DRAGON.create(h.getLevel())), "a chain would hold a dragon");
        double ground = h.absoluteVec(new Vec3(0, 1, 0)).y;
        h.succeedWhen(() -> h.assertTrue(mid(flier).y - ground < GearConfig.slack() + 0.3, "still " + (mid(flier).y - ground) + " up"));
    }

    /** What the chain tells {@code p}'s client to move at. */
    private static List<Vec3> heard(ServerPlayer p) {
        List<Vec3> all = new java.util.ArrayList<>();
        var channel = (io.netty.channel.embedded.EmbeddedChannel) p.connection.getConnection().channel();
        for (Object o; (o = channel.readOutbound()) != null; )
            if (o instanceof net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket m && m.getId() == p.getId()) all.add(new Vec3(m.getXa(), m.getYa(), m.getZa()));
        return all;
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aChainedPlayerIsHeldNotFlung(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 13.5, 1, 13.5);
        GearChain.stake(h.getLevel(), p);
        p.setPos(p.position().add(4, 0, 0)); // strains, and never gives way
        heard(p);
        h.runAfterDelay(20, () -> {
            List<Vec3> all = heard(p);
            h.assertTrue(all.size() > 10, "the chain pulled only " + all.size() + " times");
            for (Vec3 v : all) h.assertTrue(v.x < 0 && v.length() <= GearConfig.strength() + 0.05, "pulled at " + v);
            h.assertTrue(p.getDeltaMovement().horizontalDistance() < 0.01, "the pull stayed on the server: " + p.getDeltaMovement());
            h.succeed();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aChainUnseatsARiderAndATeleportSlipsIt(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 13.5, 1, 13.5);
        var horse = mob(h, EntityType.HORSE, 13.5, 1, 13.5, false);
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        p.startRiding(horse, true);
        h.assertTrue(horse.getControllingPassenger() == p, "nobody rides the horse");
        GearChain.stake(h.getLevel(), horse);
        h.assertTrue(horse.getPassengers().isEmpty(), "the rider steers it off the chain");
        h.startSequence()
                .thenExecuteAfter(5, () -> {
                    h.assertTrue(!GearChain.on(horse).isEmpty(), "the horse isn't chained");
                    horse.teleportTo(horse.getX() + 6, horse.getY(), horse.getZ()); // as far as Chorus Fruit goes
                })
                .thenExecuteAfter(3, () -> h.assertTrue(GearChain.on(horse).isEmpty(), "still chained after a teleport"))
                .thenSucceed();
    }

    private static ItemStack loaded(ItemStack ammo) {
        ItemStack bow = new ItemStack(ModGear.CHAIN_CROSSBOW.get());
        bow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(ammo));
        return bow;
    }

    @GameTest(template = "empty27", timeoutTicks = 120)
    public static void theChainCrossbowReelsInWhatItHits(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 2.5, 1, 13.5);
        var cow = cow(h, 12.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, loaded(new ItemStack(Items.ARROW)));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(cow.distanceTo(p) < 4, "the cow is " + cow.distanceTo(p) + " away"))
                .thenWaitUntil(() -> h.assertTrue(GearChain.on(cow).isEmpty(), "the chain never let go"))
                .thenExecute(() -> h.assertTrue(cow.isAlive() && cow.getHealth() < cow.getMaxHealth(), "it wasn't hurt by the arrow, or not left alive"))
                .thenSucceed();
    }

    private static void shootFrom(GameTestHelper h, ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND, loaded(new ItemStack(Items.ARROW)));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void theCrossbowsChainIsOnlySoLong(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 1.5, 1, 13.5);
        var far = mob(h, EntityType.GIANT, 24.5, 1, 13.5, false);
        shootFrom(h, p);
        Vec3 was = far.position();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(far.getHealth() < far.getMaxHealth(), "the arrow stopped at the end of its chain"))
                .thenExecuteAfter(15, () -> h.assertTrue(far.position().distanceTo(was) < 2, "a chain of " + GearConfig.reach() + " reeled in from further"))
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void theCrossbowsChainLetsGoWhenPutAway(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 1.5, 1, 13.5);
        var near = cow(h, 12.5);
        shootFrom(h, p);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(!GearChain.on(near).isEmpty(), "it was never hooked"))
                .thenExecute(() -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY))
                .thenExecuteAfter(20, () -> h.assertTrue(near.distanceTo(p) > 8, "it came on after the crossbow was put away"))
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void theCrossbowsChainGoesWithAnArrowThatMissed(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 1.5, 1, 13.5);
        p.setXRot(20);
        shootFrom(h, p);
        var chains = p.getBoundingBox().inflate(24);
        h.assertTrue(!h.getLevel().getEntitiesOfClass(GearChain.class, chains).isEmpty(), "no chain behind the arrow");
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(GearChain.class, chains, c -> c.holder() == p).isEmpty(), "the chain still lies there with the landed arrow");
            h.succeed();
        });
    }

    // ---- shields

    /** Shoots {@code shot} from a target at a player who has been raising {@code shield} for {@code raised} ticks; how many rebounds. */
    private static void shieldTest(GameTestHelper h, ItemStack shield, int raised, java.util.function.Function<LivingEntity, Projectile> shot, boolean back) {
        floor(h, 27);
        ServerPlayer p = player(h, 6.5, 1, 13.5);
        var foe = mob(h, EntityType.IRON_GOLEM, 14.5, 1, 13.5, false);
        p.setItemInHand(InteractionHand.OFF_HAND, shield);
        Projectile s = shot.apply(foe);
        if (s instanceof AbstractArrow a) a.setBaseDamage(4);
        p.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < raised; i++) p.doTick();
        h.assertTrue(p.getTicksUsingItem() == raised, "raised for " + p.getTicksUsingItem() + " ticks, not " + raised);
        Vec3 from = p.getEyePosition().add(1.6, -0.3, 0);
        shoot(s, foe, from, p.getEyePosition().add(0, -0.3, 0), 1.5F);
        float hp = p.getHealth();
        h.startSequence()
                .thenIdle(back ? 0 : 25)
                .thenWaitUntil(() -> {
                    h.assertTrue(p.getHealth() == hp, "the player was hurt through the shield");
                    if (back) h.assertTrue(foe.getHealth() < foe.getMaxHealth(), "the shot never came back to its shooter");
                    else h.assertTrue(foe.getHealth() == foe.getMaxHealth(), "a shot met too late, or on a plain shield, went back");
                })
                .thenSucceed();
    }

    private static ItemStack rebounding(GameTestHelper h, ItemStack s) {
        enchant(h, s, Rebound.KEY, 1);
        return s;
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aShellShieldSendsAnArrowBack(GameTestHelper h) {
        shieldTest(h, new ItemStack(ModGear.SHELL_SHIELD.get()), 6, f -> arrow(h), true);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aReboundShieldSendsAShulkerBulletBack(GameTestHelper h) {
        shieldTest(h, rebounding(h, new ItemStack(Items.SHIELD)), 6, f -> new ShulkerBullet(EntityType.SHULKER_BULLET, h.getLevel()), true);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aReboundShieldSendsAFireballBack(GameTestHelper h) {
        shieldTest(h, rebounding(h, new ItemStack(Items.SHIELD)), 6, f -> new SmallFireball(EntityType.SMALL_FIREBALL, h.getLevel()), true);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aPlainShieldOnlyBlocks(GameTestHelper h) {
        shieldTest(h, new ItemStack(Items.SHIELD), 6, f -> arrow(h), false);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aShieldHeldUpAllAlongOnlyBlocks(GameTestHelper h) {
        shieldTest(h, new ItemStack(ModGear.SHELL_SHIELD.get()), 30, f -> arrow(h), false);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void bothTogetherLeaveMoreTime(GameTestHelper h) {
        shieldTest(h, rebounding(h, new ItemStack(ModGear.SHELL_SHIELD.get())), GearConfig.reboundWindow() + 3, f -> arrow(h), true);
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aShieldTappedBlindlyOnlyBlocks(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 6.5, 1, 13.5);
        var foe = mob(h, EntityType.IRON_GOLEM, 14.5, 1, 13.5, false);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModGear.SHELL_SHIELD.get()));
        int[] t = {0};
        h.onEachTick(() -> { // 8 ticks up, 2 down
            if (t[0] % 10 == 0) p.startUsingItem(InteractionHand.OFF_HAND);
            if (t[0] % 10 == 8) p.stopUsingItem();
            p.doTick();
            if (t[0]++ == 26) shoot(arrow(h), foe, p.getEyePosition().add(1.6, -0.3, 0), p.getEyePosition().add(0, -0.3, 0), 1.5F);
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "the shield did not even block");
            h.assertTrue(foe.getHealth() == foe.getMaxHealth(), "a blind tap sent the arrow back");
            p.stopUsingItem();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aBlazeFeelsItsOwnFireballComeBack(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 6.5, 1, 13.5);
        var blaze = mob(h, EntityType.BLAZE, 12.5, 1, 13.5, false);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModGear.SHELL_SHIELD.get()));
        p.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 5; i++) p.doTick();
        shoot(new SmallFireball(EntityType.SMALL_FIREBALL, h.getLevel()), blaze, p.getEyePosition().add(1.6, -0.3, 0), p.getEyePosition().add(0, -0.3, 0), 1.5F);
        h.succeedWhen(() -> h.assertTrue(blaze.getHealth() == blaze.getMaxHealth() - (float) GearConfig.reboundFireball(), "the Blaze has " + blaze.getHealth() + " health"));
    }

    // ---- making them

    @GameTest(template = "empty")
    public static void theUpgradesKeepWhatWasOnThem(GameTestHelper h) {
        var level = h.getLevel();
        ItemStack bow = new ItemStack(Items.CROSSBOW), shield = new ItemStack(Items.SHIELD);
        enchant(h, bow, Enchantments.QUICK_CHARGE, 3);
        enchant(h, shield, Enchantments.UNBREAKING, 3);
        shield.set(DataComponents.BASE_COLOR, net.minecraft.world.item.DyeColor.PURPLE);
        for (var t : List.of(new SmithingRecipeInput(new ItemStack(Items.CHAIN), bow, new ItemStack(Items.IRON_BLOCK)),
                new SmithingRecipeInput(new ItemStack(Items.SHULKER_SHELL), shield, new ItemStack(Items.SHULKER_SHELL)))) {
            var r = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, t, level).orElseThrow(() -> new net.minecraft.gametest.framework.GameTestAssertException("no upgrade for " + t.base()));
            ItemStack made = r.value().assemble(t, level.registryAccess());
            h.assertTrue(made.is(t.base().is(Items.CROSSBOW) ? ModGear.CHAIN_CROSSBOW.get() : ModGear.SHELL_SHIELD.get()), "made " + made);
            h.assertTrue(made.getEnchantments().equals(t.base().getEnchantments()), "the upgrade lost its enchantments");
        }
        ItemStack a = new ItemStack(Items.ARROW), n = ItemStack.EMPTY;
        var in = CraftingInput.of(3, 3, List.of(n, a, n, a, new ItemStack(Items.CHAIN), a, n, a, n));
        ItemStack arrows = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level).orElseThrow().value().assemble(in, level.registryAccess());
        h.assertTrue(arrows.is(ModGear.CHAINED_ARROW.get()) && arrows.getCount() == 4, "four arrows and a chain made " + arrows);
        ItemStack brewed = level.potionBrewing().mix(new ItemStack(ModPinstone.PINSTONE.get()), PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
        h.assertTrue(brewed.get(DataComponents.POTION_CONTENTS).is(ModPotions.PINNING), "Awkward and Pinstone brewed " + brewed);
        ItemStack bannered = new ItemStack(ModGear.SHELL_SHIELD.get());
        bannered.set(DataComponents.BASE_COLOR, net.minecraft.world.item.DyeColor.PURPLE);
        h.assertTrue(bannered.getDescriptionId().equals("item.endoverhaul.shell_shield"), "a dyed shell shield is called " + bannered.getDescriptionId());
        ItemStack any = rebounding(h, new ItemStack(Items.SHIELD));
        h.assertTrue(any.getItem().supportsEnchantment(any, any.getEnchantments().keySet().iterator().next()), "Rebound does not fit a shield");
        h.succeed();
    }

    // ---- Endermen that can't teleport can't dodge

    private static void enderman(GameTestHelper h, java.util.function.Consumer<EnderMan> first, Projectile shot, boolean hit) {
        floor(h, 5);
        TestChunks.force(h, 40);
        EnderMan man = mob(h, EntityType.ENDERMAN, 2.5, 1, 2.5, false);
        first.accept(man);
        Vec3 at = mid(man), was = man.position();
        shoot(shot, null, at.add(-1.6, 0, 0), at, 1.5F);
        h.startSequence().thenIdle(8).thenExecute(() -> {
            boolean hurt = man.getHealth() < man.getMaxHealth();
            h.assertTrue(hurt == hit, hit ? "it dodged, though it can't teleport" : "a free Enderman was hit by an arrow");
            if (hit) {
                h.assertTrue(man.position().distanceTo(was) < 2, "it teleported");
                if (shot instanceof Arrow) h.assertTrue(shot.isRemoved(), "the arrow that hit it flew on");
            }
            man.discard();
            h.setBlock(new BlockPos(4, 1, 4), Blocks.AIR);
        }).thenSucceed();
    }

    @GameTest(template = "empty5", timeoutTicks = 60, batch = "gearEndermen")
    public static void aFreeEndermanStillDodges(GameTestHelper h) {
        enderman(h, m -> {}, arrow(h), false);
    }

    @GameTest(template = "empty5", timeoutTicks = 60, batch = "gearPinned")
    public static void aPinnedEndermanIsHit(GameTestHelper h) {
        enderman(h, m -> m.addEffect(new MobEffectInstance(ModOvercharge.PINNED, 100)), arrow(h), true);
    }

    @GameTest(template = "empty5", timeoutTicks = 60, batch = "gearPinstone")
    public static void anEndermanByAPinstoneIsHit(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), ModPinstone.PINSTONE.get());
        enderman(h, m -> {}, arrow(h), true);
    }

    @GameTest(template = "empty5", timeoutTicks = 60, batch = "gearTipped")
    public static void anArrowOfPinningHitsAndPinsAnEnderman(GameTestHelper h) {
        ItemStack tipped = PotionContents.createItemStack(Items.TIPPED_ARROW, ModPotions.PINNING);
        EnderMan[] man = new EnderMan[1];
        Arrow a = new Arrow(h.getLevel(), 0, 0, 0, tipped, null);
        enderman(h, m -> man[0] = m, a, true);
        h.runAfterDelay(6, () -> h.assertTrue(man[0].hasEffect(ModOvercharge.PINNED), "the tip did not pin it"));
    }

    @GameTest(template = "empty5", timeoutTicks = 60, batch = "gearTrident")
    public static void aPinningTridentHitsAnEnderman(GameTestHelper h) {
        ItemStack t = new ItemStack(Items.TRIDENT);
        enchant(h, t, EndEnchants.PINNING, 1);
        enderman(h, m -> {}, new ThrownTrident(h.getLevel(), 0, 0, 0, t), true);
    }
}
