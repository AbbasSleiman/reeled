package reeled.artifact;



/** The first twelve equipped artifacts; categories are independent of rod tiers and enchantments. */
public enum Artifact {
    OLD_ANGLERS_MAP(Category.REVELATION, true), WATERSIGHT_LENS(Category.REVELATION, true),
    TIDE_READER(Category.REVELATION, true), SPECIMEN_WHISPERER(Category.REVELATION, false),
    GILDED_SCALE(Category.FORTUNE, true), STARFALL_BEAD(Category.FORTUNE, true),
    FORTUNE_KNOT(Category.FORTUNE, true), NIGHTGLASS_CHARM(Category.FORTUNE, false),
    TWIN_CURRENT_IDOL(Category.ANOMALY, true), STILLWATER_HOURGLASS(Category.ANOMALY, true),
    SECOND_CHANCE_TOKEN(Category.ANOMALY, true), BORROWED_MOMENT(Category.ANOMALY, false);

    public enum Category { REVELATION, FORTUNE, ANOMALY }
    private final Category category;
    private final boolean craftable;

    Artifact(Category category, boolean craftable) { this.category = category; this.craftable = craftable; }
    /** Stable registry/save identifier; display names are translated separately. */
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    /** Identifies the single slot in which this item can be equipped. */
    public Category category() { return category; }
    /** Fourth artifacts are loot only, never recipe rewards. */
    public boolean craftable() { return craftable; }
}
