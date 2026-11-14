package com.example.enchantpreview.client;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerEnchantment;

import com.example.enchantpreview.EnchantPreview;
import com.example.enchantpreview.PreviewStore;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Клиентская часть: подменяет ванильный GuiEnchantment на EnchantGui (тот же контейнер —
 * состояние стола не теряется), чтобы уметь дорисовывать превью над кнопками.
 * Подмена один раз на каждое открытие стола; при закрытии — сброс и очистка превью.
 */
public class EnchantClient {

    /** Приватное поле GuiEnchantment.field_147075_G (контейнер) — имя SRG, стабильно в dev и prod. */
    private static final Field GUI_CONTAINER_FIELD;
    static {
        try {
            GUI_CONTAINER_FIELD = GuiEnchantment.class.getDeclaredField("field_147075_G");
            GUI_CONTAINER_FIELD.setAccessible(true);
        } catch (Throwable t) {
            throw new Error("EnchantPreview: нет доступа к GuiEnchantment.field_147075_G", t);
        }
    }

    private boolean swapped;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientTasks.runAll();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            swapped = false;
            return;
        }

        boolean isEnchantScreen = mc.currentScreen instanceof GuiEnchantment;
        if (!isEnchantScreen) {
            swapped = false;
            if (mc.currentScreen == null || mc.currentScreen.getClass() != EnchantGui.class) {
                PreviewStore.clear();
            }
            return;
        }

        // Ванильный экран (не наш) — подменяем ровно один раз на открытие.
        if (!swapped && mc.currentScreen.getClass() == GuiEnchantment.class) {
            swapped = true;
            swap(mc);
        }
    }

    private void swap(Minecraft mc) {
        try {
            GuiEnchantment old = (GuiEnchantment) mc.currentScreen;
            Container oldContainer = ((GuiContainer) old).inventorySlots;
            if (!(oldContainer instanceof ContainerEnchantment)) return;
            ContainerEnchantment c = (ContainerEnchantment) oldContainer;

            EnchantGui gui = new EnchantGui(mc.thePlayer.inventory, c.worldPointer, c.posX, c.posY, c.posZ);
            gui.inventorySlots = c; // тот же контейнер — слоты и синк не рвутся
            GUI_CONTAINER_FIELD.set(gui, c);
            mc.displayGuiScreen(gui);
        } catch (Throwable t) {
            EnchantPreview.LOGGER.warn("Не удалось подменить экран зачарования", t);
        }
    }
}
