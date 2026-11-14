package com.example.enchantpreview.client;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.example.enchantpreview.EnchantPreview;

/** Задачи для главного потока клиента (если когда-нибудь понадобится; резерв как в serverradio). */
public final class ClientTasks {

    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();

    private ClientTasks() {}

    public static void post(Runnable r) {
        TASKS.add(r);
    }

    public static void runAll() {
        Runnable r;
        while ((r = TASKS.poll()) != null) {
            try {
                r.run();
            } catch (Throwable t) {
                EnchantPreview.LOGGER.warn("Ошибка в клиентской задаче EnchantPreview", t);
            }
        }
    }
}
