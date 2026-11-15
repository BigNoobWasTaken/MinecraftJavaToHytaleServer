package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.chunk.palette;

import io.netty.buffer.ByteBuf;
import lombok.Getter;

import java.util.BitSet;

public abstract class DataPalette {
    private final int bitsPerEntry;
    private final int[] blocksData = new int[4096];
    @Getter
    private short nonAirBlocks = 0;

    protected DataPalette(int bitsPerEntry) {
        this.bitsPerEntry = bitsPerEntry;
    }

    protected abstract int getPaletteIndex(int blockId);
    protected abstract int getPaletteBlockId(int index);
    protected abstract void innerSerialize(ByteBuf buffer);

    public static DataPalette getPalette(int bitsPerEntry) {
        if (bitsPerEntry == 0) return new EmptyPalette(0);
        if (bitsPerEntry <= 8) return new IndirectPalette(Math.clamp(4, bitsPerEntry, 8));
        if (bitsPerEntry < 16) return new DirectPalette();
        throw new RuntimeException("Palette bit too large");
    }

    public void set(int index, int blockId) {
        if (blockId != 0) nonAirBlocks++;
        blocksData[index] = this.getPaletteIndex(blockId);
    }

    public int get(int index) {
        return this.getPaletteBlockId(blocksData[index]);
    }

    public void serialize(ByteBuf buffer) {
        buffer.writeByte(bitsPerEntry);
        innerSerialize(buffer);

        if (bitsPerEntry == 0) return;

        int entriesPerLong = 64 / bitsPerEntry;
        int numLongs = Math.ceilDiv(blocksData.length, entriesPerLong);

        long[] dataArray = new long[numLongs];

        for (int i = 0; i < blocksData.length; i++) {
            int longIndex = i / entriesPerLong;
            int bitIndex = (i % entriesPerLong) * bitsPerEntry;

            dataArray[longIndex] |= ((long) blocksData[i]) << bitIndex;
        }

        for (long value : dataArray) {
            buffer.writeLong(value);
        }
    }

}
