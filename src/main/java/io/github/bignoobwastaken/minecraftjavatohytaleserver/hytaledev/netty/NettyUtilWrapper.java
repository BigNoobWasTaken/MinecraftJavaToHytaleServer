package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty;

import com.hypixel.hytale.server.core.io.PacketHandler;
import io.netty.channel.Channel;

import javax.annotation.Nonnull;

public class NettyUtilWrapper {
    public static final String HANDLER = "handler";

    static void setChannelHandler(@Nonnull Channel channel, @Nonnull PacketHandler packetHandler) {
        // TODO: Prevent race condition between replacing handler and calling PacketHandler#unregistered and PacketHandler#registered
        var newHandler = new PlayerChannelHandlerWrapper(packetHandler);

        PacketHandler oldPlayerConnection = null;
        var existingHandler = channel.pipeline().get(HANDLER);
        if (existingHandler != null) {
            channel.pipeline().replace(HANDLER, HANDLER, newHandler);
            if (existingHandler instanceof PlayerChannelHandlerWrapper playerHandler) {
                oldPlayerConnection = playerHandler.getHandler();
                oldPlayerConnection.unregistered(packetHandler);
            }
        } else {
            // Server-initiated streams may not have a "handler" entry yet
            channel.pipeline().addLast(HANDLER, newHandler);
        }

        packetHandler.registered(oldPlayerConnection);
    }

    public static void closeApplicationConnection(Channel channel) {
        channel.close();
    }
}
