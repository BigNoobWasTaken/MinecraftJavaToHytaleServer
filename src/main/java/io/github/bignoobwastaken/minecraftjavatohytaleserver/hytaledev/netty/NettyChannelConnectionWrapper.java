package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty;

import com.google.common.flogger.LazyArgs;
import com.hypixel.hytale.common.util.FormatUtil;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.NetworkChannel;
import com.hypixel.hytale.protocol.ToClientPacket;
import com.hypixel.hytale.protocol.io.ChannelConnection;
import com.hypixel.hytale.protocol.io.ConnectionHandler;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.connection.DisconnectType;
import com.hypixel.hytale.protocol.packets.connection.QuicApplicationErrorCode;
import com.hypixel.hytale.protocol.packets.connection.ServerDisconnect;
import com.hypixel.hytale.server.core.io.PacketHandler;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.util.AttributeKey;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.net.SocketAddress;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;

public record NettyChannelConnectionWrapper(Channel channel) implements ChannelConnection {
    private static final HytaleLogger LOGIN_TIMING_LOGGER = HytaleLogger.get("LoginTiming");
    private static final AttributeKey<ScheduledFuture<?>> STAGE_TIMEOUT_KEY = AttributeKey.newInstance("STAGE_TIMEOUT");
    private static final AttributeKey<Long> LOGIN_START_KEY = AttributeKey.newInstance("LOGIN_START");

    @Override
    public void flush() {
        this.channel.flush();
    }

    @Override
    public void write(ToClientPacket packet) {
        this.channel.write(packet, this.channel.voidPromise());
    }

    @Override
    public void writeAndFlush(ToClientPacket packet) {
        this.channel.writeAndFlush(packet, this.channel.voidPromise());
    }

    @Override
    public void write(ToClientPacket[] packets) {
        this.channel.write(packets, this.channel.voidPromise());
    }

    @Override
    public void writeAndFlush(ToClientPacket[] packets) {
        this.channel.writeAndFlush(packets, this.channel.voidPromise());
    }

    @Override
    public boolean isActive() {
        return this.channel.isActive();
    }

    @Override
    public boolean isWritable() {
        return this.channel.isWritable();
    }

    @Override
    public SocketAddress remoteAddress() {
        return this.channel.remoteAddress();
    }

    @Override
    public String formatRemoteAddress() {
        return this.channel.remoteAddress().toString();
    }

    @Override
    public void disconnect(@NonNull FormattedMessage message) {
        channel
                .writeAndFlush(new ServerDisconnect(message, DisconnectType.Disconnect))
                .addListener((ChannelFutureListener) future -> channel.close());
    }

    @Override
    public @Nullable PacketStatsRecorder getPacketStatsRecorder() {
        return null;
    }

    @Override
    public @Nullable String getSniHostname() {
        return null;
    }

    @Override
    public boolean isFromSameOrigin(ChannelConnection other) {
        return this.remoteAddress().equals(other.remoteAddress());
    }

    @Override
    public void execute(Runnable runnable) {
        this.channel.eventLoop().execute(runnable);
    }

    @Override
    public X509Certificate getClientCertificate() {
        return null;
    }

    @Override
    public void initTimeoutContext(@NonNull String stage, @NonNull String identifier) {
        TimeoutContextWrapper.init(this.channel, stage, identifier);
    }

    @Override
    public void updateTimeoutContext(@NonNull String stage, @NonNull String identifier) {
        TimeoutContextWrapper.update(this.channel, stage, identifier);
    }

    @Override
    public void updateTimeoutContext(@NonNull String stage) {
        TimeoutContextWrapper.update(this.channel, stage);
    }

    @Override
    public void setPacketTimeout(@NonNull Duration timeout) {
        channel.attr(ProtocolUtilWrapper.PACKET_TIMEOUT_KEY).set(timeout);
    }

    @Override
    public void clearPacketTimeout() {
        channel.attr(ProtocolUtilWrapper.PACKET_TIMEOUT_KEY).set(null);
    }

    @Override
    public void setStageTimeout(@NonNull String stage, @NonNull Duration timeout, @NonNull BooleanSupplier condition, @NonNull Runnable onTimeout) {
        var existing = channel.attr(STAGE_TIMEOUT_KEY).get();
        if (existing != null) existing.cancel(false);

        this.logConnectionTimings("Entering stage '" + stage + "'", Level.FINEST);

        long timeoutMillis = timeout.toMillis();
        var task = channel.eventLoop().schedule(() -> {
            if (!channel.isOpen()) return;
            if (!condition.getAsBoolean()) {
                var context = channel.attr(TimeoutContextWrapper.KEY).get();
                String duration = context != null
                        ? FormatUtil.nanosToString(System.nanoTime() - context.connectionStartNs())
                        : "unknown";
                HytaleLogger.getLogger().at(Level.WARNING).log("Stage timeout for %s at stage '%s' after %s connected",
                        context != null ? context.playerIdentifier() : "unknown", stage, duration);
                onTimeout.run();
            }
        }, timeoutMillis, TimeUnit.MILLISECONDS);
        channel.attr(STAGE_TIMEOUT_KEY).set(task);
    }

    @Override
    public void clearStageTimeout() {
        var existing = channel.attr(STAGE_TIMEOUT_KEY).get();
        if (existing != null) existing.cancel(false);
    }

    @Override
    public void logConnectionTimings(@NonNull String message, @NonNull Level level) {
        long now = System.nanoTime();
        var context = channel.attr(TimeoutContextWrapper.KEY).get();
        String identifier = context != null ? context.playerIdentifier() : channel.remoteAddress().toString();

        Long before = channel.attr(LOGIN_START_KEY).getAndSet(now);
        if (before == null) {
            LOGIN_TIMING_LOGGER.at(level).log("[%s] %s", identifier, message);
        } else {
            final long delta = now - before;
            LOGIN_TIMING_LOGGER.at(level).log("[%s] %s took %s", identifier, message, LazyArgs.lazy(() -> FormatUtil.nanosToString(delta)));
        }
    }

    @Override
    public @NonNull CompletableFuture<Void> setupAuxiliaryChannels(@NonNull ConnectionHandler handler, @NonNull BiConsumer<NetworkChannel, ChannelConnection> onChannelReady) {
        onChannelReady.accept(NetworkChannel.WorldMap, this);
        onChannelReady.accept(NetworkChannel.Chunks, this);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void setChannelHandler(@NonNull ConnectionHandler handler) {
        NettyUtilWrapper.setChannelHandler(this.channel, (PacketHandler) handler);
    }

    @Override
    public void closeConnection() {
        channel.close();
    }

    @Override
    public void closeApplicationConnection() {
        channel.close();
    }

    @Override
    public void closeApplicationConnection(@NonNull QuicApplicationErrorCode errorCode) {
        channel.close();
    }

    @Override
    public void closeApplicationConnection(@NonNull QuicApplicationErrorCode errorCode, @NonNull FormattedMessage reason) {
        channel.close();
    }

    @Override
    public void updateStreamPriority(int urgency, boolean incremental) {

    }
}
