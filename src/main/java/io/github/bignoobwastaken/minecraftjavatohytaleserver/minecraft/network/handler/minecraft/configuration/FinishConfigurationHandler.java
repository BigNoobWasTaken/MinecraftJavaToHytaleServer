package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.configuration;

import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.PacketHandler;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import org.geysermc.mcprotocollib.protocol.packet.configuration.serverbound.ServerboundFinishConfigurationPacket;

public class FinishConfigurationHandler implements PacketHandler<ServerboundFinishConfigurationPacket> {
    @Override
    public void handle(ServerboundFinishConfigurationPacket packet, MinecraftClientConnection connection) {
        connection.createHytalePlayer();
    }
}
