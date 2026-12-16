package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.hytale.interaction;

import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.ClientConnection;

import java.util.Map;

public record InteractionContext(ClientConnection<?, ?, ?, ?> connection, Map<String, String> vars) {
}
