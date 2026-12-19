package reeled.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import reeled.rod.RodBaitMenu;

/** Shows the single rod bait slot above the player's inventory. */
final class BaitScreen extends HandledScreen<RodBaitMenu> {
    BaitScreen(RodBaitMenu menu, PlayerInventory inventory, Text title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
        if (focusedSlot != null && focusedSlot.id == 0 && !focusedSlot.hasStack()) {
            context.drawTooltip(textRenderer, Text.translatable("screen.reeled.bait_slot"), mouseX, mouseY);
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xff333333);
        context.fill(x + 1, y + 1, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xffeeeeee);
        context.fill(x + 3, y + 3, x + backgroundWidth - 3, y + backgroundHeight - 3, 0xffc6c6c6);
        for (Slot slot : handler.slots) {
            int left = x + slot.x - 1;
            int top = y + slot.y - 1;
            context.fill(left, top, left + 18, top + 18, 0xffffffff);
            context.fill(left, top, left + 17, top + 17, 0xff373737);
            context.fill(left + 1, top + 1, left + 17, top + 17, 0xff8b8b8b);
        }
    }
}
