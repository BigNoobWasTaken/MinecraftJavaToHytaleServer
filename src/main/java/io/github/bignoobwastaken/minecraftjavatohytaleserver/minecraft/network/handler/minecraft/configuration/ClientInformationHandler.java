package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.configuration;

import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.PacketHandler;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundClientInformationPacket;

public class ClientInformationHandler implements PacketHandler<ServerboundClientInformationPacket> {
    @Override
    public void handle(ServerboundClientInformationPacket packet, MinecraftClientConnection connection) {
        connection.setViewDistance(Math.min(packet.getRenderDistance(), 16));

        if (connection.getHytaleChannel() == null) return;
        ViewRadius viewRadiusPacket = new ViewRadius(connection.getViewDistance()*16);
        connection.getHytaleChannel().sendPacket(viewRadiusPacket);
    }
}
