package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.chunk;

import lombok.Getter;

import java.util.List;

@Getter
public abstract class ChunkImpl<S extends ChunkSectionImpl> {
    private static final int SECTION_COUNT = 24;
    private static final int MAX_HEIGHT = 319;
    private static final int MIN_HEIGHT = -64;
    private static final int START_EMPTY_SECTIONS = 4;

    private final ChunkCoordIntPair chunkCoords;
    private final List<S> chunkSections;

    protected ChunkImpl(ChunkCoordIntPair chunkCoords, List<S> chunkSections) {
        this.chunkCoords = chunkCoords;
        this.chunkSections = chunkSections;
    }

    public final void setChunkSection(int y, S section) {
        this.getChunkSections().set(y, section);
    }

    public final S getChunkSection(int y) {
        return this.getChunkSections().get(y);
    }
}
