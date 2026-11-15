package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.chunk.palette;

import io.netty.buffer.ByteBuf;

public class DirectPalette extends DataPalette {
    public DirectPalette() {
        super(15);
    }

    @Override
    protected int getPaletteIndex(int blockId) {
        return blockId;
    }

    @Override
    protected int getPaletteBlockId(int index) {
        return index;
    }

    @Override
    protected void innerSerialize(ByteBuf buffer) {

    }
}
