package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.chunk;

public record ChunkCoordIntPair(int x, int z) {
    public static ChunkCoordIntPair getChunkCoords(double x, double z) {
        return new ChunkCoordIntPair((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
    }
}

