package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.*;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import io.github.bignoobwastaken.hytalecrossplayapi.api.ClientConnection;
import io.github.bignoobwastaken.hytalecrossplayapi.manager.other.blockbreak.BlockBreakManager;
import io.github.bignoobwastaken.hytalecrossplayapi.manager.other.blockbreak.BlockBreakTracker;
import io.github.bignoobwastaken.hytalecrossplayapi.manager.other.use.UseManager;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.mapping.MappingRegistry;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.hytale.HytaleClientPacketHandlerRegistry;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.chunk.Chunk;
import io.github.bignoobwastaken.hytalecrossplayapi.api.chunk.ChunkCoordIntPair;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.chunk.ChunkSection;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.entity.Entity;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.gui.ContainerGui;
import io.github.bignoobwastaken.hytalecrossplayapi.util.HytaleUtil;
import io.netty.channel.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.protocol.MinecraftConstants;
import org.geysermc.mcprotocollib.protocol.data.game.command.CommandNode;
import org.geysermc.mcprotocollib.protocol.data.game.entity.attribute.Attribute;
import org.geysermc.mcprotocollib.protocol.data.game.entity.attribute.AttributeType;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.Animation;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.GameMode;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerSpawnInfo;
import org.geysermc.mcprotocollib.protocol.data.game.level.LightUpdateData;
import org.geysermc.mcprotocollib.protocol.data.game.level.block.BlockChangeEntry;
import org.geysermc.mcprotocollib.protocol.data.game.level.block.BlockEntityInfo;
import org.geysermc.mcprotocollib.protocol.data.game.level.event.BreakBlockEventData;
import org.geysermc.mcprotocollib.protocol.data.game.level.event.LevelEventType;
import org.geysermc.mcprotocollib.protocol.data.game.level.notify.GameEvent;
import org.geysermc.mcprotocollib.protocol.data.game.level.notify.RespawnScreenValue;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundCommandsPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundRespawnPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSystemChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundAnimatePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundUpdateAttributesPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundBlockChangedAckPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundPlayerPositionPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.*;

import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.security.*;
import java.util.*;
import java.util.logging.Level;

@Getter
@Setter
public class MinecraftClientConnection extends ClientConnection<ChunkSection, Chunk, Entity, ContainerGui> {
    private String pendingUsername;
    private byte[] pendingVerifyToken;

    private final Session session;

    //private final MinecraftServerAdditionalInfo serverInfo;
    private final HytaleLogger logger;

    private long lastAnimation;

    private Map<String, Long> itemIdsCooldowns = new HashMap<>();

    private final Map<Byte, ModelTransform> tpConfirmations = new HashMap<>();

    private final UseManager useManager = new UseManager() {
        @Override
        public void animate() {
            ClientboundAnimatePacket swingArmPacket = new ClientboundAnimatePacket(MinecraftClientConnection.this.getNetworkId(), Animation.CRITICAL_HIT);
            MinecraftClientConnection.this.getSession().send(swingArmPacket);
        }
    };

