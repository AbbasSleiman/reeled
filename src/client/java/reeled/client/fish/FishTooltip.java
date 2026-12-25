package reeled.client.fish;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.item.TooltipData;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.FoodComponent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import reeled.Reeled;
import reeled.fish.FishSpecies;
import reeled.fish.FishSpecies.Measurements;
import reeled.fish.FishSpecies.Rarity;
import reeled.client.ui.FishRarityColors;
import reeled.client.ui.RarityGlints;
import reeled.client.ui.ReeledTheme;

/** Renders a compact catch summary, optional details, and the frame for its rarity. */
public final class FishTooltip implements TooltipComponent {
    private static final int SECTION_GAP = 3;
    private static final int PANEL_PADDING = 3;
    private static final Identifier EPIC_CORNERS = new Identifier(Reeled.MOD_ID, "textures/gui/tooltip/epic_corners.png");
    private static final int CORNER_SIZE = 8;
    private static final int ATLAS_SIZE = 2 * CORNER_SIZE;
    private static final long SHIMMER_MILLIS = 2400L;

    private final List<TooltipComponent> lines;
    private final int accent;
    private final Rarity rarity;
    private final boolean customCorners;

    public record Data(FishSpecies species, List<Measurements> measurements, FoodComponent food) implements TooltipData {}

    public static void register() {
        TooltipComponentCallback.EVENT.register(data -> data instanceof Data fish ? new FishTooltip(fish) : null);
    }

