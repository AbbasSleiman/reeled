package reeled.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import reeled.Reeled;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.RodType;

/** Registers fish and keeps their raw and cooked forms linked to the same species. */
public final class ReeledItems {
    private static final Map<Item, FishSpecies> FISH_SPECIES = new HashMap<>();
    private static final Map<Item, Item> COOKED_FORMS = new HashMap<>();
    private static final Map<Bait, Item> BAITS = new EnumMap<>(Bait.class);
    private static Item journal;

    private ReeledItems() {}

    public static void register() {
        journal = Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, "fish_journal"), new FishJournalItem(new Item.Settings().maxCount(1)));
        List<Item> equipmentItems = new ArrayList<>();
        List<Item> rodItems = new ArrayList<>();
        for (Bait bait : Bait.values()) {
            Item item = Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, bait.id()), new Item(new Item.Settings()) {
                @Override
                public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
                    tooltip.add(baitBonus(bait).copy().formatted(Formatting.GREEN));
                    tooltip.add(Text.translatable("bait.reeled.eligible_rarities").formatted(Formatting.GRAY));
                }
            });
            BAITS.put(bait, item);
        }
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> BAITS.values().forEach(entries::add));
        BugNets.register(equipmentItems);
        equipmentItems.add(journal);
        for (RodType type : RodType.values()) {
            if (type != RodType.BASIC) {
                rodItems.add(Registry.register(Registries.ITEM, new Identifier(Reeled.MOD_ID, type.id()),
                        new ReeledRodItem(type)));
            }
        }
        for (FishSpecies species : FishCatalog.SPECIES) {
            Identifier itemId = new Identifier(species.id());
            Item raw;
            if (itemId.getNamespace().equals(Reeled.MOD_ID)) {
                raw = Registry.register(Registries.ITEM, itemId, new FishItem(species));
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
                }
                COOKED_FORMS.put(raw, cooked);
                FISH_SPECIES.put(cooked, species);
            }
        }
        // Keep the original tab ID for fish. Sort presentation only, leaving server catch order unchanged.
        Registry.register(Registries.ITEM_GROUP, new Identifier(Reeled.MOD_ID, "reeled"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.reeled"))
                .icon(() -> new ItemStack(Registries.ITEM.get(new Identifier(Reeled.MOD_ID, "minnow"))))
                .entries((context, entries) -> FishCatalog.SPECIES.stream()
                        .sorted(Comparator.comparing(FishSpecies::rarity))
                        .forEach(species -> {
                            Item raw = Registries.ITEM.get(new Identifier(species.id()));
                            entries.add(raw);
                            Item cooked = COOKED_FORMS.get(raw);
                            if (cooked != null) entries.add(cooked);
                        }))
                .build());
        Registry.register(Registries.ITEM_GROUP, new Identifier(Reeled.MOD_ID, "baits"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.reeled.baits"))
                .icon(() -> new ItemStack(worm()))
                .entries((context, entries) -> BAITS.values().forEach(entries::add))
                .build());
        Registry.register(Registries.ITEM_GROUP, new Identifier(Reeled.MOD_ID, "fishing_rods"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.reeled.rods"))
                .icon(() -> new ItemStack(Registries.ITEM.get(new Identifier(Reeled.MOD_ID, "iron_fishing_rod"))))
                .entries((context, entries) -> {
                    // The vanilla rod is Reeled's basic rod; keep it beside the custom upgrades.
                    entries.add(Items.FISHING_ROD);
                    rodItems.forEach(entries::add);
                })
                .build());
        Registry.register(Registries.ITEM_GROUP, new Identifier(Reeled.MOD_ID, "equipment"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.reeled.equipment"))
                .icon(() -> new ItemStack(journal))
                .entries((context, entries) -> equipmentItems.forEach(entries::add))
                .build());
    }

    public static Item worm() {
        return bait(Bait.WORM);
    }

    public static Text baitBonus(Bait bait) {
        return Text.translatable("bait.reeled.catch_weight", bait.rarityBonusPercent());
    }

    public static Item bait(Bait type) {
        return BAITS.get(type);
    }

    public static Bait baitType(ItemStack stack) {
        for (var entry : BAITS.entrySet()) {
            if (stack.isOf(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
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
