package io.github.bignoobwastaken.hytalecrossplayapi.manager.hytale.interaction;

import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;

import java.util.List;

public record InteractionExtractorResponse(Interaction interaction, List<String> interactionPath) {
}
