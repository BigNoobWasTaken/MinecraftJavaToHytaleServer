package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.hytale.interface_;

import com.hypixel.hytale.protocol.packets.interface_.Notification;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import io.github.bignoobwastaken.hytalecrossplayapi.util.ItemUtil;
import io.github.bignoobwastaken.hytalecrossplayapi.util.LanguageUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.PacketHandler;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetActionBarTextPacket;

import java.awt.*;

public class NotificationHandler implements PacketHandler<Notification> {
    @Override
    public void handle(Notification packet, MinecraftClientConnection connection) {
        TextComponent.Builder message = Component.text();

        if (packet.item != null) {
            Item itemConfig = ItemUtil.getItemConfig(packet.item.itemId);
            String itemId = packet.item.itemId;
            int quantity = packet.item.quantity;
            String name = LanguageUtil.getMessage(itemConfig.getTranslationKey());
            message.append(
                    Component.text(quantity),
                    Component.text(' '),
                    Component.text(name),
                    Component.text('.')
            );

            ClientboundSetActionBarTextPacket actionBarPacket = new ClientboundSetActionBarTextPacket(message.build());
            connection.getSession().send(actionBarPacket);
            return;
        }

        if (packet.message != null) {
            message.append(ServerMessageHandler.recursiveMessage(packet.message));
            message.append(Component.text(' '));
        }

        if (packet.secondaryMessage != null) {
            message.append(ServerMessageHandler.recursiveMessage(packet.secondaryMessage));
            message.append(Component.text(' '));
        }

        ClientboundSetActionBarTextPacket actionBarPacket = new ClientboundSetActionBarTextPacket(message.build());
        connection.getSession().send(actionBarPacket);
    }
}
