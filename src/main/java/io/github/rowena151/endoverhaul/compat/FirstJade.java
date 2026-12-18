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
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade names a First's role (the role is synced, so no server data). Loaded by Jade only when it is installed. */
@WailaPlugin
public class FirstJade implements IWailaPlugin {
    private static final ResourceLocation ROLE = EndOverhaul.id("first_role");

    @Override
    public void registerClient(IWailaClientRegistration r) {
        r.registerEntityComponent(RoleInfo.INSTANCE, TheFirst.class);
    }

    enum RoleInfo implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip t, EntityAccessor a, IPluginConfig config) {
            if (a.getEntity() instanceof TheFirst p && p.pilgrim()) {
                t.add(Component.translatable("jade.endoverhaul.first.pilgrim").withStyle(ChatFormatting.DARK_AQUA));
                return;
            }
            if (!(a.getEntity() instanceof TheFirst f) || f.role() == FirstRole.NONE) return;
            t.add(Component.translatable("jade.endoverhaul.first." + f.role().id()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public ResourceLocation getUid() {
            return ROLE;
        }
    }
}
