package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade names a First's role (the role is synced, so no server data), and on a Wellkeeper what its well asks of the player
 * looking (w6 ticket B): "Asks for 4 more Vaulter Husks" or "Answered today" (server data: the ask is the server's), and
 * how the well's First hold that player: "Knows you", "Trusts you", "Turns from you".
 * Loaded by Jade only when it is installed.
 */
@WailaPlugin
public class FirstJade implements IWailaPlugin {
    private static final ResourceLocation ROLE = EndOverhaul.id("first_role"), ASK = EndOverhaul.id("well_ask"), REGARD = EndOverhaul.id("first_regard");

    @Override
    public void register(IWailaCommonRegistration r) {
        r.registerEntityDataProvider(AskInfo.INSTANCE, TheFirst.class);
        r.registerEntityDataProvider(RegardInfo.INSTANCE, TheFirst.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration r) {
        r.registerEntityComponent(RoleInfo.INSTANCE, TheFirst.class);
        r.registerEntityComponent(AskInfo.INSTANCE, TheFirst.class);
        r.registerEntityComponent(RegardInfo.INSTANCE, TheFirst.class);
    }

    /** How the First of this one's well hold the player looking (nothing for a stranger). */
    enum RegardInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(net.minecraft.nbt.CompoundTag data, EntityAccessor a) {
            if (!(a.getEntity() instanceof TheFirst f) || a.getPlayer() == null || f.level().isClientSide || f.heart() == null) return;
            var tier = f.heart().regard(a.getPlayer().getUUID(), f.level().getGameTime());
            if (tier != io.github.rowena151.endoverhaul.first.Regard.Tier.STRANGER) data.putString("Regard", tier.id());
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            String id = a.getServerData().getString("Regard");
            if (!id.isEmpty()) JadeText.add(t, Component.translatable("jade.endoverhaul.first.regard." + id).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return REGARD;
        }
    }

    /** What the Wellkeeper's well asks of the player looking: how many more of what, answered, or none from them today. */
    enum AskInfo implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(net.minecraft.nbt.CompoundTag data, EntityAccessor a) {
            if (!(a.getEntity() instanceof TheFirst f) || f.role() != FirstRole.WELLKEEPER || !(f.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
            var heart = f.heart();
            if (heart == null || !f.getUUID().equals(heart.keeper())) return;
            long now = sl.getGameTime();
            var t = io.github.rowena151.endoverhaul.first.WellAskOffer.today(sl, heart, now);
            if (t == null || a.getPlayer() == null) return;
            var id = a.getPlayer().getUUID();
            heart.askDay(t.day());
            data.putString("AskItem", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(t.item()).toString());
            if (heart.askAnswered(id)) data.putBoolean("AskAnswered", true);
            else if (io.github.rowena151.endoverhaul.first.WellAskOffer.spent(a.getPlayer(), now)) data.putBoolean("AskSpent", true);
            else data.putInt("AskLeft", t.count() - heart.askGiven(id));
        }

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            var d = a.getServerData();
            if (!d.contains("AskItem")) return;
            if (d.getBoolean("AskAnswered")) JadeText.add(t, Component.translatable("jade.endoverhaul.well_ask.answered").withStyle(ChatFormatting.GRAY));
            else if (d.getBoolean("AskSpent")) JadeText.add(t, Component.translatable("jade.endoverhaul.well_ask.spent").withStyle(ChatFormatting.GRAY));
            else {
                var rl = ResourceLocation.tryParse(d.getString("AskItem"));
                if (rl == null) return;
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
                JadeText.add(t, Component.translatable("jade.endoverhaul.well_ask.asks", d.getInt("AskLeft"), item.getDescription()).withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ASK;
        }
    }

    enum RoleInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof TheFirst p && p.pilgrim()) {
                JadeText.add(t, Component.translatable("jade.endoverhaul.first.pilgrim").withStyle(ChatFormatting.DARK_AQUA));
                return;
            }
            if (!(a.getEntity() instanceof TheFirst f) || f.role() == FirstRole.NONE) return;
            JadeText.add(t, Component.translatable("jade.endoverhaul.first." + f.role().id()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public ResourceLocation getUid() {
            return ROLE;
        }
    }
}
