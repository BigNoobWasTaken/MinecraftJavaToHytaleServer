package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player;

import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.arguments.system.AbstractOptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.Argument;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgumentType;
import net.kyori.adventure.key.Key;
import org.geysermc.mcprotocollib.protocol.data.game.command.CommandNode;
import org.geysermc.mcprotocollib.protocol.data.game.command.CommandParser;
import org.geysermc.mcprotocollib.protocol.data.game.command.CommandType;
import org.geysermc.mcprotocollib.protocol.data.game.command.properties.CommandProperties;
import org.geysermc.mcprotocollib.protocol.data.game.command.properties.DoubleProperties;
import org.geysermc.mcprotocollib.protocol.data.game.command.properties.FloatProperties;
import org.geysermc.mcprotocollib.protocol.data.game.command.properties.IntegerProperties;

import java.util.*;

public class MinecraftCommandsConverter {
    public static final MinecraftCommandsConverter INSTANCE = new MinecraftCommandsConverter();

    private static final Map<String, AbstractCommand> COMMAND_REGISTRATION = HytaleServer.get().getCommandManager().getCommandRegistration();

    private MinecraftCommandsConverter() {}

    public CommandNode[] convertCommandsFromHytaleToMinecraft(CommandSender sender) {
        List<CommandNode> nodes = new ArrayList<>();

        Set<Integer> childInt = new HashSet<>();
        Map<AbstractCommand, Integer> cmdIndex = new IdentityHashMap<>();
        for (AbstractCommand command: COMMAND_REGISTRATION.values().stream().filter(cmd -> cmd.hasPermission(sender)).toList()) {
            if (command.getName() == null) continue;
            int idx = buildCommandNode(nodes, command, cmdIndex);
            childInt.add(idx);
            for (String alias : command.getAliases())
                childInt.add(buildAliasNode(nodes, alias, idx));
        };
        CommandNode commandNode = new CommandNode(
                CommandType.ROOT,
                false,
                false,
                childInt.stream().mapToInt(Integer::intValue).toArray(),
                OptionalInt.empty(),
                null,
                null,
                null,
                null
        );
        nodes.add(commandNode);
        return nodes.toArray(new CommandNode[0]);
    }

    private int buildCommandNode(List<CommandNode> nodes, AbstractCommand command, Map<AbstractCommand, Integer> cmdIndex) {
        Set<Integer> childInt = new HashSet<>();
        for (AbstractCommand sub: command.getSubCommands().values()) {
            if (sub.getName() == null) continue;
            int subIdx = buildCommandNode(nodes, sub, cmdIndex);
            childInt.add(subIdx);

            for (String alias : sub.getAliases())
                childInt.add(buildAliasNode(nodes, alias, subIdx));
        }

//        Integer nextArg = null;
//        for (RequiredArg<?> arg : command.getRequiredArguments().reversed())
//            nextArg = buildArgumentNode(nodes, arg, nextArg);
//        if (nextArg != null)
//            childInt.add(nextArg);
//        for (Map.Entry<String, AbstractOptionalArg<?, ?>> arg : command.getOptionalArguments().entrySet())
//            childInt.add(buildArgumentNode(nodes, arg.getValue(), subIdx));

        CommandNode node = new CommandNode(
                CommandType.LITERAL,
                childInt.isEmpty(),
                false,
                childInt.stream().mapToInt(Integer::intValue).toArray(),
                OptionalInt.empty(),
                command.getName(),
                null,
                null,
                null

        );
        int index = nodes.size();
        nodes.add(node);
        cmdIndex.put(command, index);
        return index;
    }

    private int buildAliasNode(List<CommandNode> nodes, String alias, int redirectTo) {
        CommandNode node = new CommandNode(
                CommandType.LITERAL,
                false,
                true,
                new int[0],
                OptionalInt.of(redirectTo),
                alias,
                null,
                null,
                null

        );
        int index = nodes.size();
        nodes.add(node);
        return index;
    }

    private <T> int buildArgumentNode(List<CommandNode> nodes, Argument<?, T> arg, Integer nextArgId) {
        CommandParser parser = getParser(arg.getArgumentType());
        String description = arg.getDescription();
        assert parser != null;
        assert description != null;
        CommandNode node = new CommandNode(
                CommandType.ARGUMENT,
                nextArgId == null,
                true,
                nextArgId == null ? new int[0] : new int[] {nextArgId},
                OptionalInt.empty(),
                arg.getName(),
                parser,
                null,
                null
        );
        int index = nodes.size();
        nodes.add(node);
        return index;
    }

    private <T> CommandParser getParser(ArgumentType<T> types) {
        if (types == ArgTypes.BOOLEAN) return CommandParser.BOOL;
        if (types == ArgTypes.FLOAT) return CommandParser.FLOAT;
        if (types == ArgTypes.DOUBLE) return CommandParser.DOUBLE;
        if (types == ArgTypes.INTEGER) return CommandParser.INTEGER;
        if (types == ArgTypes.STRING) return CommandParser.STRING;
        if (types == ArgTypes.GREEDY_STRING) return CommandParser.STRING;
        if (types == ArgTypes.GAME_PROFILE_LOOKUP) return CommandParser.GAME_PROFILE;
        if (types == ArgTypes.GAME_PROFILE_LOOKUP_ASYNC) return CommandParser.GAME_PROFILE;
        if (types == ArgTypes.VECTOR3I) return CommandParser.VEC3;
        if (types == ArgTypes.VECTOR2I) return CommandParser.VEC2;
        if (types == ArgTypes.COLOR) return CommandParser.COLOR;
        if (types == ArgTypes.INT_RANGE) return CommandParser.INT_RANGE;
        if (types == ArgTypes.GAME_MODE) return CommandParser.GAMEMODE;
        if (types == ArgTypes.UUID) return CommandParser.UUID;
        if (types == ArgTypes.PLAYER_UUID) return CommandParser.UUID;
        return CommandParser.STRING;
    }
}
