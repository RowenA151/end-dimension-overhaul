package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * What a Brewer or an Ingestor makes of what somebody beside it has in their hand: its eyes, its neck and its body follow the
 * thing as it is moved about; it wants it, doubts it, is afraid of it; and after a while it has other things to do. For show
 * only. The lean itself is {@code client/EndBrewerRenderer}'s, by {@link EndBrewer#heed()}.
 */
public final class HeldWatch extends Goal {
    /** What a thing in a hand is to it. */
    public enum Thing { NOTHING, WANTED, DULL, BOTTLE, BLADE, CAGE, CLUMP, POWDER, HAND, WORK }

    /** How it holds itself about it ({@link EndBrewer#heed()}). */
    public static final int FREE = 0, DRAWN = 1, WARY = 2, OFFERS = 3;

    private record Act(String clip, int ticks) {}

    private static final Act SNIFF = new Act("beg_sniff", 56), REACH = new Act("want_reach", 58), NO_MORE = new Act("want_no_more", 62), OFF = new Act("sniff_off", 54), PEER = new Act("peer_bottle", 68),
            SHRINK = new Act("shrink_blade", 50), DOUBT = new Act("cage_doubt", 62), PROUD = new Act("clump_proud", 62), SNEEZE = new Act("powder_sneeze", 52), OFFER = new Act("offer_clump", 56), GLANCE = new Act("work_glance", 44),
            LOW = new Act("reach_low", 78), GAPE = new Act("gape", 64), NOSE = new Act("nose_off", 56), HUNCH = new Act("hunch", 66), BRIM = new Act("brim", 66);

    /** Every clip of these that has no row of its own. */
    public static final List<String> CLIPS = List.of("want_reach", "want_no_more", "sniff_off", "peer_bottle", "shrink_blade", "cage_doubt", "clump_proud", "powder_sneeze", "work_glance"),
            BIG_CLIPS = List.of("reach_low", "nose_off", "hunch", "brim");

    private final EndBrewer me;
    private final boolean big;
    @Nullable private Player who;
    private Thing thing = Thing.NOTHING;
    /** The last thing it judged, and what it found, so that a hand held still is judged once. */
    private ItemStack judged = ItemStack.EMPTY;
    private int judgedState = -1, judgedAt;
    private Thing found = Thing.NOTHING;
    /** What it has had enough of, and until when. */
    @Nullable private Thing stale;
    private ItemStack staleItem = ItemStack.EMPTY;
    private int staleUntil;
    @Nullable private Act act;
    private int t, acted, next, acts;
    private boolean done;

