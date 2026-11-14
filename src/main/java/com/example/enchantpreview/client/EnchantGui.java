package com.example.enchantpreview.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.example.enchantpreview.PreviewStore;

/**
 * Ванильный GuiEnchantment + превью: при наведении на кнопку (108×19) рисуется список
 * точных зачарований, которые выпадут по этой кнопке — их сервер посчитал тем же Random.
 */
public class EnchantGui extends GuiEnchantment {

    public EnchantGui(InventoryPlayer inventory, World world, int x, int y, int z) {
        super(inventory, world, x, y, z, null); // null = стандартный заголовок "Enchant"
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawPreviews(mouseX, mouseY);
    }

    private void drawPreviews(int mouseX, int mouseY) {
        if (!(this.inventorySlots instanceof ContainerEnchantment)) return;
        ContainerEnchantment c = (ContainerEnchantment) this.inventorySlots;
        if (PreviewStore.windowId != c.windowId) return;

        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        for (int i = 0; i < 3; i++) {
            int bx = k + 60;
            int by = l + 14 + 19 * i;
            if (mouseX >= bx && mouseY >= by && mouseX < bx + 108 && mouseY < by + 19) {
                int[] data = PreviewStore.slots[i];
                if (data != null && data.length > 0) {
                    drawPreviewList(mouseX, mouseY, data);
                }
            }
        }
    }

    private void drawPreviewList(int mouseX, int mouseY, int[] data) {
        List lines = new ArrayList();
        for (int j = 0; j + 1 < data.length; j += 2) {
            if (data[j] < 0 || data[j] >= Enchantment.enchantmentsList.length) continue;
            Enchantment ench = Enchantment.enchantmentsList[data[j]];
            if (ench == null) continue;
            lines.add(ench.getTranslatedName(data[j + 1]));
        }
        if (lines.isEmpty()) return;

        int w = 0;
        for (Object o : lines) {
            w = Math.max(w, this.fontRendererObj.getStringWidth((String) o));
        }
        int h = lines.size() * 10;
        int x = Math.min(mouseX + 12, this.width - w - 8);
        int y = mouseY - h / 2;
        y = Math.max(4, Math.min(y, this.height - h - 4));

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        this.zLevel = 300.0F;
        // рамка и фон, как у ванильного тултипа
        drawGradientRect(x - 5, y - 3, x + w + 4, y + h + 3, 0x505000FF, 0x5028007F);
        drawGradientRect(x - 4, y - 2, x + w + 4, y + h + 2, 0xF0100010, 0xF0100010);
        int yy = y;
        for (Object o : lines) {
            this.fontRendererObj.drawStringWithShadow((String) o, x, yy, 0xFFFFFF);
            yy += 10;
        }
        this.zLevel = 0.0F;
        GL11.glPopAttrib();
    }
}
