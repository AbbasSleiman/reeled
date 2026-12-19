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
import reeled.item.ReeledRodItem;

/** Provides a synchronized Worm slot bound to the exact main-hand rod on the server. */
public final class RodBaitMenu extends ScreenHandler {
    public static final Identifier OPEN = new Identifier(Reeled.MOD_ID, "open_rod_bait");
    public static final ExtendedScreenHandlerType<RodBaitMenu> TYPE = Registry.register(Registries.SCREEN_HANDLER,
            new Identifier(Reeled.MOD_ID, "rod_bait"), new ExtendedScreenHandlerType<>(
                    (syncId, inventory, buffer) -> new RodBaitMenu(syncId, inventory, buffer.readUnsignedByte(), null)));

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

    private RodBaitMenu(int id, PlayerInventory inventory, int hotbarSlot, ItemStack rod) {
        super(TYPE, id);
        this.inventory = inventory;
        this.hotbarSlot = hotbarSlot;
        this.rod = rod;
        SimpleInventory bait = new SimpleInventory(1);
        if (rod != null) {
            bait.setStack(0, RodBait.read(rod));
            // Commit each edit immediately. Closing the menu never creates a second copy of its contents.
            bait.addListener(changed -> {
                if (canUse(inventory.player)) {
                    RodBait.write(rod, changed.getStack(0));
                    inventory.markDirty();
                }
            });
        }

        addSlot(new Slot(bait, 0, 80, 36) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return RodBait.accepts(stack);
            }
        });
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
        ItemStack rod = player.getMainHandStack();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.isAlive() || player.isSpectator()
                || player.fishHook != null || !ReeledRodItem.isSupported(rod)) {
            return;
        }
        int selected = player.getInventory().selectedSlot;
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
                return new RodBaitMenu(id, inventory, selected, rod);
            }
        });
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return rod == null || (player == inventory.player && player.isAlive() && !player.isSpectator()
                && player.fishHook == null && inventory.selectedSlot == hotbarSlot
                && player.getMainHandStack() == rod && ReeledRodItem.isSupported(rod));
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
        if (!(index == 0 ? insertItem(stack, 1, slots.size(), true) : insertItem(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }
}
