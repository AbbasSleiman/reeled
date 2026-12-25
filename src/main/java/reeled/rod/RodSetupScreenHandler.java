package reeled.rod;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactItems;
import reeled.artifact.RodArtifacts;

/** Server-owned rod setup: one bait slot and three removable, category-restricted equipment slots. */
public final class RodSetupScreenHandler extends ScreenHandler {
    public static final Identifier OPEN = new Identifier(Reeled.MOD_ID, "open_rod_bait");
    public static final ExtendedScreenHandlerType<RodSetupScreenHandler> TYPE = Registry.register(Registries.SCREEN_HANDLER,
            new Identifier(Reeled.MOD_ID, "rod_bait"), new ExtendedScreenHandlerType<>(
                    (syncId, inventory, buffer) -> new RodSetupScreenHandler(syncId, inventory, buffer.readUnsignedByte(), null)));

    private final PlayerInventory inventory;
    private final int hotbarSlot;
    private final ItemStack rod;

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(OPEN, (server, player, handler, buffer, sender) -> {
            if (!buffer.isReadable()) {
                server.execute(() -> open(player));
            }
        });
    }

    private RodSetupScreenHandler(int id, PlayerInventory inventory, int hotbarSlot, ItemStack rod) {
        super(TYPE, id);
        this.inventory = inventory;
        this.hotbarSlot = hotbarSlot;
        this.rod = rod;
        SimpleInventory bait = new SimpleInventory(4);
        if (rod != null) {
            bait.setStack(0, RodBait.read(rod));
            for (Artifact.Category category : Artifact.Category.values())
                bait.setStack(1 + category.ordinal(), RodArtifacts.read(rod, category));
            // Commit each edit immediately. Closing the menu never creates a second copy of its contents.
            bait.addListener(changed -> {
                if (canUse(inventory.player)) {
                    RodBait.write(rod, changed.getStack(0));
                    for (Artifact.Category category : Artifact.Category.values())
                        RodArtifacts.write(rod, category, changed.getStack(1 + category.ordinal()));
                    inventory.markDirty();
                }
            });
        }

        addSlot(new Slot(bait, 0, 122, 22) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return RodBait.accepts(stack);
            }
        });
        for (Artifact.Category category : Artifact.Category.values()) {
            addSlot(new Slot(bait, 1 + category.ordinal(), 96 + category.ordinal() * 26, 54) {
                /** Equipment accepts only a single artifact matching this slot's category. */
                @Override public boolean canInsert(ItemStack stack) {
                    var artifact = ArtifactItems.type(stack);
                    return artifact != null && artifact.category() == category;
                }
                /** Artifacts are equipped items, never stacks of parts. */
                @Override public int getMaxItemCount() { return 1; }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(column == hotbarSlot ? new Slot(inventory, column, 8 + column * 18, 142) {
                @Override
                public boolean canTakeItems(PlayerEntity player) {
                    return false;
                }

                @Override
                public boolean canInsert(ItemStack stack) {
                    return false;
                }
            } : new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    private static void open(ServerPlayerEntity player) {
        boolean main = ReeledRodItem.isSupported(player.getMainHandStack());
        ItemStack rod = main ? player.getMainHandStack() : player.getOffHandStack();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.isAlive() || player.isSpectator()
                || player.fishHook != null || !ReeledRodItem.isSupported(rod)) {
            return;
        }
        int selected = main ? player.getInventory().selectedSlot : 40;
        player.openHandledScreen(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayerEntity owner, PacketByteBuf buffer) {
                buffer.writeByte(selected);
            }

            @Override
            public Text getDisplayName() {
                return Text.translatable("screen.reeled.rod_bait");
            }

            @Override
            public ScreenHandler createMenu(int id, PlayerInventory inventory, PlayerEntity owner) {
                return new RodSetupScreenHandler(id, inventory, selected, rod);
            }
        });
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return rod == null || (player == inventory.player && player.isAlive() && !player.isSpectator()
                && player.fishHook == null && (hotbarSlot == 40 || inventory.selectedSlot == hotbarSlot)
                && inventory.getStack(hotbarSlot) == rod && ReeledRodItem.isSupported(rod));
    }

    @Override
    public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity player) {
        // A hotbar swap can borrow the held stack without using the slot's canTakeItems check.
        if (canUse(player) && !(action == SlotActionType.SWAP && button == hotbarSlot)) {
            super.onSlotClick(slot, button, action, player);
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!canUse(player) || !slot.hasStack() || !slot.canTakeItems(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (!(index < 4 ? insertItem(stack, 4, slots.size(), true) : insertItem(stack, 0, 4, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    /** Uses the synchronized inventory stack for the client preview; no extra rod copy can be taken. */
    public ItemStack displayRod() { return inventory.getStack(hotbarSlot); }
    /** Lets the setup screen display the synchronized equipment without taking ownership of it. */
    public ItemStack equippedAnomaly() { return getSlot(3).getStack(); }
}
