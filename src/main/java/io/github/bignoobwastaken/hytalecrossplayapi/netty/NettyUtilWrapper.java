package io.github.bignoobwastaken.hytalecrossplayapi.netty;

import com.hypixel.hytale.server.core.io.PacketHandler;
import com.hypixel.hytale.server.core.util.concurrent.ThreadUtil;
import io.netty.channel.Channel;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.kqueue.KQueue;
import io.netty.channel.kqueue.KQueueEventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.util.internal.SystemPropertyUtil;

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

    @Nonnull
    public static EventLoopGroup getEventLoopGroup(String name) {
        return getEventLoopGroup(0, name);
    }

    @Nonnull
    public static EventLoopGroup getEventLoopGroup(int nThreads, String name) {
        if (nThreads == 0) {
            nThreads = Math.max(1, SystemPropertyUtil.getInt("server.io.netty.eventLoopThreads", Runtime.getRuntime().availableProcessors() * 2));
        }
        var factory = ThreadUtil.daemonCounted(name + " - %d");
        if (Epoll.isAvailable()) {
            return new EpollEventLoopGroup(nThreads, factory);
        } else if (KQueue.isAvailable()) {
            return new KQueueEventLoopGroup(nThreads, factory);
        } else {
            return new NioEventLoopGroup(nThreads, factory);
        }
    }

    public static void closeApplicationConnection(Channel channel) {
        channel.close();
    }
}
