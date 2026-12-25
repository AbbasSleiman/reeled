package reeled.client.model;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fish.FishCatalog;
import reeled.fish.FishSpecies.Bait;
import reeled.rod.RodType;
import reeled.artifact.Artifact;

/** Maps stable item model identifiers to the family folders on each client resource reload. */
public final class ItemResourceModels {
    private ItemResourceModels() {}

    public static void register() {
        Map<Identifier, Identifier> models = new HashMap<>();
        for (var fish : FishCatalog.SPECIES) {
            Identifier id = new Identifier(fish.id());
            if (!id.getNamespace().equals(Reeled.MOD_ID)) continue;
            add(models, id.getPath(), fish.foodOverride() == null ? "fish/special" : "fish/raw");
            if (fish.canCook()) add(models, "cooked_" + id.getPath(), "fish/cooked");
        }
        for (Bait bait : Bait.values()) add(models, bait.id(), "bait");
        for (var artifact : reeled.artifact.Artifact.values()) add(models, artifact.id(), "artifacts");
        for (RodType rod : RodType.values()) {
            if (rod == RodType.BASIC) continue;
            add(models, rod.id(), "rods");
            add(models, rod.id() + "_cast", "rods");
        }
        add(models, "fish_journal", "journal");
        ModelLoadingPlugin.register(plugin -> plugin.resolveModel().register(context -> {
            Identifier target = models.get(context.id());
            return target == null ? null : context.getOrLoadModel(target);
        }));
    }

    private static void add(Map<Identifier, Identifier> models, String item, String family) {
        models.put(new Identifier(Reeled.MOD_ID, "item/" + item),
                new Identifier(Reeled.MOD_ID, "item/" + family + "/" + item));
    }
}
