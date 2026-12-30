package io.github.rowena151.endoverhaul.gametest;

import static io.github.rowena151.endoverhaul.gametest.PartyTestSupport.*;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.first.WellAskOffer;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The scenes of {@link PartyTest} away from the fights: mounts, creatures that strike back, the First, Relays, gates. */
final class PartyMeetings {
    private PartyMeetings() {}

    private static final String A = NAMES.get(0), B = NAMES.get(1), C = NAMES.get(2);
    private static final BlockPos DECK = new BlockPos(0, 220, 0);

    static ServerLevel over() {
        return server.overworld();
    }

    /** A bare floor of {@code s} high over the Overworld, {@code r} blocks each way (a fluid gets a rim and a bed). */
    static void deck(int r, BlockState s) {
        run(() -> {
            boolean wet = !s.getFluidState().isEmpty();
            for (BlockPos p : BlockPos.betweenClosed(DECK.offset(-r - 1, wet ? -3 : 0, -r - 1), DECK.offset(r + 1, 24, r + 1))) {
                boolean rim = Math.max(Math.abs(p.getX()), Math.abs(p.getZ())) == r + 1;
                BlockState is = p.getY() > DECK.getY() ? Blocks.AIR.defaultBlockState() : rim || wet && p.getY() == DECK.getY() - 3 ? Blocks.END_STONE.defaultBlockState() : s;
                over().setBlock(p, is, Block.UPDATE_CLIENTS);
            }
            over().getEntitiesOfClass(Entity.class, new AABB(DECK).inflate(r + 60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        });
    }

    static <T extends Mob> T put(EntityType<T> type, Vec3 at) {
        return on(() -> {
            T m = type.create(over());
            m.setPersistenceRequired();
            m.moveTo(at.x, at.y, at.z, 0, 0);
            over().addFreshEntity(m);
            return m;
        });
    }

    static Vec3 deckAt(double x, double z) {
        return new Vec3(DECK.getX() + x, DECK.getY() + 1, DECK.getZ() + z);
    }

    /** Whether everybody's game has {@code e} within {@code by} blocks of where the server has it. */
    static boolean agree(Entity e, double by) {
        for (String n : NAMES) {
            if (p(n) == null) continue;
            Vec3 s = seen(n, e);
            if (s == null || s.distanceTo(e.position()) > by) return false;
        }
        return true;
    }

    static Object apart(Entity e) {
        StringBuilder b = new StringBuilder();
        for (String n : NAMES) if (p(n) != null) b.append(n).append(' ').append(seen(n, e) == null ? "sees nothing" : f(seen(n, e).distanceTo(e.position()))).append(", ");
        return b;
    }

    private static boolean rides(String who, Entity e) {
        return on(() -> p(who) != null && p(who).getVehicle() == e);
    }

    // ---------------------------------------------------------------- mounts

    /** Beside the Drifter and up on it at once: tears on a bed lift whoever stands in them. */
    static void mount(String n, VoidDrifter d) {
        at(n, over(), on(() -> d.position().add(1.8, 0.6, 0)));
        pause(0.25);
        tell(n, "use " + on(d::getId));
    }

    static void mounts() {
        deck(24, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        VoidDrifter d = put(ModDrifters.VOID_DRIFTER.get(), deckAt(0, 0));
        run(() -> {
            d.setLarge(true);
            d.setAge(0);
        });
        at(A, over(), deckAt(1.5, 0.5));
        at(B, over(), deckAt(-1.5, 0.5));
        at(C, over(), deckAt(0, 25));
        until("everybody sees the Drifter", 20, () -> agree(d, 1.5), () -> apart(d));
        mount(A, d);
        until("one gets on it", 5, () -> p(A).getVehicle() == d, () -> d.getPassengers().size());
        mount(B, d);
        until("a friend gets on behind", 5, () -> p(B).getVehicle() == d && d.getControllingPassenger() == p(A), () -> d.getPassengers().size());
        mount(C, d);
        pause(1);
        check("there is no third seat", !rides(C, d), on(() -> d.getPassengers().size()));
        at(C, over(), deckAt(0, 25));
        Vec3 from = on(d::position);
        tell(A, "keys f 60 0 0");
        pause(1.5);
        double worst = 0;
        for (int i = 0; i < 8; i++) {
            worst = Math.max(worst, on(() -> {
                Vec3 s = seen(B, d);
                return s == null ? 99 : s.distanceTo(d.position());
            }));
            sleep(100);
        }
        check("the one behind is carried along smoothly", worst < 3, "at most " + f(worst) + " blocks behind the server");
        pause(2);
        check("the one in front steers it", on(() -> d.position().distanceTo(from) > 4), f(on(() -> d.position().distanceTo(from))));
        until("all three see it, and both on it, where it stands", 5, () -> agree(d, 0.8) && agree(p(A), 1) && agree(p(B), 1), () -> apart(d).toString() + apart(p(A)) + apart(p(B)));
        check("each game shows both riders on it", on(() -> view(C).get("see@" + p(A).getId()).contains("," + d.getId() + ",") && view(C).get("see@" + p(B).getId()).contains("," + d.getId() + ",")),
                view(C).get("vehicle"));
        leave(A, 5);
        until("the one in front leaves the game: the other keeps the Drifter", 10, () -> p(A) == null && !d.isRemoved() && p(B).getVehicle() == d, () -> d.isRemoved());
        Vec3 was = on(d::position);
        tell(B, "keys f 40 180 0");
        until("and steers it now", 6, () -> d.position().distanceTo(was) > 2, () -> d.position().distanceTo(was));
        until("the one who left comes back on their own feet", 60, () -> p(A) != null && p(A).getVehicle() == null, () -> p(A) == null ? "away" : p(A).getVehicle());
        tell(B, "keys s 10");
        until("getting off", 5, () -> p(B).getVehicle() == null, () -> p(B).getVehicle());
        check("the Drifter stays", on(() -> !d.isRemoved() && d.isAlive()), "");

        // alone on it, it goes with its rider and comes back with them, once
        mount(A, d);
        until("one rides alone", 5, () -> p(A).getVehicle() == d, () -> "");
        UUID id = on(d::getUUID);
        leave(A, 4);
        until("leaves with it", 10, () -> p(A) == null, () -> "");
        until("and comes back on it", 60, () -> p(A) != null && p(A).getVehicle() instanceof VoidDrifter v && v.getUUID().equals(id), () -> p(A) == null ? "away" : String.valueOf(p(A).getVehicle()));
        check("the one, not two", on(() -> over().getEntitiesOfClass(VoidDrifter.class, new AABB(DECK).inflate(64)).size()) == 1, "");
        run(() -> over().getEntitiesOfClass(VoidDrifter.class, new AABB(DECK).inflate(64)).forEach(Entity::discard));

        // two Elder Wyrms side by side
        deck(24, Blocks.END_STONE.defaultBlockState());
        ElderWyrm one = put(ModElderWyrms.ELDER_WYRM.get(), deckAt(-8, -8)), two = put(ModElderWyrms.ELDER_WYRM.get(), deckAt(8, -8));
        run(() -> {
            one.tame(p(A));
            two.tame(p(B));
        });
        at(A, over(), deckAt(-8, -6));
        at(B, over(), deckAt(8, -6));
        at(C, over(), deckAt(0, 6));
        until("everybody sees both Elder Wyrms", 20, () -> agree(one, 2) && agree(two, 2), () -> apart(one));
        for (String n : List.of(A, B)) {
            ElderWyrm w = n.equals(A) ? one : two;
            at(n, over(), on(() -> w.position().add(1.5, 0.2, 1.5)));
            pause(0.4);
            tell(n, "use " + on(w::getId));
            until(n + " rides theirs", 5, () -> p(n).getVehicle() == w && w.getControllingPassenger() == p(n), () -> w.getPassengers().size());
        }
        at(C, over(), on(() -> one.position().add(0, 0.2, 2)));
        pause(0.4);
        tell(C, "use " + on(one::getId));
        pause(1);
        check("nobody pulls a rider off or gets on behind", rides(A, one) && !rides(C, one), on(() -> one.getPassengers().size()));
        Vec3 a0 = on(one::position), b0 = on(two::position);
        tell(A, "keys fj 80 0 -20");
        tell(B, "keys fj 80 0 -20");
        pause(2);
        double far = 0;
        for (int i = 0; i < 10; i++) {
            far = Math.max(far, on(() -> Math.max(seen(B, one) == null ? 99 : seen(B, one).distanceTo(one.position()), seen(A, two) == null ? 99 : seen(A, two).distanceTo(two.position()))));
            sleep(100);
        }
        check("they fly side by side and see each other fly", far < 5 && on(() -> one.position().distanceTo(a0) > 5 && two.position().distanceTo(b0) > 5), f(far) + " blocks behind at most, flown " + f(on(() -> one.position().distanceTo(a0))) + " and " + f(on(() -> two.position().distanceTo(b0))));
        run(() -> {
            one.discard();
            two.discard();
        });
    }

    // ---------------------------------------------------------------- blows

    static void knock() {
        deck(24, Blocks.END_STONE.defaultBlockState());
        at(A, over(), deckAt(0, -2));
        at(B, over(), deckAt(3, 1));
        at(C, over(), deckAt(-10, 10));
        for (String n : NAMES) command("item replace entity " + n + " hotbar.0 with wooden_sword");
        Mob v = put(ModVaulters.VAULTER.get(), deckAt(0, 0));
        toughen(v);
        until("everybody sees the Vaulter", 20, () -> agree(v, 2), () -> apart(v));
        float a = on(() -> p(A).getHealth()), b = on(() -> p(B).getHealth());
        Vec3 stood = on(() -> p(A).position());
        run(() -> v.hurt(v.damageSources().playerAttack(p(A)), 1));
        double[] thrown = {0};
        until("a struck Vaulter butts who struck it", 12, () -> {
            thrown[0] = Math.max(thrown[0], p(A).position().distanceTo(stood));
            return p(A).getHealth() < a;
        }, () -> p(A).getHealth());
        for (int i = 0; i < 10; i++) {
            thrown[0] = Math.max(thrown[0], on(() -> p(A).position().distanceTo(stood)));
            sleep(100);
        }
        check("who is thrown on their own screen too", thrown[0] > 1 && on(() -> agree(p(A), 1.5)), f(thrown[0]) + " blocks, " + apart(p(A)));
        check("the friend beside them is left alone", on(() -> p(B).getHealth()) >= b, on(() -> p(B).getHealth()));

        // struck by two at once, and the one it is after leaves while it winds up
        pause(FightBackConfig.vaulterCooldown() / 20.0 + 1);
        at(A, over(), on(() -> v.position().add(3, 0.1, 0)));
        at(B, over(), on(() -> v.position().add(0, 0.1, 3)));
        run(() -> {
            v.hurt(v.damageSources().playerAttack(p(A)), 1);
            v.invulnerableTime = 0;
            v.hurt(v.damageSources().playerAttack(p(B)), 1);
        });
        pause(0.4);
        leave(A, 4);
        pause(6);
        check("one leaves as it winds up: it neither hangs nor holds a grudge", on(() -> v.isAlive() && (v.getTarget() == null || v.getTarget() == p(B))), on(() -> String.valueOf(v.getTarget())));
        until("the one who left is back", 60, () -> p(A) != null, () -> "");
        run(v::discard);

        // hard blows from two sides: it ends up in the same place for everyone
        for (String id : List.of("endoverhaul:peeled", "endoverhaul:chorus_crawler", "endoverhaul:scutter", "endoverhaul:skylance")) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.ResourceLocation.parse(id)).orElse(null);
            if (type == null) {
                note("no such creature: {}", id);
                continue;
            }
            for (String n : NAMES) command("effect give " + n + " resistance 60 4");
            at(A, over(), deckAt(0, -3));
            at(B, over(), deckAt(3, 0));
            at(C, over(), deckAt(-9, 9));
            @SuppressWarnings("unchecked") Mob m = put((EntityType<? extends Mob>) type, deckAt(0, 0));
            toughen(m);
            until("everybody sees the " + type.getDescriptionId(), 20, () -> agree(m, 3), () -> apart(m));
            Vec3 at = on(m::position);
            run(() -> {
                m.hurt(m.damageSources().playerAttack(p(A)), 2);
                m.knockback(1.5, p(A).getX() - m.getX(), p(A).getZ() - m.getZ());
            });
            pause(0.3);
            run(() -> {
                m.invulnerableTime = 0;
                m.hurt(m.damageSources().playerAttack(p(B)), 2);
                m.knockback(1.5, p(B).getX() - m.getX(), p(B).getZ() - m.getZ());
            });
            double worst = 0, went = 0;
            for (int i = 0; i < 15; i++) {
                went = Math.max(went, on(() -> m.position().distanceTo(at)));
                sleep(100);
            }
            check("two blows move it", went > 1, f(went) + " blocks");
            until("it comes to rest in the same place for all three", 8, () -> agree(m, 1.5), () -> apart(m));
            run(m::discard);
        }
    }

    private static void toughen(Mob m) {
        run(() -> {
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            m.setHealth(500);
        });
    }

    // ---------------------------------------------------------------- the First

    /** The Heart of the well nearest the middle of the End. */
    static BlockPos well() {
        return on(() -> {
            var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.<Structure>create(Registries.STRUCTURE, io.github.rowena151.endoverhaul.EndOverhaul.id("first_well")));
            var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, new BlockPos(0, 64, 0), 1, 24000);
            if (hits.isEmpty()) throw new IllegalStateException("no well near");
            BlockPos h = hits.getFirst().pos();
            for (BlockPos q : BlockPos.betweenClosed(h.getX() + 8, end.getMinBuildHeight(), h.getZ() + 8, h.getX() + 8, end.getMaxBuildHeight() - 1, h.getZ() + 8))
                if (end.getBlockState(q).is(ModFirst.WELL_HEART.get())) return q.immutable();
            throw new IllegalStateException("no well heart at " + h);
        });
    }

    static void first() {
        BlockPos well = well();
        WellHeartBlockEntity heart = on(() -> (WellHeartBlockEntity) end.getBlockEntity(well));
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, well, 6, i));
        until("the Wellkeeper is by its well", 90, () -> WellAskOffer.keeper(end, heart) != null, () -> heart.first(end).size() + " of the First, keeper " + heart.keeper());
        WellAskOffer.Today ask = on(() -> WellAskOffer.today(end, heart, end.getGameTime()));
        TheFirst k = on(() -> WellAskOffer.keeper(end, heart));
        if (ask == null || k == null) throw new IllegalStateException("the well asks nothing today");
        note("the well asks for {} of {}", ask.count(), ask.item());
        for (String n : List.of(A, B)) {
            run(() -> {
                p(n).getInventory().clearContent();
                p(n).getInventory().setItem(0, new ItemStack(ask.item(), Math.min(64, ask.count() + 3)));
            });
            tell(n, "slot 0");
            run(() -> { // thrown into the well, as its drop key would
                var e = p(n).drop(p(n).getInventory().removeItemNoUpdate(0), false, true);
                e.setDeltaMovement(Vec3.ZERO);
                e.moveTo(well.getX() + 1.5, well.getY() + 0.6, well.getZ() + 0.5);
            });
            until(n + " answers the ask alone", 5, () -> heart.askAnswered(p(n).getUUID()), () -> heart.askGiven(p(n).getUUID()) + " given");
            int had = Math.min(64, ask.count() + 3);
            var out = on(() -> end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(well).inflate(6)).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem).toList());
            int kept = out.stream().filter(i -> i.is(ask.item())).mapToInt(ItemStack::getCount).sum(), others = out.stream().filter(i -> !i.is(ask.item())).mapToInt(ItemStack::getCount).sum();
            check("only what was asked is taken, and a reward rises out of the well", kept == had - ask.count() && others > 0 || others == 0 && kept > had - ask.count(), out); // or more of the same
            run(() -> end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(well).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard));
        }
        run(() -> p(C).getInventory().setItem(0, new ItemStack(ask.item(), 64)));
        check("one who gave nothing has answered nothing", !on(() -> heart.askAnswered(p(C).getUUID())), "");
        // both hold out a trinket in the same tick: one is taken, the other kept
        for (String n : List.of(A, B)) {
            run(() -> {
                p(n).getInventory().clearContent();
                p(n).getInventory().setItem(0, new ItemStack(ModFirst.FIRST_TRINKET.get(), 1));
                k.setTrinketReadyAt(0);
            });
            beside(n, k);
        }
        run(() -> {
            for (String n : List.of(A, B)) p(n).sendSystemMessage(net.minecraft.network.chat.Component.literal("#party use " + k.getId()));
        });
        pause(2);
        int left = count(A, ModFirst.FIRST_TRINKET.get()) + count(B, ModFirst.FIRST_TRINKET.get());
        check("two trinkets held out at once: one taken, the other kept", left == 1, left + " left, cooldown to " + on(k::trinketReadyAt));
    }

    private static void beside(String n, Entity e) {
        run(() -> p(n).teleportTo(end, e.getX() + (n.equals(A) ? 1.2 : -1.2), e.getY(), e.getZ(), 0, 0));
        pause(0.5);
    }

    // ---------------------------------------------------------------- Relays

    /** On the ground of the first domain, so far east of its middle. */
    private static BlockPos ground(int east) {
        return on(() -> {
            var lat = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var c = lat.cluster(0, 0);
            int x = c.centerX() * lat.settings().endScale() + east, z = c.centerZ() * lat.settings().endScale() + 40;
            end.getChunk(x >> 4, z >> 4);
            return new BlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
        });
    }

    static void relays() {
        BlockPos shared = ground(40);
        run(() -> end.setBlockAndUpdate(shared, ModRelay.ENDER_RELAY.get().defaultBlockState()));
        check("a Relay in a living domain is everybody's", on(() -> EnderRelays.scopeAt(end, shared).scope() == EnderRelays.Scope.COMMUNAL), on(() -> EnderRelays.scopeAt(end, shared)));
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, shared, 2, i));
        pause(2);
        for (String n : NAMES) run(() -> p(n).getInventory().clearContent());
        put(A, shared, new ItemStack(Items.DIAMOND, 10));
        until("what one puts in", 3, () -> count0(A) == 0, () -> count0(A));
        tell(B, "click " + where(shared));
        until("another takes out", 3, () -> count0(B) == 10, () -> count0(B));
        put(A, shared, new ItemStack(Items.DIAMOND, 1));
        pause(1);
        run(() -> { // both reach for the one diamond in the same tick
            p(B).getInventory().clearContent();
            for (String n : List.of(B, C)) p(n).sendSystemMessage(net.minecraft.network.chat.Component.literal("#party click " + where(shared)));
        });
        pause(2);
        check("two reach for one diamond: one gets it", on(() -> count0(B) + count0(C)) == 1, on(() -> count0(B) + " and " + count0(C)));

        BlockPos own = DECK.above();
        deck(8, Blocks.END_STONE.defaultBlockState());
        run(() -> over().setBlockAndUpdate(own, ModRelay.ENDER_RELAY.get().defaultBlockState()));
        for (int i = 0; i < 3; i++) at(NAMES.get(i), over(), spot(over(), own, 2, i));
        pause(2);
        for (String n : NAMES) run(() -> p(n).getInventory().clearContent());
        put(A, own, new ItemStack(Items.DIAMOND, 7));
        until("elsewhere what one puts in", 3, () -> count0(A) == 0, () -> count0(A));
        tell(B, "click " + where(own));
        pause(1);
        check("another can't take", on(() -> count0(B)) == 0, on(() -> count0(B)));
        leave(A, 3);
        until("the owner leaves", 10, () -> p(A) == null, () -> "");
        until("and comes back", 60, () -> p(A) != null, () -> "");
        pause(3);
        tell(A, "click " + where(own));
        until("to find it there", 4, () -> count0(A) == 7, () -> count0(A));
    }

    private static String where(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static int count0(String n) {
        return p(n).getInventory().countItem(Items.DIAMOND);
    }

    private static void put(String n, BlockPos relay, ItemStack s) {
        run(() -> {
            p(n).getInventory().clearContent();
            p(n).getInventory().setItem(0, s);
        });
        tell(n, "slot 0");
        tell(n, "keys s 20");
        pause(0.5);
        tell(n, "click " + where(relay));
        pause(1);
    }

    // ---------------------------------------------------------------- gates

    static void gates() {
        BlockPos near = ground(40), far = ground(-200);
        UUID id = UUID.randomUUID();
        run(() -> {
            var loose = RiftRegistry.edit(server, n -> n.create(id, RiftRegistry.place(end, near)));
            RiftRegistry.edit(server, n -> n.place(loose, RiftRegistry.place(end, far)));
            RiftGates.setHalf(end, near, id, 0, 0, false);
            RiftGates.setHalf(end, far, id, 1, 0, false);
        });
        for (int i = 0; i < 3; i++) {
            at(NAMES.get(i), end, spot(end, near, 3, i));
            String n = NAMES.get(i);
            run(() -> {
                p(n).getInventory().clearContent();
                p(n).getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 4));
            });
            tell(n, "slot 0");
        }
        pause(3);
        run(() -> { // two in the same tick
            for (String n : List.of(A, B)) p(n).sendSystemMessage(net.minecraft.network.chat.Component.literal("#party click " + where(near)));
        });
        until("two go through a Rift Gate at once", 10, () -> p(A).blockPosition().closerThan(far, 5) && p(B).blockPosition().closerThan(far, 5), () -> p(A).blockPosition() + " " + p(B).blockPosition());
        until("and stand by its other half, each where the other sees them", 30, () -> seen(A, p(B)) != null && seen(A, p(B)).distanceTo(p(B).position()) < 1 && p(A).blockPosition().closerThan(far, 4), () -> seen(A, p(B)));
        check("for a pearl each", count(A, Items.ENDER_PEARL) == 3 && count(B, Items.ENDER_PEARL) == 3, count(A, Items.ENDER_PEARL) + " " + count(B, Items.ENDER_PEARL));
        check("the one who stayed sees neither", on(() -> seen(C, p(A)) == null && seen(C, p(B)) == null), "");
        tell(C, "click " + where(near));
        leave(C, 3);
        until("one leaves in the middle of a crossing", 10, () -> p(C) == null, () -> "");
        until("and comes back", 60, () -> p(C) != null, () -> "");
        pause(2);
        check("to one side or the other, whole", on(() -> p(C).isAlive() && (p(C).blockPosition().closerThan(far, 8) || p(C).blockPosition().closerThan(near, 8))), on(() -> p(C).level().dimension().location() + " " + p(C).blockPosition()));
        for (int i = 0; i < 8 && !on(() -> p(A).blockPosition().closerThan(near, 4)); i++) { // a click before the client has the land there meets only air
            tell(A, "click " + where(far));
            pause(2);
        }
        until("and one goes home", 10, () -> p(A).blockPosition().closerThan(near, 4), () -> p(A).blockPosition());
    }
}
