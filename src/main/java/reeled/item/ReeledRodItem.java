package reeled.item;

import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import reeled.fishing.RodType;

/** Adds rod properties and a tooltip while keeping vanilla casting, retrieval, and enchantments. */
public final class ReeledRodItem extends FishingRodItem {
    private final RodType type;

    ReeledRodItem(RodType type) {
        super(new Settings().maxDamage(type.durability()));
        this.type = type;
    }

    public static boolean isSupported(ItemStack stack) {
        return stack.isOf(Items.FISHING_ROD) || stack.getItem() instanceof ReeledRodItem;
    }

    public static RodType typeOf(ItemStack stack) {
        return stack.getItem() instanceof ReeledRodItem rod ? rod.type : RodType.BASIC;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (type == RodType.IRON) {
            tooltip.add(Text.translatable(getTranslationKey() + ".bonus", type.staminaReductionPercent())
                    .formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.translatable("item.reeled.rod.habitat_bonus", RodType.HABITAT_BONUS_PERCENT)
                    .formatted(Formatting.GRAY));
            tooltip.add(Text.translatable(getTranslationKey() + ".habitat").formatted(Formatting.GRAY));
        }
    }
}
