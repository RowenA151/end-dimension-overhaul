package io.github.rowena151.endoverhaul.gametest;

import static io.github.rowena151.endoverhaul.gametest.PartyTestSupport.*;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.first.WellAskOffer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The scene of {@link PartyTest} at a well: three give at the same moment, one leaves while the well holds their gift. */
final class PartyWells {
    private PartyWells() {}

    private static final String A = NAMES.get(0), B = NAMES.get(1), C = NAMES.get(2);

    static void wells() {
        BlockPos well = PartyMeetings.well();
        WellHeartBlockEntity heart = on(() -> (WellHeartBlockEntity) end.getBlockEntity(well));
        for (int i = 0; i < 3; i++) stand(well, i);
        until("the Wellkeeper is by its well", 90, () -> WellAskOffer.keeper(end, heart) != null, () -> heart.first(end).size() + " of the First, keeper " + heart.keeper());
        WellAskOffer.Today ask = on(() -> WellAskOffer.today(end, heart, end.getGameTime()));
        if (ask == null) throw new IllegalStateException("the well asks nothing today");
        note("the well asks for {} of {}", ask.count(), ask.item());

        // everybody the whole ask, into the same block of the well in the same tick
        for (String n : NAMES) run(() -> p(n).getInventory().clearContent());
        run(() -> heart.askDay(-2)); // whoever answered it in another scene may again
        run(() -> {
            for (String n : NAMES) give(n, well, new ItemStack(ask.item(), ask.count()));
        });
        until("three who give at once each answer the ask", 10, () -> NAMES.stream().allMatch(n -> heart.askAnswered(p(n).getUUID())), () -> NAMES.stream().map(n -> n + " " + heart.askAnswered(p(n).getUUID())).toList());
        for (String n : NAMES) check("something rises for " + n, on(() -> !risen(well, n).isEmpty()), on(() -> risen(well, n).stream().map(ItemEntity::getItem).toList()));
        List<ItemEntity> his = on(() -> risen(well, A));
        int before = all(B);
        pause(1);
        for (int i = 0; i < 20 && on(() -> his.stream().anyMatch(Entity::isAlive)); i++) {
            run(() -> his.stream().filter(Entity::isAlive).findFirst().ifPresent(e -> p(B).teleportTo(end, e.getX(), e.getY(), e.getZ(), 0, 0)));
            pause(0.1);
        }
        check("a friend standing on a reward can't take it", !his.isEmpty() && on(() -> his.stream().allMatch(Entity::isAlive)), (all(B) - before) + " of their own picked up");
        stand(well, 1);
        run(() -> his.stream().filter(Entity::isAlive).forEach(e -> e.moveTo(p(A).position())));
        until("its giver picks it up", 5, () -> !his.isEmpty() && his.stream().noneMatch(Entity::isAlive), () -> p(A).getInventory().items.stream().filter(s -> !s.isEmpty()).toList());

        // two Nether Stars at once: two answers
        clear(well);
        run(() -> {
            for (String n : List.of(A, B)) give(n, well, new ItemStack(Items.NETHER_STAR));
        });
        until("two stars given at once are both taken", 10, () -> lying(well, Items.NETHER_STAR) == 0, () -> lying(well, Items.NETHER_STAR));
        note("they brought {} and {}", on(() -> risen(well, A).stream().map(ItemEntity::getItem).toList()), on(() -> risen(well, B).stream().map(ItemEntity::getItem).toList()));

        // one leaves the game while the well holds their star
        clear(well);
        run(() -> give(A, well, new ItemStack(Items.NETHER_STAR)));
        pause(1);
        check("the well holds it up", on(() -> lying(well, Items.NETHER_STAR)) == 1, "");
        leave(A, 5);
        until("its giver leaves the game", 10, () -> p(A) == null, () -> "");
        pause(3);
        check("the well takes nothing from one who is gone, and gives nothing", on(() -> lying(well, Items.NETHER_STAR) == 1 && items(well).size() == 1), on(() -> items(well).stream().map(ItemEntity::getItem).toList()));
        until("they come back", 60, () -> p(A) != null, () -> "");
        pause(2);
        run(() -> items(well).stream().findFirst().ifPresent(e -> e.moveTo(p(A).position())));
        until("and pick their star up", 5, () -> p(A).getInventory().countItem(Items.NETHER_STAR) == 1, () -> items(well).stream().map(ItemEntity::getItem).toList());
    }

