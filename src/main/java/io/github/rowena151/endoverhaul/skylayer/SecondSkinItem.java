package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.EffectCures;

/**
 * A Second Skin (docs/22, the Moult): used, you slip out of your own skin as a dragon does. It stands where you stood
 * ({@link EmptySkin}) and those hunting you go for it; the fire on you and every harmful effect milk would cure stay with it.
 */
public class SecondSkinItem extends Item {
    public SecondSkinItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (slip(server, player) == null) return InteractionResultHolder.fail(stack);
            player.awardStat(Stats.ITEM_USED.get(this));
            player.getCooldowns().addCooldown(this, SkyMoultConfig.huskCooldown());
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Leaves {@code player}'s skin where they stand, with what harms them and those who hunt them. Null if it could not be left. Public for tests. */
    @javax.annotation.Nullable
    public static EmptySkin slip(ServerLevel level, Player player) {
        EmptySkin skin = ModMoult.EMPTY_SKIN.get().create(level);
        if (skin == null) return null;
        skin.leftBy(player);
        if (!level.addFreshEntity(skin)) return null;
        List<MobEffectInstance> harm = new ArrayList<>(player.getActiveEffects());
        for (MobEffectInstance e : harm)
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && e.getCures().contains(EffectCures.MILK)) player.removeEffect(e.getEffect());
        player.clearFire();
        if (EmptySkin.turnHunters(level, player, skin) > 0 && player instanceof ServerPlayer sp) ModAdvancements.moment(sp, Moment.SKIN_LEFT);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SECOND_SKIN_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return skin;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(TooltipBlockItem.line(this));
    }
}
