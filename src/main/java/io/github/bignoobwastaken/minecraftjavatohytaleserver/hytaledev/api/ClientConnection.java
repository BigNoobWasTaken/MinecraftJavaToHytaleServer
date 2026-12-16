package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api;

import com.hypixel.hytale.protocol.*;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.protocol.packets.player.ClientReady;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.HytaleServerConfig;
import com.hypixel.hytale.server.core.auth.PlayerAuthentication;
import com.hypixel.hytale.server.core.io.PacketHandler;
import com.hypixel.hytale.server.core.io.ProtocolVersion;
import com.hypixel.hytale.server.core.io.handlers.SetupPacketHandler;
import com.hypixel.hytale.server.core.io.netty.NettyUtil;
import com.hypixel.hytale.server.core.io.netty.PlayerChannelHandler;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.chunk.ChunkCoordIntPair;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.chunk.ChunkImpl;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.chunk.ChunkSectionImpl;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.blockbreak.BlockBreakTracker;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.inventory.InventoryCursor;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty.NettyChannelConnectionWrapper;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty.NettyUtilWrapper;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty.PlayerChannelHandlerWrapper;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.reflection.MethodAccessor;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.reflection.Reflections;
import io.netty.channel.*;
import lombok.Getter;
import lombok.Setter;

import java.net.SocketAddress;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

