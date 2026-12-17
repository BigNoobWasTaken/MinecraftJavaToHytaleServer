package io.github.bignoobwastaken.hytalecrossplayapi.api.chunk;

import io.netty.buffer.ByteBuf;

public interface ChunkSectionImpl {
    void serialize(ByteBuf buffer);
}
