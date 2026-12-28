package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The exchange (docs/07), one rule (Rowen, 2026-12-28): give to the well, get something back. An item in a Void Well is answered by
 * any of the First nearby: what the well asks today ({@link WellAskOffer}), or what the table pays ({@link Offerings}), at the same odds always.
 * Only an item a player threw is an offering. One item of a stack is taken at a time; whatever is not taken, and whatever the well gives, floats back up and is
 * never offered again by lying there. Nothing is ever drawn from a player's inventory.
 */
public final class FirstWell {
    private FirstWell() {}

    /** Persistent tag on an item entity the well has already answered: it is pushed out, not offered again. */
    public static final String ANSWERED = "endoverhaul_well_answered";
    /** Bleached coral: they bow to it. Living coral and Breathblooms: they recoil. Either floats back (item tags, so the blocks' own PRs can add to them). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WELCOME = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("first_welcome_offerings"));
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> RECOIL = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("first_recoil_offerings"));
    /** Persistent tags on an item the well holds up: since when, and the tick it was last held (it may touch two blocks at once). */
    private static final String HELD_SINCE = "endoverhaul_well_held", HELD_LAST = "endoverhaul_well_held_last";

    /**
     * An item lies in the well. One the First here would answer is first held up over the liquid for
     * {@code firstDays.offeringHoldTicks}, turning slowly in a closing ring of light, while they stop and turn to it; then
     * the well answers ({@link #offer}). Anything else, and anything with no one to hear it, goes straight to the answer.
     */
    public static void receive(ServerLevel level, BlockPos pos, ItemEntity item) {
        int hold = io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringHoldTicks();
        var data = item.getPersistentData();
        long now = level.getGameTime();
        boolean exchanged = !isAnswered(item) && item.getOwner() instanceof net.minecraft.world.entity.player.Player && exchanged(level, pos, item);
        // It stays its thrower's: two who give the same at once would find it made one stack, counted for one of them.
        if (exchanged) keepFor(item, item.getOwner());
        if (hold <= 0 || !exchanged) {
            offer(level, pos, item);
            return;
        }
        if (data.contains(HELD_LAST) && data.getLong(HELD_LAST) == now) return;
        // Held no longer than a moment ago: the same offering. Otherwise it is only now offered (or was picked up and thrown again).
        boolean held = data.contains(HELD_SINCE) && now - data.getLong(HELD_LAST) <= 5 && now > data.getLong(HELD_LAST);
        if (!held) {
            var heart = io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(level, pos);
            List<TheFirst> near = level.getEntitiesOfClass(TheFirst.class, new AABB(pos).inflate(EndOverhaulConfig.firstOfferRadius()), TheFirst::isAlive);
            if (heart == null || near.isEmpty() || !heart.heard(now, near)) {
                offer(level, pos, item);
                return;
            }
            data.putLong(HELD_SINCE, now);
            Vec3 at = Vec3.atCenterOf(pos).add(0, 0.4, 0);
            for (TheFirst f : near) if (f.getTarget() == null) f.attend(at, null, hold + 50, TheFirst.Doing.STAND);
            level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SURFACE.get(), SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        data.putLong(HELD_LAST, now);
        long t = now - data.getLong(HELD_SINCE);
        if (t >= hold) {
            data.remove(HELD_SINCE);
            data.remove(HELD_LAST);
            offer(level, pos, item);
            return;
        }
        // Up off the liquid and in to the middle of its block, against its own weight.
        item.setPickUpDelay(10);
        item.setDeltaMovement((pos.getX() + 0.5 - item.getX()) * 0.15, item.getGravity() + (pos.getY() + 0.6 - item.getY()) * 0.15, (pos.getZ() + 0.5 - item.getZ()) * 0.15);
        item.hasImpulse = true;
        if (t % 2 == 0) {
            double k = t / (double) hold, r = 1.3 * (1 - k) + 0.15, a = t * 0.35;
            for (int i = 0; i < 3; i++) {
                double b = a + i * Math.PI * 2 / 3;
                level.sendParticles(ModWeather.VOID_SPARK.get(), pos.getX() + 0.5 + Math.cos(b) * r, pos.getY() + 0.6 + k * 0.5, pos.getZ() + 0.5 + Math.sin(b) * r, 1, 0, 0, 0, 0);
            }
        }
    }

    /** Whether the First have an answer to {@code item} worth waiting for: what the well asks of its thrower, or a row of the table (living coral they recoil from at once). */
    private static boolean exchanged(ServerLevel level, BlockPos pos, ItemEntity item) {
        ItemStack stack = item.getItem();
        return stack.is(WELCOME) || WellAskOffer.wants(level, io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(level, pos), item, level.getGameTime())
                || Offerings.row(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), EndOverhaulConfig.offerings()) != null;
    }

