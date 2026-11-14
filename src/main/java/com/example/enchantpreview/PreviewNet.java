package com.example.enchantpreview;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerEnchantment;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;

/**
 * Сеть мода. Единственный пакет S2C: точное превью зачарований всех 3 кнопок стола.
 * Данные: windowId контейнера, затем на каждую кнопку — пары {effectId, level}.
 */
public final class PreviewNet {

    public static SimpleNetworkWrapper CHANNEL;

    private PreviewNet() {}

    public static void register() {
        CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(EnchantPreview.MODID);
        CHANNEL.registerMessage(Message.Handler.class, Message.class, 0, Side.CLIENT);
    }

    /** Разослать превью всем, кто смотрит этот стол (обычно один игрок). */
    public static void sendTo(ContainerEnchantment container, int[][] slots) {
        Message msg = new Message(container.windowId, slots);
        for (Object o : container.crafters) {
            if (o instanceof EntityPlayerMP) {
                CHANNEL.sendTo(msg, (EntityPlayerMP) o);
            }
        }
    }

    public static class Message implements IMessage {

        public int windowId;
        public int[][] slots = PreviewStore.empty();

        public Message() {}

        public Message(int windowId, int[][] slots) {
            this.windowId = windowId;
            this.slots = slots;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            windowId = buf.readInt();
            int[][] data = new int[3][];
            for (int i = 0; i < 3; i++) {
                int n = buf.readByte();
                int[] flat = new int[n * 2];
                for (int j = 0; j < n; j++) {
                    flat[j * 2] = buf.readInt();
                    flat[j * 2 + 1] = buf.readInt();
                }
                data[i] = flat;
            }
            slots = data;
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(windowId);
            for (int i = 0; i < 3; i++) {
                int[] flat = slots[i] == null ? new int[0] : slots[i];
                buf.writeByte(flat.length / 2);
                for (int v : flat) {
                    buf.writeInt(v);
                }
            }
        }

        public static class Handler implements IMessageHandler<Message, IMessage> {

            @Override
            public IMessage onMessage(Message msg, MessageContext ctx) {
                // Данные летят из нетти-потока — складываем в хранилище сразу (volatile),
                // рендер их читает на главном потоке.
                if (EnchantPreview.LOGGER.isDebugEnabled()) {
                    StringBuilder sb = new StringBuilder("Получено превью: windowId=").append(msg.windowId);
                    for (int i = 0; i < 3; i++) {
                        sb.append(" [")
                            .append(i)
                            .append("]=")
                            .append(msg.slots[i] == null ? 0 : msg.slots[i].length / 2)
                            .append(" чар.");
                    }
                    EnchantPreview.LOGGER.debug(sb.toString());
                }
                PreviewStore.set(msg.windowId, msg.slots);
                return null;
            }
        }
    }
}
