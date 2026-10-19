package com.necro.raid.dens.common.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;

public final class PacketBufferUtils {
    private static final int MAX_COLLECTION_SIZE = 16_384;

    private PacketBufferUtils() {}

    public static <T> void writeCollection(FriendlyByteBuf buffer, Collection<T> collection, BiConsumer<FriendlyByteBuf, T> writer) {
        if (collection.size() > MAX_COLLECTION_SIZE) throw new IllegalArgumentException("Packet collection too large: " + collection.size());
        buffer.writeVarInt(collection.size());
        collection.forEach(value -> writer.accept(buffer, value));
    }

    public static <T, C extends Collection<T>> C readCollection(FriendlyByteBuf buffer, IntFunction<C> factory, Function<FriendlyByteBuf, T> reader) {
        int size = buffer.readVarInt();
        if (size < 0 || size > MAX_COLLECTION_SIZE) throw new DecoderException("Invalid packet collection size: " + size);
        C collection = factory.apply(size);
        for (int i = 0; i < size; i++) collection.add(reader.apply(buffer));
        return collection;
    }
}
