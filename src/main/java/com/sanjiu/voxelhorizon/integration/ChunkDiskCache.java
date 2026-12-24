package com.sanjiu.voxelhorizon.integration;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderServer;

/** Loads unloaded chunks from the integrated server's Anvil save for far LOD sampling. */
public final class ChunkDiskCache {

    private static final int MAX_ENTRIES = 2048;
    private static final Map<Long, Chunk> CACHE = new LinkedHashMap<Long, Chunk>(256, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Chunk> eldest) {
            return size() > MAX_ENTRIES;
        }
    };
    private static WorldServer cachedWorld;
    private static AnvilChunkLoader cachedLoader;

    private ChunkDiskCache() {}

    public static Chunk get(World clientWorld, int chunkX, int chunkZ) {
        WorldServer serverWorld = serverWorld(clientWorld);
        if (serverWorld == null) return null;
        AnvilChunkLoader loader = loader(serverWorld);
        if (loader == null) return null;
        long key = ((long) (chunkX & 0xFFFFFFFFL)) | (((long) (chunkZ & 0xFFFFFFFFL)) << 32);
        Chunk cached = CACHE.get(key);
        if (cached != null) return cached;
        try {
            Chunk chunk = loader.loadChunk(serverWorld, chunkX, chunkZ);
            if (chunk != null) CACHE.put(key, chunk);
            return chunk;
        } catch (IOException e) {
            return null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static WorldServer serverWorld(World clientWorld) {
        if (clientWorld == null) return null;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.worldServers == null) return null;
        for (WorldServer world : server.worldServers) {
            if (world != null && world.provider.dimensionId == clientWorld.provider.dimensionId) {
                return world;
            }
        }
        return null;
    }

    private static AnvilChunkLoader loader(WorldServer world) {
        if (world == cachedWorld) return cachedLoader;
        cachedWorld = world;
        cachedLoader = null;
        if (world.getChunkProvider() instanceof ChunkProviderServer) {
            Object loader = ((ChunkProviderServer) world.getChunkProvider()).currentChunkLoader;
            if (loader instanceof AnvilChunkLoader) {
                cachedLoader = (AnvilChunkLoader) loader;
            }
        }
        return cachedLoader;
    }
}
