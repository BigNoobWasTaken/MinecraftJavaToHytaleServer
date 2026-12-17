package io.github.bignoobwastaken.hytalecrossplayapi.netty;

import com.hypixel.hytale.protocol.NetworkChannel;
import io.netty.util.AttributeKey;

import java.time.Duration;
import java.util.function.IntPredicate;

public class ProtocolUtilWrapper {
    public static final AttributeKey<NetworkChannel> STREAM_CHANNEL_KEY = AttributeKey.newInstance("MC_JAVA_STREAM_CHANNEL_ID");

    /**
     * Channel attribute for packet timeout duration.
     * Set by the server, read by PacketDecoder to enforce timeouts.
     */
    public static final AttributeKey<Duration> PACKET_TIMEOUT_KEY = AttributeKey.newInstance("MC_JAVA_PACKET_TIMEOUT");

    /**
     * Channel attribute that tests if the current handler accepts a packet ID.
     * Set by the server's pipeline handlers, read by PacketDecoder before it buffers the payload.
     */
    public static final AttributeKey<IntPredicate> HANDLES_PACKET_KEY = AttributeKey.newInstance("MC_JAVA_HANDLES_PACKET");

    private ProtocolUtilWrapper() {}
}