    private FishTooltip(Data data) {
        FishSpecies species = data.species();
        accent = FishRarityColors.color(species.rarity());
        rarity = species.rarity();
        customCorners = rarity == Rarity.EPIC && MinecraftClient.getInstance().getResourceManager().getResource(EPIC_CORNERS).isPresent();

        Text rarityName = Text.translatable("fish.reeled.rarity." + rarity.id());
        List<Text> details = new ArrayList<>();
        details.add(Text.translatable("fish.reeled.tooltip.rarity", rarityName)
                .styled(style -> style.withColor(accent).withBold(true)));

        boolean expanded = Screen.hasShiftDown();
        String language = MinecraftClient.getInstance().getLanguageManager().getLanguage();
        NumberFormat numbers = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.replace('_', '-')));
        numbers.setMaximumFractionDigits(3);
        addMeasurements(details, data.measurements(), numbers, expanded);
        if (expanded) {
            addSpeciesDetails(details, species, data.food(), numbers);
        } else {
            Text shift = Text.translatable("fish.reeled.tooltip.shift").copy().styled(style -> style.withColor(ReeledTheme.SOFT_IVORY));
            details.add(Text.translatable("fish.reeled.tooltip.expand", shift).styled(style -> style.withColor(ReeledTheme.MIST_GRAY)));
        }

        lines = details.stream().map(line -> TooltipComponent.of(line.asOrderedText())).toList();
    }

    private static void addMeasurements(List<Text> lines, List<Measurements> fish, NumberFormat number, boolean expanded) {
        if (fish.isEmpty()) {
            lines.add(Text.translatable("fish.reeled.tooltip.unmeasured").styled(style -> style.withColor(ReeledTheme.MIST_GRAY).withItalic(true)));
            return;
        }
        if (fish.size() == 1) {
            Measurements specimen = fish.get(0);
            lines.add(detail("length", scaled(number, specimen.lengthCm(), 2)));
            lines.add(detail("weight", scaled(number, specimen.weightGrams(), 3)));
            return;
        }

        IntSummaryStatistics lengths = fish.stream().mapToInt(Measurements::lengthCm).summaryStatistics();
        IntSummaryStatistics weights = fish.stream().mapToInt(Measurements::weightGrams).summaryStatistics();
        lines.add(detail("length", range(number, lengths, 2)));
        lines.add(detail("total_weight", scaled(number, weights.getSum(), 3)));
        if (expanded) {
            lines.add(detail("each_weight", range(number, weights, 3)));
        }
    }

    public static Text habitatList(FishSpecies species) {
        var habitats = species.habitats().stream().sorted().toList();
        return Texts.join(habitats, Text.translatable("fish.reeled.habitat.separator"),
                habitat -> Text.translatable("fish.reeled.habitat." + habitat.name().toLowerCase(Locale.ROOT)));
    }

    private static void addSpeciesDetails(List<Text> lines, FishSpecies species, FoodComponent food, NumberFormat number) {
        lines.add(detail("habitat", habitatList(species)));
        lines.add(detail("bait", Text.translatable("fish.reeled.bait.natural")));
        if (food == null) {
            lines.add(Text.translatable("fish.reeled.tooltip.collection").styled(style -> style.withColor(ReeledTheme.MIST_GRAY)));
            return;
        }

        lines.add(detail("food", food.getHunger()));
        for (var effectChance : food.getStatusEffects()) {
            StatusEffectInstance effect = effectChance.getFirst();
            Text name = effect.getEffectType().getName();
            if (effect.getAmplifier() > 0) {
                name = Text.translatable("fish.reeled.tooltip.effect_level", name, effect.getAmplifier() + 1);
            }
            lines.add(detail("effect", Text.translatable("fish.reeled.tooltip.effect_duration",
                    name, number.format(effect.getDuration() / 20.0))));
        }
    }

    private static String scaled(NumberFormat number, long units, int precision) {
        return number.format(BigDecimal.valueOf(units, precision));
    }

    private static Text range(NumberFormat number, IntSummaryStatistics bounds, int precision) {
        String minimum = scaled(number, bounds.getMin(), precision);
        return bounds.getMin() == bounds.getMax() ? Text.literal(minimum)
                : Text.translatable("fish.reeled.tooltip.range", minimum, scaled(number, bounds.getMax(), precision));
    }

    private static Text detail(String key, Object value) {
        MutableText highlighted = value instanceof Text text ? text.copy() : Text.literal(value.toString());
        return Text.translatable("fish.reeled.tooltip." + key, highlighted.styled(style -> style.withColor(ReeledTheme.SOFT_IVORY)))
                .styled(style -> style.withColor(ReeledTheme.MIST_GRAY));
    }

    @Override
    public int getHeight() {
        return lines.stream().mapToInt(TooltipComponent::getHeight).sum() + SECTION_GAP;
    }

    @Override
    public int getWidth(TextRenderer renderer) {
        return lines.stream().mapToInt(line -> line.getWidth(renderer)).max().orElse(0);
    }

    @Override
    public void drawText(TextRenderer renderer, int x, int y, Matrix4f matrix, VertexConsumerProvider.Immediate vertices) {
        lines.get(0).drawText(renderer, x, y, matrix, vertices);
        y += lines.get(0).getHeight() + SECTION_GAP;
        for (TooltipComponent line : lines.subList(1, lines.size())) {
            line.drawText(renderer, x, y, matrix, vertices);
            y += line.getHeight();
        }
    }

    /** Uses the same hover bounds and depth as vanilla. Higher tiers have distinct frame animations. */
    public void drawBackground(DrawContext context, int x, int y, int width, int height, int z) {
        int left = x - PANEL_PADDING;
        int top = y - PANEL_PADDING;
        int right = x + width + PANEL_PADDING;
        int bottom = y + height + PANEL_PADDING;

        int rim = 0xD0000000 | accent;
        int lowerRim = 0x78000000 | accent;

        switch (rarity) {
            case EPIC -> context.fillGradient(left + 1, top + 1, right - 1, bottom - 1, z, ReeledTheme.argb(0xFA, ReeledTheme.TOOLTIP_HIGHLIGHT), ReeledTheme.argb(0xFA, ReeledTheme.WATER_SHADOW));
            case LEGENDARY -> context.fillGradient(left + 1, top + 1, right - 1, bottom - 1, z,
                    ReeledTheme.argb(0xFA, ReeledTheme.TOOLTIP_HIGHLIGHT), ReeledTheme.argb(0xFA, ReeledTheme.WATER_SHADOW));
            case WONDROUS -> context.fillGradient(left + 1, top + 1, right - 1, bottom - 1, z,
                    ReeledTheme.argb(0xFA, ReeledTheme.TOOLTIP_HIGHLIGHT), ReeledTheme.argb(0xFA, ReeledTheme.WATER_SHADOW));
            default -> context.fill(left + 1, top + 1, right - 1, bottom - 1, z, ReeledTheme.argb(0xF0, ReeledTheme.DEEP_WATER));
        }
        context.fill(left, top, right, top + 1, z, rim);
        context.fill(left, bottom - 1, right, bottom, z, lowerRim);
        context.fillGradient(left, top + 1, left + 1, bottom - 1, z, rim, lowerRim);
        context.fillGradient(right - 1, top + 1, right, bottom - 1, z, rim, lowerRim);

        if (rarity == Rarity.EPIC) {
            drawEpicAccents(context, left, top, right, bottom, z);
        } else if (RarityGlints.animated(rarity)) {
            if (rarity == Rarity.WONDROUS) {
                int inner = 0x55000000 | accent;
                context.fill(left + 2, top + 1, right - 2, top + 2, z, inner);
                context.fill(left + 2, bottom - 2, right - 2, bottom - 1, z, inner);
            }
            RarityGlints.draw(context, left, top, right - left, bottom - top, z, rarity);
        }
    }

    private void drawEpicAccents(DrawContext context, int left, int top, int right, int bottom, int z) {
        double phase = (Util.getMeasuringTimeMs() % SHIMMER_MILLIS) / (double) SHIMMER_MILLIS;
        int sparkle = left + 3 + (int) (phase * (right - left - 8));
        int alpha = 80 + (int) (165 * Math.sin(Math.PI * phase));
        int shimmer = alpha << 24 | ReeledTheme.SOFT_IVORY;
        context.fill(sparkle - 1, top, sparkle + 3, top + 1, z, shimmer);
        int reflected = right - 1 - (sparkle - left);
        context.fill(reflected - 2, bottom - 1, reflected + 2, bottom, z, shimmer);
        if (customCorners) {
            int inset = 4;
            context.drawTexture(EPIC_CORNERS, left - inset, top - inset, z, 0, 0,
                    CORNER_SIZE, CORNER_SIZE, ATLAS_SIZE, ATLAS_SIZE);
            context.drawTexture(EPIC_CORNERS, right - inset, top - inset, z, CORNER_SIZE, 0,
                    CORNER_SIZE, CORNER_SIZE, ATLAS_SIZE, ATLAS_SIZE);
            context.drawTexture(EPIC_CORNERS, left - inset, bottom - inset, z, 0, CORNER_SIZE,
                    CORNER_SIZE, CORNER_SIZE, ATLAS_SIZE, ATLAS_SIZE);
            context.drawTexture(EPIC_CORNERS, right - inset, bottom - inset, z, CORNER_SIZE, CORNER_SIZE,
                    CORNER_SIZE, CORNER_SIZE, ATLAS_SIZE, ATLAS_SIZE);
            return;
        }
        drawCorner(context, left, top, z);
        drawCorner(context, right - 1, top, z);
        drawCorner(context, left, bottom - 1, z);
        drawCorner(context, right - 1, bottom - 1, z);
    }

    private static void drawCorner(DrawContext context, int x, int y, int z) {
        context.fill(x - 1, y, x + 2, y + 1, z, ReeledTheme.argb(255, ReeledTheme.SUNLIT_BRASS));
        context.fill(x, y - 1, x + 1, y + 2, z, ReeledTheme.argb(255, ReeledTheme.SUNLIT_BRASS));
        context.fill(x, y, x + 1, y + 1, z, ReeledTheme.argb(255, ReeledTheme.SOFT_IVORY));
    }
}
