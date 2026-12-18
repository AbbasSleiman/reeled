package reeled.item;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import reeled.fishing.FishSpecies;

/** Applies catalog food and stack settings to raw and cooked fish items. */
final class FishItem extends Item {
    private static final int COOKED_HUNGER_BONUS = 3;
    private static final float COOKED_SATURATION_BONUS = 0.4f;

    FishItem(FishSpecies species) {
        this(species.rarity().maxStackSize(), rawFood(species.foodOverride()));
    }

    FishItem(int maxCount, FoodComponent food) {
        super(settingsFor(maxCount, food));
    }

    private static Settings settingsFor(int maxCount, FoodComponent food) {
        Settings settings = new Settings().maxCount(maxCount);
        return food == null ? settings : settings.food(food);
    }

    private static FoodComponent rawFood(FishSpecies.Food food) {
        if (food == null) {
            return null;
        }

        FoodComponent.Builder component = new FoodComponent.Builder()
                .hunger(food.hunger()).saturationModifier(food.saturationModifier());
        if (food.effect() != null) {
            StatusEffect effect = switch (food.effect()) {
                case NIGHT_VISION -> StatusEffects.NIGHT_VISION;
            };
            component.statusEffect(new StatusEffectInstance(effect, food.effectTicks()), 1.0f);
        }
        return component.build();
    }

    /** Cooked fish restore more hunger and keep the raw fish's effects and eating properties. */
    static FoodComponent cookedFood(FoodComponent raw) {
        FoodComponent.Builder cooked = new FoodComponent.Builder()
                .hunger(raw.getHunger() + COOKED_HUNGER_BONUS)
                .saturationModifier(raw.getSaturationModifier() + COOKED_SATURATION_BONUS);
        if (raw.isMeat()) {
            cooked.meat();
        }
        if (raw.isSnack()) {
            cooked.snack();
        }
        if (raw.isAlwaysEdible()) {
            cooked.alwaysEdible();
        }
        for (var effect : raw.getStatusEffects()) {
            cooked.statusEffect(new StatusEffectInstance(effect.getFirst()), effect.getSecond());
        }
        return cooked.build();
    }
}
