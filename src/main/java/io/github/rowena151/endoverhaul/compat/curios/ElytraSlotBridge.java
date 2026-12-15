package io.github.rowena151.endoverhaul.compat.curios;

import com.illusivesoulworks.elytraslot.ElytraSlotCommonMod;
import com.illusivesoulworks.elytraslot.client.ElytraRenderResult;
import com.illusivesoulworks.elytraslot.common.IElytraProvider;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Elytra Slot (illusivesoulworks, on Curios) flies only the elytras its providers match, and its list of providers has no
 * public way in, so the Dragonwing's is added by reflection. That must happen before capabilities register (the mod
 * constructor). If Elytra Slot changes shape the Dragonwing simply stays out of the back slot.
 */
public final class ElytraSlotBridge {
    private ElytraSlotBridge() {}

    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "textures/entity/dragonwing_elytra.png");

    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            Field f = ElytraSlotCommonMod.class.getDeclaredField("PROVIDERS");
            f.setAccessible(true);
            ((List<IElytraProvider>) f.get(null)).add(new IElytraProvider() {
                @Override
                public boolean matches(ItemStack stack) {
                    return stack.getItem() instanceof DragonwingElytraItem;
                }

                @Override
                public ElytraRenderResult getRender(ItemStack stack) {
                    return new ElytraRenderResult(COLOR, TEXTURE, stack.isEnchanted(), stack, false);
                }
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            EndOverhaul.LOGGER.warn("Elytra Slot changed shape; the Dragonwing Elytra stays out of its back slot", e);
        }
    }
}