    private final BlockBreakManager blockBreakManager = new BlockBreakManager(this) {
        @Override
        public void blockChanged(BlockBreakTracker tracker) {
            BlockChangeEntry blockChangeEntry = new BlockChangeEntry(tracker.position, 0);
            ClientboundBlockUpdatePacket blockUpdatePacket = new ClientboundBlockUpdatePacket(blockChangeEntry);
            MinecraftClientConnection.this.getSession().send(blockUpdatePacket);
        }

        @Override
        protected void blockDestroyed(BlockBreakTracker tracker, com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType blockType) {
            BlockChangeEntry blockChangeEntry = new BlockChangeEntry(tracker.position, 0);
            ClientboundBlockUpdatePacket blockUpdatePacket = new ClientboundBlockUpdatePacket(blockChangeEntry);

            ClientboundBlockChangedAckPacket ackPacket = new ClientboundBlockChangedAckPacket(tracker.sequence);
            int blockStateId = MappingRegistry.INSTANCE.getBlockMapper().getMapping(BlockType.getAssetMap().getIndex(blockType.getId()));
            ClientboundLevelEventPacket levelEventPacket = new ClientboundLevelEventPacket(LevelEventType.from(2001), tracker.position, new BreakBlockEventData(blockStateId));

            MinecraftClientConnection.this.getSession().send(ackPacket);
            MinecraftClientConnection.this.getSession().send(blockUpdatePacket);
            MinecraftClientConnection.this.getSession().send(levelEventPacket);
        }

        @Override
        public void changePlayerMiningSpeed() {
            List<Attribute> properties = new ArrayList<>();
            properties.add(new Attribute(AttributeType.Builtin.BLOCK_BREAK_SPEED, 0.0));

            ClientboundUpdateAttributesPacket packet = new ClientboundUpdateAttributesPacket(MinecraftClientConnection.this.getNetworkId(), properties);
            MinecraftClientConnection.this.getSession().send(packet);
        }
    };

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private final KeyPair keyPair;

    public MinecraftClientConnection(Session session) {
        this.session = session;
        this.logger = HytaleLogger.getLogger();
        //this.serverInfo = serverInfo;
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(1024);
            this.keyPair = generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public String computeConnectionHash(byte[] sharedSecret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            digest.update("".getBytes("ISO_8859_1"));
            digest.update(sharedSecret);
            digest.update(this.keyPair.getPublic().getEncoded());
            return new BigInteger(digest.digest()).toString(16);
        } catch (UnsupportedEncodingException | NoSuchAlgorithmException e) {
            throw new RuntimeException("Failed to compute server hash", e);
        }
    }

    public void disconnect(String reason) {
        this.logger.at(Level.FINE).log(reason);
        this.cleanup();
        MinecraftConnectionMap.INSTANCE.removeProfile(this.getUuid());
        this.session.disconnect(reason);
    }

    public void checkLastCenterChunk(double x, double z) {
        ChunkCoordIntPair newChunk = ChunkCoordIntPair.getChunkCoords(x, z);
        if (newChunk.equals(this.getChunkBuffer().getLastChunkSent())) return;

        ClientboundSetChunkCacheCenterPacket centerChunkPacket = new ClientboundSetChunkCacheCenterPacket(newChunk.x(), newChunk.z());
        this.session.send(centerChunkPacket);
        this.getChunkBuffer().setLastChunkSent(newChunk);
    }

    @Override
    protected void respawnSendPackets(double x, double y, double z, Direction direction) {
        HytaleUtil.MinecraftYawPitch minecraftYawPitch = HytaleUtil.getMinecraftYawPitch(direction);

        if (this.getNextWorldRespawn() != null) {
            PlayerSpawnInfo playerSpawnInfo = new PlayerSpawnInfo(
                    0,
                    Key.key(HytaleUtil.getDimensionName(this.getNextWorldRespawn())),
                    0,
                    GameMode.SURVIVAL,
                    GameMode.SURVIVAL,
                    false,
                    false,
                    null,
                    0,
                    0
            );
            ClientboundRespawnPacket respawnPacket = new ClientboundRespawnPacket(
                    playerSpawnInfo,
                    true,
                    true
            );

            this.session.send(respawnPacket);
            this.setNextWorldRespawn(null);
        }

        ClientboundPlayerPositionPacket positionPacket = new ClientboundPlayerPositionPacket(
                1,
                x, y, z,
                0, 0, 0,
                minecraftYawPitch.mcYaw(), minecraftYawPitch.mcPitch()
        );
        this.session.send(positionPacket);

        ClientboundGameEventPacket minecraftReadyChunksPacket = new ClientboundGameEventPacket(GameEvent.from(13), RespawnScreenValue.from(0));
        this.session.send(minecraftReadyChunksPacket);

        CommandNode[] nodes = MinecraftCommandsConverter.INSTANCE.convertCommandsFromHytaleToMinecraft(this.getPlayerRef());
        ClientboundCommandsPacket commandsPacket = new ClientboundCommandsPacket(nodes, nodes.length - 1);
        this.session.send(commandsPacket);

        ChunkCoordIntPair chunkCoords = ChunkCoordIntPair.getChunkCoords(x, z);
        ClientboundSetChunkCacheCenterPacket centerChunkPacket = new ClientboundSetChunkCacheCenterPacket(chunkCoords.x(), chunkCoords.z());
        this.session.send(centerChunkPacket);
        this.getChunkBuffer().setLastChunkSent(chunkCoords);

        this.setReadyToPlay(true);
    }

