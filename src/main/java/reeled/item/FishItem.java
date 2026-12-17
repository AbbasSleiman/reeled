package reeled.item;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import reeled.fishing.FishSpecies;

/** Applies catalog food and stack settings to Reeled's registered fish items. */
final class FishItem extends Item {
    FishItem(FishSpecies species) {
        super(settingsFor(species));
    }

    private static Settings settingsFor(FishSpecies species) {
        Settings settings = new Settings().maxCount(species.rarity().maxStackSize());
        FishSpecies.Food food = species.foodOverride();
        if (food != null) {
            FoodComponent.Builder component = new FoodComponent.Builder()
                    .hunger(food.hunger()).saturationModifier(food.saturationModifier());
            if (food.waterBreathingTicks() > 0) {
                component.statusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING,
                        food.waterBreathingTicks()), 1.0f);
            }
            settings.food(component.build());
        }
        return settings;
    }
}
