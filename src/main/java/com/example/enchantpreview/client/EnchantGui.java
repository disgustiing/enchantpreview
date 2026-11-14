package com.example.enchantpreview.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.world.World;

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

        // Ванильный рендер тултипа: правильные GL-состояния (lighting/depth/rescale) внутри.
        drawHoveringText(lines, mouseX, mouseY, this.fontRendererObj);
    }
}
