package com.example.enchantpreview.server;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.WorldServer;

import com.example.enchantpreview.EnchantPreview;
import com.example.enchantpreview.PreviewNet;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Серверная часть. Каждый тик смотрит открытые зачаровальные столы; когда изменился
 * предмет/уровни/состояние Random контейнера — копирует состояние Random (не тратя его!),
 * прогоняет EnchantmentHelper.buildEnchantmentList для каждой из 3 кнопок и рассылает
 * точный результат всем смотрящим.
 */
public class EnchantWatcher {

    /** Приватное поле java.util.Random#seed (JDK, не обфусцировано). */
    private static final Field RANDOM_SEED;
    static {
        try {
            RANDOM_SEED = Random.class.getDeclaredField("seed");
            RANDOM_SEED.setAccessible(true);
        } catch (Throwable t) {
            throw new Error("EnchantPreview: нет доступа к Random#seed", t);
        }
    }

    /** Последнее известное состояние каждого контейнера (контейнер отпадает сам при закрытии). */
    private final WeakHashMap<ContainerEnchantment, State> known = new WeakHashMap<ContainerEnchantment, State>();

    private static class State {

        long seed;
        int l0;
        int l1;
        int l2;
        String stack;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = FMLCommonHandler.instance()
            .getMinecraftServerInstance();
        if (server == null) return;
        List players = ((ServerConfigurationManager) server.getConfigurationManager()).playerEntityList;
        for (int i = 0; i < players.size(); i++) {
            EntityPlayerMP p = (EntityPlayerMP) players.get(i);
            if (!(p.openContainer instanceof ContainerEnchantment)) continue;
            try {
                refresh((ContainerEnchantment) p.openContainer, p.worldObj instanceof WorldServer);
            } catch (Throwable t) {
                EnchantPreview.LOGGER.warn("Не удалось посчитать превью зачарования", t);
            }
        }
    }

    private void refresh(ContainerEnchantment c, boolean isServerWorld) throws Exception {
        long seed = ((AtomicLong) RANDOM_SEED.get(c.rand)).get();
        ItemStack st = c.tableInventory.getStackInSlot(0);
        String stackKey = st == null ? ""
            : st.getItem() + ":"
                + st.getItemDamage()
                + ":"
                + st.stackSize
                + ":"
                + (st.getTagCompound() == null ? ""
                    : st.getTagCompound()
                        .toString());
        int l0 = c.enchantLevels[0], l1 = c.enchantLevels[1], l2 = c.enchantLevels[2];

        State s = known.get(c);
        if (s == null) {
            s = new State();
            known.put(c, s);
        } else if (s.seed == seed && s.l0 == l0 && s.l1 == l1 && s.l2 == l2 && s.stack.equals(stackKey)) {
            return; // ничего не изменилось
        }
        s.seed = seed;
        s.l0 = l0;
        s.l1 = l1;
        s.l2 = l2;
        s.stack = stackKey;

        // Копия Random ровно в текущем состоянии — ролл стола не расходуется.
        Random clone = new Random();
        ((AtomicLong) RANDOM_SEED.get(clone)).set(seed);

        int[][] out = new int[3][];
        for (int id = 0; id < 3; id++) {
            int level = id == 0 ? l0 : id == 1 ? l1 : l2;
            List list = null;
            if (level > 0 && st != null && isServerWorld) {
                // Тот же вызов, что сделает кнопка: buildEnchantmentList(rand, stack, level)
                list = EnchantmentHelper.buildEnchantmentList(clone, st, level);
            }
            out[id] = pack(list);
        }
        if (EnchantPreview.LOGGER.isDebugEnabled()) {
            EnchantPreview.LOGGER.debug(
                "Отправка превью: seed=" + seed
                    + " slot0="
                    + (out[0].length / 2)
                    + " slot1="
                    + (out[1].length / 2)
                    + " slot2="
                    + (out[2].length / 2));
        }
        PreviewNet.sendTo(c, out);
    }

    private static int[] pack(List enchantmentData) {
        if (enchantmentData == null || enchantmentData.isEmpty()) return new int[0];
        int[] flat = new int[enchantmentData.size() * 2];
        for (int i = 0; i < enchantmentData.size(); i++) {
            EnchantmentData d = (EnchantmentData) enchantmentData.get(i);
            flat[i * 2] = d.enchantmentobj.effectId;
            flat[i * 2 + 1] = d.enchantmentLevel;
        }
        return flat;
    }
}
