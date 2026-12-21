package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.hytale.interface_;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.packets.interface_.ShowEventTitle;
import io.github.bignoobwastaken.hytalecrossplayapi.util.HytaleUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.PacketHandler;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import net.kyori.adventure.text.Component;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetSubtitleTextPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetTitleTextPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetTitlesAnimationPacket;

public class ShowEventTitleHandler implements PacketHandler<ShowEventTitle> {
    @Override
    public void handle(ShowEventTitle packet, MinecraftClientConnection connection) {
        int fadeIn = (int) (packet.fadeInDuration * 20);
        int fadeOut = (int) (packet.fadeOutDuration * 20);
        int duration = (int) (packet.duration * 20);
        FormattedMessage titleMessage = packet.primaryTitle;
        FormattedMessage subtitleMessage = packet.secondaryTitle;

        ClientboundSetTitlesAnimationPacket animationPacket = new ClientboundSetTitlesAnimationPacket(fadeIn, duration, fadeOut);
        connection.getSession().send(animationPacket);

        Component title = null;
        Component subtitle = null;

        if (titleMessage != null)
            title = ServerMessageHandler.recursiveMessage(titleMessage);
        if (subtitleMessage != null)
            subtitle = ServerMessageHandler.recursiveMessage(subtitleMessage);

        if (title != null) {
            ClientboundSetTitleTextPacket titlePacket = new ClientboundSetTitleTextPacket(title);
            connection.getSession().send(titlePacket);
        }

        if (subtitle != null) {
            ClientboundSetSubtitleTextPacket subtitlePacket = new ClientboundSetSubtitleTextPacket(subtitle);
            connection.getSession().send(subtitlePacket);
        }
    }
}
