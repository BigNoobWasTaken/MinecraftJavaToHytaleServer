package io.github.bignoobwastaken.hytalecrossplayapi.manager.hytale.interaction;

import io.github.bignoobwastaken.hytalecrossplayapi.api.ClientConnection;

import java.util.Map;

public record InteractionContext(ClientConnection<?, ?, ?, ?> connection, Map<String, String> vars) {
}
