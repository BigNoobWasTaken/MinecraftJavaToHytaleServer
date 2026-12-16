package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty;

import com.hypixel.hytale.protocol.ToServerPacket;
import com.hypixel.hytale.server.core.io.PacketHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

public class PlayerChannelHandlerWrapper extends ChannelInboundHandlerAdapter {
    private final PacketHandler handler;

    public PlayerChannelHandlerWrapper(PacketHandler handler) {
        this.handler = handler;
    }

    public PacketHandler getHandler() {
        return handler;
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        ctx.channel().attr(ProtocolUtilWrapper.HANDLES_PACKET_KEY).set(handler::handlesPacket);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        handler.logCloseMessage();
        handler.closed(ctx.channel().attr(ProtocolUtilWrapper.STREAM_CHANNEL_KEY).get());
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!ctx.channel().isActive()) {
            return;
        }
        handler.handle((ToServerPacket) msg);
    }
}
