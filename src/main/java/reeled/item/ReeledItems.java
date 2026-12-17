package reeled.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;

/** Registers Reeled's items and links every catchable species to its existing or new item. */
public final class ReeledItems {
    private static final Map<Item, FishSpecies> FISH_SPECIES = new HashMap<>();
    private static Item worm;

    private ReeledItems() {}

    public static void register() {
        worm = Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, "worm"), new Item(new Item.Settings()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> entries.add(worm));
        List<Item> tabItems = new ArrayList<>();
        tabItems.add(worm);
        for (FishSpecies species : FishCatalog.SPECIES) {
            Identifier itemId = new Identifier(species.id());
            Item item;
            if (itemId.getNamespace().equals(Reeled.MOD_ID)) {
                item = Registry.register(Registries.ITEM, itemId, new FishItem(species));
                tabItems.add(item);
            } else {
                item = Registries.ITEM.getOrEmpty(itemId).orElseThrow(() ->
                        new IllegalStateException("Missing fish item " + itemId));
            }
            FISH_SPECIES.put(item, species);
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

    /** Returns the catalog entry for fish items, including vanilla fish that carry no catch data. */
    public static FishSpecies speciesOf(Item item) {
        return FISH_SPECIES.get(item);
    }

    /** Stores the measurements the server rolled when this fish bit. */
    public static ItemStack createCatch(FishSpecies species, FishSpecies.Measurements measurements) {
        Item item = Registries.ITEM.get(new Identifier(species.id()));
        return FishStacks.createCatch(item, measurements);
    }
}
