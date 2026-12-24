package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * A Well Heart's age (w5 ticket C): "An old well" or "A failing well", one line, nothing for a common well. The server
 * works it out (the lattice is the server's); clients only read the line.
 */
enum WellAgeJade implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor a) {
        if (a.getBlockEntity() instanceof WellHeartBlockEntity be && a.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) {
            FirstWellSites.Age age = be.age(sl);
            if (age != FirstWellSites.Age.COMMON) data.putString("Age", age.name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    @Override
    public void appendTooltip(ITooltip t, BlockAccessor a, IPluginConfig config) {
        CompoundTag d = a.getServerData();
        if (d.contains("Age")) JadeText.add(t, Component.translatable("jade.endoverhaul.well_age." + d.getString("Age")).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return EndOverhaul.id("well_age");
    }
}
