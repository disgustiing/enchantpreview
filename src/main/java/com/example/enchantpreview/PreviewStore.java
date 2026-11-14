package com.example.enchantpreview;

/**
 * Хранилище последнего превью зачарований (общий класс, без клиентских ссылок —
 * чтобы его можно было трогать и из обработчика пакета).
 * slots[i] — плоский массив пар {effectId, level} для кнопки i (0..2).
 */
public final class PreviewStore {

    /** Сентинел для «данных нет»: ни один реальный windowId не бывает отрицательным. */
    public static volatile int windowId = Integer.MIN_VALUE;
    public static volatile int[][] slots = empty();

    private PreviewStore() {}

    public static int[][] empty() {
        return new int[][] { {}, {}, {} };
    }

    public static void set(int containerWindowId, int[][] data) {
        windowId = containerWindowId;
        slots = data;
    }

    public static void clear() {
        windowId = Integer.MIN_VALUE;
        slots = empty();
    }
}
