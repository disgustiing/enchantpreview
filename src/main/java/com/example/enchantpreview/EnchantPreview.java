package com.example.enchantpreview;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.example.enchantpreview.client.EnchantClient;
import com.example.enchantpreview.server.EnchantWatcher;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.relauncher.Side;

/**
 * Enchant Preview — показывает, какое зачарование реально выпадет по каждой из 3 кнопок
 * зачаровального стола, ДО щелчка.
 *
 * Механика 1.7.10: у серверного ContainerEnchantment ОДИН java.util.Random. Кладёшь предмет —
 * Random съедает nameSeed + 3 числа для уровней; жмёшь кнопку — ТОТ ЖЕ Random дорисовывает
 * зачарование (buildEnchantmentList). Поэтому сервер, скопировав текущее состояние Random,
 * может посчитать точный результат каждой кнопки, не потратив ни ляписа, ни ролла.
 *
 * Сервер считает превью и шлёт пакет; клиент при наведении на кнопку рисует список.
 * Работает и в одиночке (встроенный сервер), и на выделенном сервере.
 */
@Mod(modid = EnchantPreview.MODID, name = "Enchant Preview", version = "1.0.0", acceptedMinecraftVersions = "[1.7.10]")
public class EnchantPreview {

    public static final String MODID = "enchantpreview";
    public static final Logger LOGGER = LogManager.getLogger("EnchantPreview");

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        PreviewNet.register();
        // Наблюдатель сервера: ServerTickEvent не тикает на чистом клиенте без встроенного
        // сервера, поэтому регистрируем всегда — покрывает и выделенный сервер, и одиночку.
        FMLCommonHandler.instance()
            .bus()
            .register(new EnchantWatcher());
        if (FMLCommonHandler.instance()
            .getSide() == Side.CLIENT) {
            FMLCommonHandler.instance()
                .bus()
                .register(new EnchantClient());
        }
    }
}