    @Override
    protected void changePlayerMiningSpeed() {
        this.getBlockBreakManager().changePlayerMiningSpeed();
    }

    public void inGameSystemMessage(String message, String... vars) {
        if (message == null) return;
        message = parse(message, vars);
        message = colorize(message);
        ClientboundSystemChatPacket messagePacket = new ClientboundSystemChatPacket(Component.text(message), false);
        this.session.send(messagePacket);
    }

    public void inGameSystemMessage(List<String> messages, String... vars) {
        if (messages == null || messages.isEmpty()) return;
        messages.forEach(message -> this.inGameSystemMessage(message, vars));
    }

    public static String parse(String message, String... vars) {
        message = colorize(message);

        for (int i = 0; i < vars.length; i += 2) {
            message = message.replace("{" + vars[i] + "}", vars[i + 1]);
        }

        return message;
    }

    public static String colorize(String message) {
        return message.replaceAll("&([0-9a-fk-or])", "§$1");
    }

    @Override
    protected Channel getChannel() {
        return this.session.getChannel();
    }

    @Override
    protected int yDiffSubChunk(int y) {
        return y + 4;
    }

    @Override
    protected Chunk newChunk(ChunkCoordIntPair chunkCoords) {
        return new Chunk(chunkCoords);
    }

    @Override
    protected void handlePacket(ToClientPacket packet) {
        HytaleClientPacketHandlerRegistry.INSTANCE.handlePacket(packet, this);
    }

    @Override
    protected void sendChunk(Chunk chunk) {
        int worldHeight = 384;
        int sectionsCount = worldHeight / 16;
        int totalSections = sectionsCount + 2;
        BitSet skyY = new BitSet(totalSections);
        BitSet blockY = new BitSet(0);
        BitSet emptySkyY = new BitSet(totalSections);
        BitSet emptyBlockY = new BitSet(totalSections);
        List<byte[]> skyUpdates = new ArrayList<>(sectionsCount);
        List<byte[]> blockUpdates = new ArrayList<>(0);

        for (int i = 0; i < totalSections; i++) {
            if (i == 0 || i == totalSections - 1) emptyBlockY.set(i, true);
            else skyY.set(i, true);
            emptyBlockY.set(i, true);
        }

        for (int i = 0; i < sectionsCount; i++) {
            byte [] a = new byte[2048];
            Arrays.fill(a, (byte) 0xFF);
            skyUpdates.add(a);
        }

        LightUpdateData lightData = new LightUpdateData(
                skyY,
                blockY,
                emptySkyY,
                emptyBlockY,
                skyUpdates,
                blockUpdates
        );

        ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(
                chunk.getChunkCoords().x(),
                chunk.getChunkCoords().z(),
                chunk.getChunkSectionData(),
                new HashMap<>(),
                new BlockEntityInfo[0],
                lightData
        );
        this.session.send(packet);
    }

    @Override
    protected UUID getUuid() {
        return this.session.getFlag(MinecraftConstants.PROFILE_KEY).getId();
    }

    @Override
    protected String getUsername() {
        return this.session.getFlag(MinecraftConstants.PROFILE_KEY).getName();
    }

}
