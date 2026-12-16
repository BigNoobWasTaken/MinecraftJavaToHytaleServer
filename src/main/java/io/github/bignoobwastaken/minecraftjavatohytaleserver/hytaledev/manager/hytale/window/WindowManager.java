package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.hytale.window;

import com.hypixel.hytale.protocol.InventorySection;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.gui.ContainerGui;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.item.ItemStackUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.manager.gui.GuiManager;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import org.geysermc.mcprotocollib.protocol.data.game.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class WindowManager {
    private static final WindowManager INSTANCE = new WindowManager();
    public static WindowManager get() { return INSTANCE; }

    public void openContainer(int id, MinecraftClientConnection connection, InventorySection inventory) {
        Map<Integer, ItemStack> items = new HashMap<>();
        assert inventory.items != null;
        inventory.items.forEach((itemId, itemMetadata) -> items.put(itemId, ItemStackUtil.fromHytale(itemMetadata)));
        ContainerGui gui = new ContainerGui("Chest", inventory.capacity, items);
        connection.getOpenedGui().put(id, gui);
        GuiManager.INSTANCE.sendGuiPackets(connection, id);
    }

    public void updateContainer(int id, MinecraftClientConnection connection, InventorySection inventory) {
        ContainerGui gui = connection.getOpenedGui().get(id);
        gui.clearItems();
        assert inventory.items != null;
        inventory.items.forEach((slot, hytaleItem) -> gui.getItems().put(slot, ItemStackUtil.fromHytale(hytaleItem)));
        GuiManager.INSTANCE.sendGuiPackets(connection, id);
    }
}