    /** Those at the well take an offering with one gesture, from the nearest outward. */
    private static void gesture(List<TheFirst> first, BlockPos pos) {
        List<TheFirst> near = new java.util.ArrayList<>(first);
        near.sort(Comparator.comparingDouble(f -> f.distanceToSqr(Vec3.atCenterOf(pos))));
        for (int i = 0; i < near.size(); i++) near.get(i).playSoon("offering", i * 7);
    }

    public static void offer(ServerLevel level, BlockPos pos, ItemEntity item) {
        ItemStack stack = item.getItem();
        if (stack.isEmpty()) return;
        // Answered already (a gift, or what was left): pushed out. A stack that grew since (merged with a fresh throw) counts as fresh.
        var data = item.getPersistentData();
        if (data.contains(ANSWERED) && stack.getCount() <= data.getInt(ANSWERED)) {
            floatOut(level, pos, item);
            return;
        }
        // Only what a player throws is an offering: droppers and hoppers get nothing from the First.
        if (!(item.getOwner() instanceof net.minecraft.world.entity.player.Player)) {
            floatOut(level, pos, item);
            return;
        }
        List<TheFirst> first = level.getEntitiesOfClass(TheFirst.class, new AABB(pos).inflate(EndOverhaulConfig.firstOfferRadius()), TheFirst::isAlive);
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        var heart = io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(level, pos);
        // A Wellkeeper called off to a shrieker (T19) still hears its well while it watches.
        if (heart != null && heart.keeper() != null && first.stream().noneMatch(f -> heart.keeper().equals(f.getUUID()))) {
            first = new java.util.ArrayList<>(first);
            for (TheFirst f : heart.first(level)) if (heart.keeper().equals(f.getUUID()) && f.watchingNow()) first.add(f);
        }
        boolean hoard = stack.is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL_ITEM.get());
        // A part-spent Hoard Crystal (drawn as a battery) is no offering: it floats back, so its XP isn't paid twice.
        if (hoard) {
            var kept = stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
            Integer drawn = kept == null ? null : kept.get(io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.DRAWN);
            if (drawn != null && drawn > 0) {
                floatOut(level, pos, item);
                return;
            }
        }
        // What the well asks today comes first; an ask uses up none of the day's limits below.
        if (heart != null && !first.isEmpty() && heart.heard(level.getGameTime(), first) && WellAskOffer.take(level, pos, heart, item, level.getGameTime())) return;
        boolean xp = stack.is(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
        // A well that answered a Bottle o' Enchanting with First Liquid lately takes no more: they float back, unspent.
        if (xp && heart != null && heart.bottleCooling(level.getGameTime())) {
            floatOut(level, pos, item);
            return;
        }
        // Coral and blooms: they bow to bleached coral (a domain died, their space came back) and recoil from living coral or a
        // Breathbloom, the domains' own life. Neither is an exchange: it floats back.
        if (!first.isEmpty() && (stack.is(WELCOME) || stack.is(RECOIL))) {
            boolean heardHere = heart == null || heart.heard(level.getGameTime(), first);
            boolean welcome = stack.is(WELCOME);
            floatOut(level, pos, item);
            if (!heardHere) return;
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
            if (welcome) {
                gesture(first, pos);
                level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.3, c.z, 6, 0.3, 0.2, 0.3, 0.02);
                level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.3, c.z, 12, 0.5, 0.3, 0.5, 0.0);
                level.playSound(null, pos, ModSounds.WELL_ANSWER.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
                first.stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(c))).ifPresent(TheFirst::speak);
            } else {
                for (TheFirst f : first) { // each draws back out of phase
                    f.playAction("flicker");
                    Vec3 away = f.position().subtract(c).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                    double x = f.getX() + away.x * 4, z = f.getZ() + away.z * 4;
                    if (!io.github.rowena151.endoverhaul.domain.Domains.isActive(level, x, z)) f.phaseTo(x, f.getY(), z);
                }
                level.playSound(null, pos, ModSounds.THE_FIRST_RECOIL.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return;
        }
        boolean scale = stack.is(ModItems.DRAGON_SCALE.get());
        // A well buries only so many Dragon Scales a day; the rest float back for tomorrow.
        if (scale && !first.isEmpty() && heart != null && heart.heard(level.getGameTime(), first) && !heart.takeScale(level.getGameTime())) {
            floatOut(level, pos, item);
            return;
        }
        // A well drinks only so many Hoard Crystals and Shelf Crystal Clusters a day (both can be made from XP: steeped
        // End Stone, buds grown in a fed Drift field); the rest float back for tomorrow. Bottles o' Enchanting have
        // their own cooldown (first.bottleCooldownTicks); this closes the same loop for the crystals.
        boolean cluster = stack.is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get().asItem());
        if ((hoard || cluster) && !first.isEmpty() && heart != null && heart.heard(level.getGameTime(), first)
                && !(hoard ? heart.takeHoard(level.getGameTime()) : heart.takeCluster(level.getGameTime()))) {
            floatOut(level, pos, item);
            return;
        }
        // Any of the First near will do; a well that mourns its Wellkeeper answers nothing.
        boolean heard = !first.isEmpty() && (heart == null || heart.heard(level.getGameTime(), first));
        Offerings.Response r = Offerings.respond(id, level.random.nextDouble(), level.random.nextDouble(), heard,
                EndOverhaulConfig.offerings(), io.github.rowena151.endoverhaul.config.FirstConfig.endOdds());
        Vec3 centre = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
        if (xp && r == Offerings.Response.FIRST_LIQUID && heart != null) heart.bottleAnswered(level.getGameTime());
        switch (r) {
            case FLOAT_BACK -> floatOut(level, pos, item);
            case MOURN -> {
                for (TheFirst f : first) f.mourn(EndOverhaulConfig.firstMournTicks(), centre);
                floatOut(level, pos, item);
            }
            default -> {
                gesture(first, pos);
                if (xp) VillageSculk.bloom(level, pos, EndOverhaulConfig.catalystOfferingCharge()); // XP spent: the catalyst drinks (T19)
                if (hoard) VillageSculk.bloom(level, pos, io.github.rowena151.endoverhaul.config.FirstConfig.hoardCatalystCharge());
                io.github.rowena151.endoverhaul.ModAdvancements.offering(item.getOwner(), stack.copyWithCount(1));
                if (heart != null) heart.pleased(item.getOwner(), level.getGameTime(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringRegard());
                take(level, pos, item, stack);
                ItemStack gift = gift(r);
                giveOut(level, centre, gift, item.getOwner());
                giveOut(level, centre, leftover(id), item.getOwner());
                io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.shine(level, pos);
                level.sendParticles(ParticleTypes.SCULK_SOUL, centre.x, centre.y + 0.3, centre.z, 10, 0.3, 0.2, 0.3, 0.02);
                level.playSound(null, pos, gift.isEmpty() ? ModSounds.WELL_STIR.get() : ModSounds.WELL_ANSWER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                level.playSound(null, pos, ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
                first.stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(centre))).ifPresent(f -> {
                    f.getLookControl().setLookAt(centre);
                    f.speak();
                });
            }
        }
    }

    /**
     * What is left of an offering once the First have drunk what was in it, given back whatever the answer (Rowen, 2026-12-28): the
     * two they usually answer with nothing are never given for nothing.
     */
    private static ItemStack leftover(String offered) {
        return switch (offered) {
            case "minecraft:ender_eye" -> new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL);
            case "minecraft:experience_bottle" -> new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
            default -> ItemStack.EMPTY;
        };
    }

    /** What the well gives for an answer. The anchor comes uncharged. */
    public static ItemStack gift(Offerings.Response r) {
        return switch (r) {
            case FIRST_LIQUID -> new ItemStack(ModFirst.FIRST_LIQUID.get());
            case THREE_FIRST_LIQUID -> new ItemStack(ModFirst.FIRST_LIQUID.get(), 3);
            case ANCHOR -> new ItemStack(ModFirst.END_RESPAWN_ANCHOR_ITEM.get());
            case SEALED_FIRST_LIQUID -> new ItemStack(ModFirst.SEALED_FIRST_LIQUID.get());
            case FRAGMENT -> new ItemStack(ModFirst.ARCHITECTURAL_FRAGMENT.get());
            case LOCATOR -> new ItemStack(ModItems.DRIFTING_ENDER_EYE.get());
            case TRINKET -> new ItemStack(ModFirst.FIRST_TRINKET.get());
            case MOTE -> new ItemStack(io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get());
            default -> ItemStack.EMPTY;
        };
    }

    /** One of the stack is taken; the rest floats back. */
    private static void take(ServerLevel level, BlockPos pos, ItemEntity item, ItemStack stack) {
        take(level, pos, item, stack, 1);
    }

    /** {@code n} of the stack are taken; the rest floats back. */
    static void take(ServerLevel level, BlockPos pos, ItemEntity item, ItemStack stack, int n) {
        stack.shrink(n);
        if (stack.isEmpty()) item.discard();
        else {
            item.setItem(stack.copy());
            floatOut(level, pos, item);
        }
    }

    /** The well's answer rises out of it (nothing for an empty stack), never to be offered again, for {@code giver} alone to pick up. */
    static void giveOut(ServerLevel level, Vec3 centre, ItemStack gift, @javax.annotation.Nullable net.minecraft.world.entity.Entity giver) {
        if (gift.isEmpty()) return;
        ItemEntity out = new ItemEntity(level, centre.x, centre.y + 0.4, centre.z, gift);
        answered(out);
        keepFor(out, giver);
        out.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.1, 0.35, (level.random.nextDouble() - 0.5) * 0.1);
        out.hasImpulse = true;
        level.addFreshEntity(out);
    }

    /** Only {@code giver} can pick it up; what a machine gave stays anybody's. */
    private static void keepFor(ItemEntity item, @javax.annotation.Nullable net.minecraft.world.entity.Entity giver) {
        if (giver instanceof net.minecraft.world.entity.player.Player && !(giver instanceof net.neoforged.neoforge.common.util.FakePlayer)) item.setTarget(giver.getUUID());
    }

    public static void answered(ItemEntity item) {
        item.getPersistentData().putInt(ANSWERED, item.getItem().getCount());
    }

    public static boolean isAnswered(ItemEntity item) {
        return item.getPersistentData().contains(ANSWERED) && item.getItem().getCount() <= item.getPersistentData().getInt(ANSWERED);
    }

    /** Up and out over the rim. */
    static void floatOut(ServerLevel level, BlockPos pos, ItemEntity item) {
        boolean first = !isAnswered(item); // the splash once per answer, not at every re-launch of a stuck item
        answered(item);
        if (item.getDeltaMovement().y > 0.05) return;
        if (first) level.playSound(null, pos, ModSounds.WELL_SURFACE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        Vec3 away = item.position().subtract(Vec3.atBottomCenterOf(pos));
        double h = Math.hypot(away.x, away.z);
        double ax = h < 1e-3 ? level.random.nextDouble() - 0.5 : away.x / h, az = h < 1e-3 ? level.random.nextDouble() - 0.5 : away.z / h;
        item.setDeltaMovement(ax * 0.15, 0.4, az * 0.15);
        item.hasImpulse = true;
    }
}