@Getter
@Setter
public abstract class ClientConnection<
        CHUNK_SECTION_TYPE extends ChunkSectionImpl,
        CHUNK_TYPE extends ChunkImpl<CHUNK_SECTION_TYPE>,
        ENTITY_TYPE,
        CONTAINER_GUI_TYPE> {
    private static final MethodAccessor HANDLER_INIT_STAGE_METHOD = Reflections.getMethod(PacketHandler.class, "initStage", String.class, Duration.class, BooleanSupplier.class);
    private HytaleChannel hytaleChannel;

    private int networkId;
    private UUID nextWorldRespawn;

    private final ChunkBuffer chunkBuffer = new ChunkBuffer();

    private int viewDistance;
    private float health;

    private boolean initialized;
    private final CompletableFuture<Void> initializedFuture = new CompletableFuture<>();
    private final MovementStates movementStates = new MovementStates();

    private Map<Integer, ENTITY_TYPE> spawnedEntities = new HashMap<>();
    private final Map<Integer, CONTAINER_GUI_TYPE> openedGui = new HashMap<>();

    private final AtomicInteger clientChainId = new AtomicInteger(0);
    private volatile boolean readyToPlay;
    private final CompletableFuture<Void> readyToPlayFuture = new CompletableFuture<>();

    private BlockBreakTracker blockBreakTracker;
    private long lastBreakTime = 0;

    private String lastAttackInteraction;

    private final InventoryCursor cursor = new InventoryCursor();

    private InventorySection cachedHotbar;
    private InventorySection cachedStorage;
    private InventorySection cachedArmor;

    public class HytaleChannel extends AbstractChannel {
        private boolean closed;

        public HytaleChannel() {
            super(null);
        }

        @Override
        protected AbstractUnsafe newUnsafe() {
            return new FakeUnsafe();
        }

        @Override
        protected boolean isCompatible(EventLoop eventLoop) {
            return true;
        }

        @Override
        protected SocketAddress localAddress0() {
            return ClientConnection.this.getChannel().localAddress();
        }

        @Override
        protected SocketAddress remoteAddress0() {
            return ClientConnection.this.getChannel().remoteAddress();
        }

        @Override
        protected void doBind(SocketAddress socketAddress) throws Exception {
        }

        @Override
        protected void doDisconnect() throws Exception {
            ClientConnection.this.getChannel().close();
        }

        @Override
        protected void doClose() throws Exception {
            if (closed) {
                return;
            }
            closed = true;
            if (ClientConnection.this.getChannel().isOpen()) {
                ClientConnection.this.getChannel().close();
            }
        }

        @Override
        protected void doBeginRead() throws Exception {
        }

        @Override
        protected void doWrite(ChannelOutboundBuffer out) throws Exception {
            label:
            for (;;) {
                Object packet = out.current();
                switch (packet) {
                    case null:
                        break label;
                    case ToClientPacket[] hyPackages:
                        for (ToClientPacket hyPacket : hyPackages)
                            ClientConnection.this.handlePacket(hyPacket);
                        break;
                    case ToClientPacket hyPacket:
                        ClientConnection.this.handlePacket(hyPacket);
                        break;
                    default:
                        break;
                }
                out.remove();
            }
        }

        @Override
        public ChannelConfig config() {
            return ClientConnection.this.getChannel().config();
        }

        @Override
        public boolean isOpen() {
            return !this.closed;
        }

        @Override
        public boolean isActive() {
            return ClientConnection.this.getChannel().isActive() || !this.closed;
        }

        @Override
        public ChannelMetadata metadata() {
            return ClientConnection.this.getChannel().metadata();
        }

        public PacketHandler getPacketHandler() {
            ChannelHandler channelHandler = this.pipeline().get(NettyUtilWrapper.HANDLER);
            return channelHandler instanceof PlayerChannelHandlerWrapper playerChannelHandler ? playerChannelHandler.getHandler() : null;
        }

        public void sendPacket(ToServerPacket packet) {
            PacketHandler handler = this.getPacketHandler();
            if (handler != null) {
                handler.handle(packet);
            }
        }

        private class FakeUnsafe extends AbstractUnsafe {
            @Override
            public void connect(SocketAddress remote, SocketAddress local, ChannelPromise promise) {
                promise.setSuccess();
            }
        }
    }

    protected abstract Channel getChannel();

    public class ChunkBuffer {
        private final Map<ChunkCoordIntPair, CHUNK_TYPE> chunks = new HashMap<>();
        //private final Map<ChunkCoordIntPair, Integer> chunksYCoords = new HashMap<>();
        private final List<CHUNK_TYPE> pendingChunks = new ArrayList<>();
        @Getter
        @Setter
        private ChunkCoordIntPair lastChunkSent;

        @Deprecated
        public void addChunkSection(ChunkCoordIntPair chunkCoords, int y, CHUNK_SECTION_TYPE section) {
            if (!chunks.containsKey(chunkCoords)) chunks.put(chunkCoords, ClientConnection.this.newChunk(chunkCoords));
            CHUNK_TYPE chunk = chunks.get(chunkCoords);
            chunk.setChunkSection(ClientConnection.this.yDiffSubChunk(y), section);
            if (ClientConnection.this.initialized) ClientConnection.this.sendChunk(chunk);
            else pendingChunks.add(chunk);
        }

        public CHUNK_SECTION_TYPE getChunkSection(ChunkCoordIntPair chunkCoords, int y) {
            if (!chunks.containsKey(chunkCoords)) chunks.put(chunkCoords, ClientConnection.this.newChunk(chunkCoords));
            CHUNK_TYPE chunk = chunks.get(chunkCoords);
            return chunk.getChunkSection(ClientConnection.this.yDiffSubChunk(y));
        }

        public void setChunkSection(ChunkCoordIntPair chunkCoords, int y, CHUNK_SECTION_TYPE section) {
            if (!chunks.containsKey(chunkCoords)) chunks.put(chunkCoords, ClientConnection.this.newChunk(chunkCoords));
            CHUNK_TYPE chunk = chunks.get(chunkCoords);
            chunk.setChunkSection(ClientConnection.this.yDiffSubChunk(y), section);
        }

        public void sendChunk(ChunkCoordIntPair chunkCoords) {
            if (!chunks.containsKey(chunkCoords)) return;
            CHUNK_TYPE chunk = chunks.get(chunkCoords);
            if (ClientConnection.this.initialized) ClientConnection.this.sendChunk(chunk);
            else pendingChunks.add(chunk);
        }

        public void removeChunk(ChunkCoordIntPair chunkCoords) {
            CHUNK_TYPE chunk = chunks.remove(chunkCoords);
        }

        public void sendPendingChunks() {
            pendingChunks.forEach(ClientConnection.this::sendChunk);
            pendingChunks.clear();
        }
    }

    protected abstract int yDiffSubChunk(int y);

    protected abstract CHUNK_TYPE newChunk(ChunkCoordIntPair chunkCoords);

    protected abstract void handlePacket(ToClientPacket packet);

    protected abstract void sendChunk(CHUNK_TYPE chunk);

    protected abstract UUID getUuid();

    protected abstract String getUsername();

    public PlayerRef getPlayerRef() {
        return Universe.get().getPlayer(this.getUuid());
    }

    @SuppressWarnings("resource")
    public final void createHytalePlayer() {
        HytaleChannel hyChannel = new HytaleChannel();
        ChannelFuture future = this.getChannel().eventLoop().register(hyChannel).syncUninterruptibly();
        this.hytaleChannel = hyChannel;
        PlayerAuthentication authentication = new PlayerAuthentication(this.getUuid(), this.getUsername());
        ProtocolVersion protocolVersion = new ProtocolVersion(ProtocolSettings.PROTOCOL_CRC); // -1356075132
        SetupPacketHandler setupHandler = new SetupPacketHandler(
                new NettyChannelConnectionWrapper(hyChannel),
                protocolVersion,
                "en-us",
                authentication
        );
        hyChannel.pipeline().addLast(NettyUtilWrapper.HANDLER, new PlayerChannelHandlerWrapper(setupHandler));

        HytaleServerConfig.TimeoutProfile timeouts = HytaleServer.get().getConfig().getConnectionTimeouts();
        HANDLER_INIT_STAGE_METHOD.invoke(setupHandler, "initial", timeouts.getInitial(), (BooleanSupplier) () -> true);
        setupHandler.registered(null);
        //Universe.get().addPlayer(new NettyChannelConnectionWrapper(hyChannel), "en-us", protocolVersion, authentication, this.viewDistance * 16);
    }

    private final ExecutorService workerPool = Executors.newFixedThreadPool(16);

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
        if (initialized) {
            this.initializedFuture.complete(null);
        }
    }

    public CompletionStage<Void> whenInitialized() {
        return this.initializedFuture;
    }

    public void respawn(double x, double y, double z, float yaw, float pitch) {
        Direction direction = new Direction(yaw, pitch, 0);

        this.respawnSendPackets(x, y, z, direction);

        if (this.readyToPlay)
            this.respawn1(x, y, z, direction);
        else
            this.readyToPlayFuture.thenRunAsync(() -> this.respawn1(x, y, z, direction), this.workerPool);
    }

    public void setReadyToPlay(boolean readyToPlay) {
        this.readyToPlay = readyToPlay;
        if (readyToPlay)
            this.readyToPlayFuture.complete(null);
    }

    private void respawn1(double x, double y, double z, Direction direction) {
        this.getChunkBuffer().sendPendingChunks();

        ClientReady hytaleClientReadyPacket = new ClientReady(false, true);
        this.getHytaleChannel().sendPacket(hytaleClientReadyPacket);

        this.movementStates.idle = true;
        this.movementStates.horizontalIdle = true;
        this.movementStates.onGround = true;

        this.changePlayerMiningSpeed();

        ClientMovement clientMovementPacket = new ClientMovement(
                this.movementStates,
                null,
                new Position(x, y, z),
                direction,
                direction,
                null,
                null,
                new Vector3d(0, 0, 0),
                0,
                null
        );
        this.getHytaleChannel().sendPacket(clientMovementPacket);

        if (!this.isInitialized()) {
            //List<String> message = HyCraft.get().getConfigManager().getMain().getJoinMessage();
            //this.inGameSystemMessage(message, "username", username);
            this.setInitialized(true);
        }
    }

    public void cleanup() {
        if (this.getHytaleChannel() != null && this.getHytaleChannel().isOpen()) {
            NettyUtilWrapper.closeApplicationConnection(this.getHytaleChannel());
        }
        if (this.blockBreakTracker != null) this.blockBreakTracker.cancel();
        this.setHytaleChannel(null);
    }

    protected abstract void respawnSendPackets(double x, double y, double z, Direction direction);

    protected abstract void changePlayerMiningSpeed();

    public void addSpawnedEntity(int id, ENTITY_TYPE entity) {
        spawnedEntities.put(id, entity);
    }

    public boolean isEntitySpawned(int id) {
        return spawnedEntities.containsKey(id);
    }

    public Map<Integer, ENTITY_TYPE> getEntities() {
        return Collections.unmodifiableMap(spawnedEntities);
    }

    public ENTITY_TYPE getSpawnedEntity(int id) {
        return spawnedEntities.get(id);
    }

    public void removeEntities(int[] ids) {
        for (int id : ids) spawnedEntities.remove(id);
    }
}