    /** Two in one well: only the first knows another well; both ride there, and the friend knows it from then on. One on the rim stays. */
    static void ride() {
        BlockPos well = PartyMeetings.well();
        WellHeartBlockEntity heart = on(() -> (WellHeartBlockEntity) end.getBlockEntity(well));
        var far = on(() -> io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed()).near(well.getX(), well.getZ(), 6000).stream()
                .filter(s -> s.distance(well.getX(), well.getZ()) > 768 && io.github.rowena151.endoverhaul.first.Wells.stands(end, s)).findFirst().orElseThrow());
        for (int i = 0; i < 3; i++) stand(well, i);
        pause(2);
        for (String n : NAMES) check(n + " knows the well they stand at", on(() -> known(n).knows(well.getX(), well.getZ())), on(() -> known(n)));
        run(() -> {
            for (String n : NAMES) p(n).setData(io.github.rowena151.endoverhaul.registry.ModLattice.KNOWN_WELLS, io.github.rowena151.endoverhaul.first.KnownWells.NONE.with(well.getX(), well.getZ()));
        });
        Vec3 in = new Vec3(well.getX() + 1.4, well.getY() + 0.3, well.getZ() + 0.5);
        at(B, end, in);
        pause(3);
        check("a well takes nobody who knows no other", on(() -> p(B).level() == end && heart.full()), on(() -> p(B).level().dimension().location()));
        run(() -> io.github.rowena151.endoverhaul.first.KnownWells.learn(p(A), far.x(), far.z()));
        at(A, end, in.add(-0.9, 0, 0.9));
        until("both in the well go into the Lattice", 10, () -> List.of(A, B).stream().allMatch(n -> p(n).level().dimension() == io.github.rowena151.endoverhaul.registry.ModLattice.LATTICE),
                () -> NAMES.stream().map(n -> n + " " + p(n).level().dimension().location()).toList());
        check("the one on the rim stays", on(() -> p(C).level() == end), "");
        until("both come out at the far well", 90, () -> List.of(A, B).stream().allMatch(n -> p(n).level() == end && far.distance(p(n).getX(), p(n).getZ()) < 12),
                () -> List.of(A, B).stream().map(n -> n + " " + p(n).position()).toList());
        until("the friend knows it now", 5, () -> known(B).knows(far.x(), far.z()), () -> known(B));
    }

    private static io.github.rowena151.endoverhaul.first.KnownWells known(String n) {
        return io.github.rowena151.endoverhaul.first.KnownWells.of(p(n));
    }

    private static int all(String n) {
        return on(() -> p(n).getInventory().items.stream().mapToInt(ItemStack::getCount).sum());
    }

    private static void stand(BlockPos well, int i) {
        at(NAMES.get(i), end, spot(end, well, 6, i));
    }

    /** Thrown by {@code n} into the well, as their drop key would; on the server thread. */
    private static void give(String n, BlockPos well, ItemStack s) {
        var e = p(n).drop(s, false, true);
        e.setDeltaMovement(Vec3.ZERO);
        e.moveTo(well.getX() + 1.5, well.getY() + 0.6, well.getZ() + 0.5);
    }

    private static List<ItemEntity> items(BlockPos well) {
        return end.getEntitiesOfClass(ItemEntity.class, new AABB(well).inflate(8));
    }

    private static int lying(BlockPos well, Item i) {
        return items(well).stream().map(ItemEntity::getItem).filter(s -> s.is(i)).mapToInt(ItemStack::getCount).sum();
    }

    private static List<ItemEntity> risen(BlockPos well, String n) {
        return items(well).stream().filter(e -> FirstWell.isAnswered(e) && p(n).getUUID().equals(e.getTarget())).toList();
    }

    private static void clear(BlockPos well) {
        run(() -> items(well).forEach(Entity::discard));
    }
}
