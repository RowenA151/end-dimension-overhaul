package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The exchange (docs/07): an item in a Void Well is answered by the First nearby (pure table: {@link Offerings}).
 * Only an item a player threw is an offering. One item of a stack is taken at a time; whatever is not taken, and whatever the well gives, floats back up and is
 * never offered again by lying there. Nothing is ever drawn from a player's inventory.
 */
public final class FirstWell {
    private FirstWell() {}

    /** Persistent tag on an item entity the well has already answered: it is pushed out, not offered again. */
    public static final String ANSWERED = "endoverhaul_well_answered";
    /** Bleached coral: welcome. Living coral and Breathblooms: they recoil (item tags, so the blocks' own PRs can add to them). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WELCOME = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("first_welcome_offerings"));
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> RECOIL = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("first_recoil_offerings"));
    /** Small End gifts (ticket A): taken, they warm the well for a while, and now and then bring a mote back. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SMALL = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("first_small_offerings"));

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
        if (hold <= 0 || isAnswered(item) || !(item.getOwner() instanceof net.minecraft.world.entity.player.Player) || !exchanged(item.getItem())) {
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
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5 + Math.cos(b) * r, pos.getY() + 0.6 + k * 0.5, pos.getZ() + 0.5 + Math.sin(b) * r, 1, 0, 0, 0, 0);
            }
        }
    }

    /** Whether the First have an answer to {@code stack} worth waiting for (living coral they recoil from at once). */
    private static boolean exchanged(ItemStack stack) {
        return stack.is(WELCOME) || stack.is(SMALL) || stack.is(ModFirst.ARCHITECTURAL_FRAGMENT.get())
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
        boolean xp = stack.is(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
        // A well that answered a Bottle o' Enchanting with First Liquid lately takes no more: they float back, unspent.
        if (xp && heart != null && heart.bottleCooling(level.getGameTime())) {
            floatOut(level, pos, item);
            return;
        }
        // Coral and blooms: bleached coral is welcome (a domain died, their space came back); living coral or a
        // Breathbloom, the domains' own life, makes them recoil. Neither has an exchange rate: no gift either way.
        if (!first.isEmpty() && (stack.is(WELCOME) || stack.is(RECOIL))) {
            boolean heardHere = heart == null || heart.heard(level.getGameTime(), first);
            if (!heardHere) {
                floatOut(level, pos, item);
                return;
            }
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
            if (stack.is(WELCOME)) {
                gesture(first, pos);
                io.github.rowena151.endoverhaul.ModAdvancements.offering(item.getOwner(), stack.copyWithCount(1));
                if (heart != null) heart.pleased(item.getOwner(), level.getGameTime(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringRegard());
                stack.shrink(1);
                if (stack.isEmpty()) item.discard();
                else {
                    item.setItem(stack.copy());
                    floatOut(level, pos, item);
                }
                if (heart != null) heart.welcomed(level.getGameTime());
                level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.3, c.z, 6, 0.3, 0.2, 0.3, 0.02);
                level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.3, c.z, 12, 0.5, 0.3, 0.5, 0.0);
                level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.8F, 1.2F);
                first.stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(c))).ifPresent(TheFirst::speak);
            } else {
                // They recoil: each draws back out of phase, the gift floats back, and the village is cool for a while.
                for (TheFirst f : first) {
                    f.playAction("flicker");
                    Vec3 away = f.position().subtract(c).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                    double x = f.getX() + away.x * 4, z = f.getZ() + away.z * 4;
                    if (!io.github.rowena151.endoverhaul.domain.Domains.isActive(level, x, z)) f.phaseTo(x, f.getY(), z);
                }
                if (heart != null) heart.recoiled(level.getGameTime());
                level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_RECOIL.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                floatOut(level, pos, item);
            }
            return;
        }
        if (!first.isEmpty() && stack.is(ModFirst.ARCHITECTURAL_FRAGMENT.get())) {
            // A fragment of their own stone, given back: no price, the First warmer for a while, a rare trinket. A well
            // takes only so many a day; the rest float back.
            long now = level.getGameTime();
            if (heart != null && (!heart.heard(now, first) || !heart.takeFragment(now))) {
                floatOut(level, pos, item);
                return;
            }
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
            gesture(first, pos);
            io.github.rowena151.endoverhaul.ModAdvancements.offering(item.getOwner(), stack.copyWithCount(1));
            if (heart != null) heart.pleased(item.getOwner(), level.getGameTime(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringRegard());
            take(level, pos, item, stack);
            if (heart != null) heart.fragmentGiven(now);
            Offerings.Response r = Offerings.fragment(level.random.nextDouble(), io.github.rowena151.endoverhaul.config.FirstConfig.fragmentTrinketChance());
            giveOut(level, c, gift(r));
            level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.3, c.z, 4, 0.3, 0.2, 0.3, 0.02);
            level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.6F, 1.1F);
            if (r == Offerings.Response.TRINKET) level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.0F, 0.8F);
            return;
        }
        if (!first.isEmpty() && stack.is(SMALL)) {
            // A small gift: no exchange rate, but the First are warmer for a while, and now and then a mote comes back.
            if (heart != null && !heart.heard(level.getGameTime(), first)) {
                floatOut(level, pos, item);
                return;
            }
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
            gesture(first, pos);
            io.github.rowena151.endoverhaul.ModAdvancements.offering(item.getOwner(), stack.copyWithCount(1));
            if (heart != null) heart.pleased(item.getOwner(), level.getGameTime(), io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringRegard());
            take(level, pos, item, stack);
            if (heart != null) heart.smallGift(level.getGameTime());
            Offerings.Response r = Offerings.small(level.random.nextDouble(), io.github.rowena151.endoverhaul.config.FirstConfig.smallGiftMoteChance());
            giveOut(level, c, gift(r));
            level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.3, c.z, 4, 0.3, 0.2, 0.3, 0.02);
            level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
            return;
        }
        boolean scale = stack.is(ModItems.DRAGON_SCALE.get());
        // A well buries only so many Dragon Scales a day; the rest float back for tomorrow.
        if (scale && !first.isEmpty() && heart != null && heart.heard(level.getGameTime(), first) && !heart.takeScale(level.getGameTime())) {
            floatOut(level, pos, item);
            return;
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
        // A well drinks only so many Hoard Crystals and Shelf Crystal Clusters a day (both can be made from XP: steeped
        // End Stone, buds grown in a fed Drift field); the rest float back for tomorrow. Bottles o' Enchanting have
        // their own cooldown (first.bottleCooldownTicks); this closes the same loop for the crystals.
        boolean cluster = stack.is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get().asItem());
        if ((hoard || cluster) && !first.isEmpty() && heart != null && heart.heard(level.getGameTime(), first)
                && !(hoard ? heart.takeHoard(level.getGameTime()) : heart.takeCluster(level.getGameTime()))) {
            floatOut(level, pos, item);
            return;
        }
        double g = generosityFor(level, heart, item);
        // With a Wellkeeper, offerings count only while it is at the well, and never while the well mourns one.
        boolean heard = !first.isEmpty() && (heart == null || heart.heard(level.getGameTime(), first));
        Offerings.Response r = Offerings.respond(id, level.random.nextDouble(), level.random.nextDouble(), g, heard,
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
                giveOut(level, centre, gift);
                io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.shine(level, pos);
                level.sendParticles(ParticleTypes.SCULK_SOUL, centre.x, centre.y + 0.3, centre.z, 10, 0.3, 0.2, 0.3, 0.02);
                level.playSound(null, pos, gift.isEmpty() ? SoundEvents.SCULK_CLICKING : SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.0F, 0.8F);
                level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
                first.stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(centre))).ifPresent(f -> {
                    f.getLookControl().setLookAt(centre);
                    f.speak();
                });
            }
        }
    }

    /**
     * How kind the First at a well are to this offering: the hour and moon, the well's drains, mood and motes, an Elder,
     * small gifts, horns, note blocks and a jukebox lately heard, an Aberrant laid to rest, a vigil being held, how they
     * regard the player who threw it ({@link Regard}), and a First Trinket that player carries. Unclamped ({@link Offerings#respond} clamps).
     */
    public static double generosityFor(ServerLevel level, @javax.annotation.Nullable io.github.rowena151.endoverhaul.block.WellHeartBlockEntity heart, ItemEntity item) {
        return generosity(level) - (heart == null ? 0 : heart.drains() * EndOverhaulConfig.wellDrainGenerosity())
                + (heart == null ? 0 : heart.mood(level.getGameTime()))
                + (heart == null ? 0 : heart.moteGenerosity(level.getGameTime()))
                + (heart != null && heart.hasElder(level) ? EndOverhaulConfig.elderGenerosity() : 0) // an Elder: one step kinder
                + (heart == null ? 0 : heart.tableGenerosity(level.getGameTime())) // small gifts, horns, notes, a jukebox, an Aberrant laid to rest
                + (heart == null ? 0 : Offerings.ageGenerosity(heart.age(level), io.github.rowena151.endoverhaul.config.WellAgeConfig.oldGenerosity())) // an old well
                + (heart != null && FirstDays.phase(level, heart.getBlockPos()) == FirstDay.Phase.VIGIL ? io.github.rowena151.endoverhaul.config.FirstDaysConfig.vigilGenerosity() : 0)
                + (heart != null && item.getOwner() instanceof net.minecraft.world.entity.player.Player by // how they hold the one who threw it
                        ? io.github.rowena151.endoverhaul.config.FirstDaysConfig.generosity(heart.regard(by.getUUID(), level.getGameTime())) : 0)
                + (item.getOwner() instanceof net.minecraft.world.entity.player.Player thrower && carriesTrinket(thrower) ? EndOverhaulConfig.trinketGenerosity() : 0);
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

    /**
     * How kind the First are now, in [-1, 1]: kinder at night and under a full moon (the Overworld's sky; the End has
     * none of its own). Horns, music, gifts and a drained well are the well's own terms ({@link #generosityFor}).
     */
    public static double generosity(ServerLevel level) {
        ServerLevel ow = level.getServer().overworld();
        long t = ow.getDayTime() % 24000L;
        double g = (t >= 13000 && t < 23000) ? EndOverhaulConfig.firstNightGenerosity() : 0;
        g += (ow.getMoonBrightness() - 0.5) * 2 * EndOverhaulConfig.firstMoonGenerosity();
        return Math.max(-1, Math.min(1, g));
    }

    /** A First Trinket anywhere in a player's inventory: the First are kinder to their offerings (a keepsake of a rite they shared). */
    public static boolean carriesTrinket(net.minecraft.world.entity.player.Player p) {
        return p.getInventory().hasAnyMatching(s -> s.is(ModFirst.FIRST_TRINKET.get()));
    }

    /** One of the stack is taken; the rest floats back. */
    private static void take(ServerLevel level, BlockPos pos, ItemEntity item, ItemStack stack) {
        stack.shrink(1);
        if (stack.isEmpty()) item.discard();
        else {
            item.setItem(stack.copy());
            floatOut(level, pos, item);
        }
    }

    /** The well's answer rises out of it (nothing for an empty stack), never to be offered again. */
    private static void giveOut(ServerLevel level, Vec3 centre, ItemStack gift) {
        if (gift.isEmpty()) return;
        ItemEntity out = new ItemEntity(level, centre.x, centre.y + 0.4, centre.z, gift);
        answered(out);
        out.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.1, 0.35, (level.random.nextDouble() - 0.5) * 0.1);
        out.hasImpulse = true;
        level.addFreshEntity(out);
    }

    public static void answered(ItemEntity item) {
        item.getPersistentData().putInt(ANSWERED, item.getItem().getCount());
    }

    public static boolean isAnswered(ItemEntity item) {
        return item.getPersistentData().contains(ANSWERED) && item.getItem().getCount() <= item.getPersistentData().getInt(ANSWERED);
    }

    /** Up and out over the rim. */
    private static void floatOut(ServerLevel level, BlockPos pos, ItemEntity item) {
        boolean first = !isAnswered(item); // the splash once per answer, not at every re-launch of a stuck item
        answered(item);
        if (item.getDeltaMovement().y > 0.05) return;
        if (first) level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SURFACE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        Vec3 away = item.position().subtract(Vec3.atBottomCenterOf(pos));
        double h = Math.hypot(away.x, away.z);
        double ax = h < 1e-3 ? level.random.nextDouble() - 0.5 : away.x / h, az = h < 1e-3 ? level.random.nextDouble() - 0.5 : away.z / h;
        item.setDeltaMovement(ax * 0.15, 0.4, az * 0.15);
        item.hasImpulse = true;
    }
}