    HeldWatch(EndBrewer me) {
        this.me = me;
        big = me instanceof Ingestor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** What it is at, or {@link Thing#NOTHING}. For tests and films. */
    public static Thing at(EndBrewer b) {
        for (var g : b.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof HeldWatch w) return w.thing;
        return Thing.NOTHING;
    }

    /** The clip it is playing about it, or null. */
    @Nullable
    public static String clip(EndBrewer b) {
        for (var g : b.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof HeldWatch w && w.act != null) return w.act.clip;
        return null;
    }

    /** It has never seen any of it before. For tests and films. */
    public static void fresh(EndBrewer b) {
        for (var g : b.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof HeldWatch w) {
            w.stale = null;
            w.done = true;
        }
    }

    private double reach() {
        return big ? 7 : me.feral() ? 14 : 5;
    }

    private boolean free() {
        return MobLifeConfig.anticRate() > 0 && me.isAlive() && !me.isNoAi() && !me.overfull() && me.change() == EndBrewer.STEADY && !me.isCalled() && me.hurtTime == 0 && me.getPose() != io.github.rowena151.endoverhaul.alive.Mind.DOZING && me.getTarget() == null && !me.isVehicle() && me.onGround()
                && !me.show().busy() && !me.catching() && !(me instanceof Ingestor i && !i.idleHands()) && Antics.at(me) == null && !io.github.rowena151.endoverhaul.alive.Encounters.busy(me);
    }

    @Override
    public boolean canUse() {
        if ((me.tickCount + me.getId()) % 4 > 1) return false;
        Player p = me.level().getNearestPlayer(me.getX(), me.getY(), me.getZ(), reach(), q -> !q.isSpectator() && !q.isInvisible() && q.isAlive());
        if (p == null || !free()) return false;
        Thing what = what(p);
        if (what == Thing.NOTHING || tired(what, p) || !me.hasLineOfSight(p)) return false;
        who = p;
        thing = what;
        return true;
    }

    private boolean tired(Thing what, Player p) {
        return stale == what && me.tickCount < staleUntil && (what == Thing.HAND || what == Thing.WORK || ItemStack.isSameItem(staleItem, held(p)));
    }

    private static ItemStack held(Player p) {
        return p.getMainHandItem().isEmpty() ? p.getOffhandItem() : p.getMainHandItem();
    }

    /** What {@code p} has for it. */
    private Thing what(Player p) {
        ItemStack s = held(p);
        double far = me.distanceTo(p);
        if (s.isEmpty()) {
            if (me.state() == EndBrewer.READY && !me.feral() && !big) return far < 3.6 ? Thing.HAND : Thing.NOTHING;
            return me.state() == EndBrewer.BREWING && !big && far < 3 ? Thing.WORK : Thing.NOTHING;
        }
        if (judgedState != me.state() || me.tickCount - judgedAt > 100 || !ItemStack.isSameItemSameComponents(judged, s)) {
            judged = s.copy();
            judgedState = me.state();
            judgedAt = me.tickCount;
            found = judge(s);
        }
        if (found == Thing.NOTHING && me.state() == EndBrewer.BREWING && !big && far < 3) return Thing.WORK;
        // a wild one lets nobody this near: from farther off it has eyes for a blade, and for the fruit
        if (me.feral() && !big && found != Thing.BLADE && !s.is(Items.CHORUS_FRUIT)) return Thing.NOTHING;
        return found;
    }

    private Thing judge(ItemStack s) {
        if (s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.getItem() instanceof TridentItem || s.getItem() instanceof MaceItem) return Thing.BLADE;
        if (me instanceof Ingestor i) {
            if (s.is(Items.GLASS_BOTTLE)) return i.stock() > 0 && !Cultures.solid(i.seed()) ? Thing.BOTTLE : Thing.NOTHING;
            ItemStack culture = Cultures.of(me.level(), s);
            if (!culture.isEmpty()) return ItemStack.isSameItemSameComponents(culture, i.seed()) ? Thing.NOTHING : Thing.WANTED;
            return dull(s) ? Thing.DULL : Thing.NOTHING;
        }
        if (me.feral()) return s.is(Items.CHORUS_FRUIT) ? Thing.WANTED : Thing.NOTHING;
        if (s.is(ModBrewer.BREWER_CAGE_ITEM.get())) return Thing.CAGE;
        if (s.is(ModBrewer.POTION_CLUMP.get())) return Thing.CLUMP;
        if (s.is(Items.GLASS_BOTTLE)) return Thing.BOTTLE;
        if (s.is(Tags.Items.GUNPOWDERS) && me.state() != EndBrewer.IDLE) return Thing.POWDER;
        if (me.state() == EndBrewer.BREWING) return Thing.WORK;
        if (me.state() == EndBrewer.READY) return dull(s) ? Thing.DULL : Thing.NOTHING;
        if (me.isBaby()) return dull(s) || s.is(ModBrewer.BUD_FOOD) ? Thing.WANTED : Thing.NOTHING; // it may not have it; it does not know that
        if (s.is(ModMaterials.BREATH_GEL.get()) || s.is(ModBrewer.BUD_FOOD) && me.mayBud() || EndBrewer.brew(me.level(), Cultures.real(s)).isPresent()) return Thing.WANTED;
        return dull(s) ? Thing.DULL : Thing.NOTHING;
    }

    /** Something that smells of something, but is no use to it. */
    private static boolean dull(ItemStack s) {
        return s.has(DataComponents.POTION_CONTENTS) || s.has(DataComponents.FOOD) || s.is(ModBrewer.BUD_FOOD);
    }

    @Override
    public boolean canContinueToUse() {
        return !done && who != null && who.isAlive() && who.level() == me.level() && !who.isSpectator() && me.distanceTo(who) < reach() + 1.5 && free();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        me.getNavigation().stop();
        begin(thing);
        next = 4 + me.getRandom().nextInt(8); // a roomful does not start as one
    }

    private void begin(Thing what) {
        thing = what;
        t = acts = 0;
        next = 4;
        act = null;
        done = false;
        me.heed(switch (what) {
            case WANTED, CLUMP, BOTTLE -> DRAWN;
            case BLADE -> WARY;
            case HAND -> OFFERS;
            default -> FREE;
        });
    }

    @Override
    public void stop() {
        me.heed(FREE);
        act = null;
        thing = Thing.NOTHING;
        who = null;
    }

    /** Enough of this. */
    private void enough(int ticks) {
        stale = thing;
        staleItem = who == null ? ItemStack.EMPTY : held(who).copy();
        staleUntil = me.tickCount + ticks;
        done = true;
    }

    @Override
    public void tick() {
        if (who == null) return;
        t++;
        look();
        if (act != null) {
            BrewNoises.tick(me, act.clip, acted++);
            if (act == SNEEZE && acted == 32 && me.level() instanceof net.minecraft.server.level.ServerLevel sl) me.show().splash(sl, me.getEyePosition().add(me.getLookAngle().scale(0.4)), 8, 0.08);
            if (acted < act.ticks) return;
            act = null;
            next = t + 14 + me.getRandom().nextInt(26);
            if (acts < 0) {
                enough(900);
                return;
            }
        }
        if (t % 4 == 0) {
            Thing now = what(who);
            if (now != thing) { // something else in the hand, or nothing any more
                if (now == Thing.NOTHING || tired(now, who)) done = true;
                else begin(now);
                return;
            }
        }
        if (thing == Thing.BLADE && who.swinging && t > 20 && next - t > 6) next = t; // it moved!
        if (t < next) return;
        acts++;
        switch (thing) {
            case WANTED -> {
                if (t > 340 && !me.feral()) last(big ? NOSE : NO_MORE);
                else if (big) play(acts % 2 == 1 ? LOW : GAPE);
                else if (me.feral()) next = t + 60;
                else play(acts % 2 == 1 ? SNIFF : REACH);
            }
            case DULL -> last(big ? NOSE : OFF);
            case BOTTLE -> {
                if (acts == 1) play(big ? BRIM : PEER);
                else if (t > 160) enough(900);
            }
            case BLADE -> {
                if (acts > 3) enough(big || !me.feral() ? 800 : 300); // nothing has come of it: it gets used to that
                else play(big ? HUNCH : SHRINK);
                next += 40;
            }
            case CAGE -> last(DOUBT);
            case CLUMP -> last(PROUD);
            case POWDER -> last(SNEEZE);
            case WORK -> last(GLANCE);
            case HAND -> {
                if (acts == 1 || t > 200 && t < 300) play(OFFER);
                else if (t > 420) enough(700);
                else next = t + 30;
            }
            default -> done = true;
        }
    }

    private void play(Act a) {
        act = a;
        acted = 0;
        Antics.play(me, a.clip, a.ticks);
    }

    /** With this it has seen what there is to see. */
    private void last(Act a) {
        play(a);
        acts = -1;
    }

    /** Its eyes on the thing where it is held, and its body after them, a little late and only as far as it must. */
    private void look() {
        Vec3 at = hand(who);
        me.getLookControl().setLookAt(at.x, at.y, at.z, 22, 40);
        float yaw = (float) (Mth.atan2(who.getZ() - me.getZ(), who.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90, off = Mth.wrapDegrees(yaw - me.yBodyRot);
        if (Math.abs(off) > (big ? 6 : 14) || act != null) {
            me.setYRot(Mth.approachDegrees(me.yBodyRot, yaw, Math.min(big ? 2.5F : 7, Math.abs(off) * 0.25F)));
            me.yBodyRot = me.getYRot();
        }
    }

    /** About where {@code p} holds what is in their hand. */
    private static Vec3 hand(Player p) {
        Vec3 way = p.getLookAngle(), side = new Vec3(-way.z, 0, way.x).normalize().scale(p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 0.35 : -0.35);
        return p.getEyePosition().add(way.scale(0.7)).add(side).add(0, -0.35, 0);
    }
}
