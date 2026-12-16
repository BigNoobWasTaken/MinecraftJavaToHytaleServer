package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.manager.gui;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.packets.window.CloseWindow;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.gui.ContainerGui;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.item.ItemStackUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.manager.inventory.InventoryManager;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import net.kyori.adventure.text.Component;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerAction;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerActionType;
import org.geysermc.mcprotocollib.protocol.data.game.item.ItemStack;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerClosePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerSetContentPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundOpenScreenPacket;

import java.util.Collections;
import java.util.Map;

public class GuiManager {
    public static final GuiManager INSTANCE = new GuiManager();
    private GuiManager() {}

    public void sendGuiPackets(MinecraftClientConnection connection, int id) {
        ContainerGui gui = connection.getOpenedGui().get(id);
        ClientboundOpenScreenPacket packet = new ClientboundOpenScreenPacket(id, gui.getType(), Component.text(gui.getTitle()));
        ClientboundContainerSetContentPacket contentPacket = new ClientboundContainerSetContentPacket(id, 0, itemsToList(gui.getItems()), ItemStackUtil.EMPTY);

        connection.getSession().send(packet);
        connection.getSession().send(contentPacket);
    }

    public void onCloseGui(MinecraftClientConnection connection, int id) {
        onCloseGui(connection, id, true);
    }

    public void onCloseGui(MinecraftClientConnection connection, int id, boolean triggerOnClose) {
        ContainerGui gui = connection.getOpenedGui().remove(id);
        if (gui == null) return;
        if (triggerOnClose) {
            CloseWindow packet = new CloseWindow(id);
            connection.getHytaleChannel().sendPacket(packet);
        }
    }

    public void closeGui(MinecraftClientConnection connection, int id) {
        closeGui(connection, id, true);
    }

    public void closeGui(MinecraftClientConnection connection, int id, boolean triggerOnClose) {
        onCloseGui(connection, id, triggerOnClose);
        ClientboundContainerClosePacket packet = new ClientboundContainerClosePacket(id);
        connection.getSession().send(packet);
    }

    public void clickGui(MinecraftClientConnection connection, int id, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, int slot, ContainerActionType mode, ContainerAction button) {
        ContainerGui gui = connection.getOpenedGui().get(id);
        if (gui == null) {
            closeGui(connection, id);
            InventoryManager.INSTANCE.resyncInventory(connection, store, ref);
            return;
        }

        boolean cancel = gui.onClick(connection, slot, mode);

        if (cancel) {
            InventoryManager.INSTANCE.resyncInventory(connection, store, ref);
            sendGuiPackets(connection, id);
            return;
        }

        InventoryManager.INSTANCE.handleContainerClick(connection, store, ref, (short) slot, button, mode, id, gui.getGuiSlotCount());
    }

    public ItemStack[] itemsToList(Map<Integer, ItemStack> items) {
        int max = Collections.max(items.keySet());

        ItemStack[] list = new ItemStack[max];
        items.forEach((id, item) -> list[id] = item);

        return list;
    }
}
