package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.hytale.interface_;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.util.MessageUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.PacketHandler;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSystemChatPacket;

import java.util.logging.Level;

public class ServerMessageHandler implements PacketHandler<ServerMessage> {
    @Override
    public void handle(ServerMessage packet, MinecraftClientConnection connection) {
        ClientboundSystemChatPacket clientboundSystemChatPacket = new ClientboundSystemChatPacket(recursiveMessage(packet.message), false);
        connection.getSession().send(clientboundSystemChatPacket);
    }

    public static Component recursiveMessage(FormattedMessage message) {
        TextComponent.Builder component = Component.text();
        component.decoration(TextDecoration.BOLD, TextDecoration.State.byBoolean(message.bold));
        component.decoration(TextDecoration.ITALIC, TextDecoration.State.byBoolean(message.italic));
        component.decoration(TextDecoration.UNDERLINED, TextDecoration.State.byBoolean(message.underlined));
        component.decoration(TextDecoration.STRIKETHROUGH, TextDecoration.State.byBoolean(message.strikethrough));

        if (message.rawText != null)
            component.content(message.rawText);

        if (message.messageId != null) {
            String translation = I18nModule.get().getMessage("en-US", message.messageId);
            if (translation == null) translation = "";

            component.content(MessageUtil.formatText(
                    translation,
                    message.params,
                    message.messageParams
            ));
        }
        if (message.color != null)
            component.color(TextColor.fromCSSHexString(message.color));

        if (message.children != null)
            for (FormattedMessage child : message.children)
                component.append(recursiveMessage(child));

        return component.build();
    }
}
