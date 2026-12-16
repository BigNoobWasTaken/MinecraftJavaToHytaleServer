package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.netty;

import io.netty.channel.Channel;
import io.netty.util.AttributeKey;

import javax.annotation.Nonnull;

public record TimeoutContextWrapper(
        @Nonnull String stage,
        long connectionStartNs,
        @Nonnull String playerIdentifier
) {
    public static final AttributeKey<TimeoutContextWrapper> KEY = AttributeKey.newInstance("TIMEOUT_CONTEXT");

    /**
     * Initializes the timeout context for a new connection.
     * Call this once in InitialPacketHandler.registered0().
     *
     * @param channel    The channel to set the context on.
     * @param stage      The initial stage name.
     * @param identifier The player identifier (typically remote address at this point).
     */
    public static void init(@Nonnull Channel channel, @Nonnull String stage, @Nonnull String identifier) {
        channel.attr(KEY).set(new TimeoutContextWrapper(stage, System.nanoTime(), identifier));
    }

    /**
     * Updates the timeout context with a new stage and identifier.
     * Preserves the original connection start time.
     *
     * @param channel    The channel to update.
     * @param stage      The new stage name.
     * @param identifier The new player identifier.
     * @throws IllegalStateException if the context has not been initialized.
     */
    public static void update(@Nonnull Channel channel, @Nonnull String stage, @Nonnull String identifier) {
        var existing = get(channel);
        channel.attr(KEY).set(new TimeoutContextWrapper(stage, existing.connectionStartNs, identifier));
    }

    /**
     * Updates the timeout context with a new stage, keeping the existing identifier.
     * Preserves the original connection start time.
     *
     * @param channel The channel to update.
     * @param stage   The new stage name.
     * @throws IllegalStateException if the context has not been initialized.
     */
    public static void update(@Nonnull Channel channel, @Nonnull String stage) {
        var existing = get(channel);
        channel.attr(KEY).set(new TimeoutContextWrapper(stage, existing.connectionStartNs, existing.playerIdentifier));
    }

    /**
     * Gets the TimeoutContext from a channel, throwing if not set.
     *
     * @param channel The channel to get the context from.
     * @return The TimeoutContext, never null.
     * @throws IllegalStateException if the context has not been initialized.
     */
    @Nonnull
    public static TimeoutContextWrapper get(@Nonnull Channel channel) {
        var context = channel.attr(KEY).get();
        if (context == null) {
            throw new IllegalStateException("TimeoutContext not initialized - this indicates a bug in the connection flow");
        }
        return context;
    }
}
