package reeled.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;
import reeled.fishing.RodType;

/** Registers fish and keeps their raw and cooked forms linked to the same species. */
public final class ReeledItems {
    private static final Map<Item, FishSpecies> FISH_SPECIES = new HashMap<>();
    private static final Map<Item, Item> COOKED_FORMS = new HashMap<>();
    private static Item worm;
    private static Item journal;

    private ReeledItems() {}

    public static void register() {
        worm = Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, "worm"), new Item(new Item.Settings()));
        journal = Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, "fish_journal"), new FishJournalItem(new Item.Settings().maxCount(1)));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> entries.add(worm));
        List<Item> tabItems = new ArrayList<>();
        tabItems.add(worm);
        tabItems.add(journal);
        tabItems.add(Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, "iron_stick"),
                new Item(new Item.Settings())));
        for (RodType type : RodType.values()) {
            if (type != RodType.BASIC) {
                tabItems.add(Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, type.id()),
                        new ReeledRodItem(type)));
            }
        }
        for (FishSpecies species : FishCatalog.SPECIES) {
            Identifier itemId = new Identifier(species.id());
            Item raw;
            if (itemId.getNamespace().equals(Reeled.MOD_ID)) {
                raw = Registry.register(Registries.ITEM, itemId, new FishItem(species));
                tabItems.add(raw);
            } else {
                raw = Registries.ITEM.getOrEmpty(itemId).orElseThrow(() ->
                        new IllegalStateException("Missing fish item " + itemId));
            }
            FISH_SPECIES.put(raw, species);

            FoodComponent rawFood = raw.getFoodComponent();
            if (species.canCook() && rawFood != null) {
                Item cooked = Items.COOKED_COD;
                if (raw != Items.COD) {
                    Identifier cookedId = new Identifier(Reeled.MOD_ID, "cooked_" + itemId.getPath());
                    cooked = Registry.register(Registries.ITEM, cookedId,
                            new FishItem(species.rarity().maxStackSize(), FishItem.cookedFood(rawFood)));
                    tabItems.add(cooked);
                }
                COOKED_FORMS.put(raw, cooked);
                FISH_SPECIES.put(cooked, species);
            }
        }
        Registry.register(Registries.ITEM_GROUP, new Identifier(Reeled.MOD_ID, "reeled"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.reeled"))
                .icon(() -> new ItemStack(Registries.ITEM.get(new Identifier(Reeled.MOD_ID, "minnow"))))
                .entries((context, entries) -> tabItems.forEach(entries::add))
                .build());
    }

    public static Item worm() {
        return worm;
    }

    public static Item journal() { return journal; }

    /** Returns the catalog entry for both raw and cooked fish. */
    public static FishSpecies speciesOf(Item item) {
        return FISH_SPECIES.get(item);
    }

    static boolean isCookedForm(ItemStack input, ItemStack result) {
        Item cooked = COOKED_FORMS.get(input.getItem());
        return cooked != null && result.isOf(cooked) && result.getCount() == 1;
    }

    /** Stores the measurements the server rolled when this fish bit. */
    public static ItemStack createCatch(FishSpecies species, FishSpecies.Measurements measurements) {
        Item item = Registries.ITEM.get(new Identifier(species.id()));
        return FishStacks.createCatch(item, measurements);
    }
}
