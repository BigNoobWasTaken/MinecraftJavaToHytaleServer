package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.inventory;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.packets.inventory.UpdatePlayerInventory;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.windows.ItemContainerWindow;
import com.hypixel.hytale.server.core.entity.entities.player.windows.Window;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.ClientConnection;

import javax.annotation.Nullable;

public abstract class InventoryManagerImpl {
    private static final String EMPTY_ITEM_KEY = "Empty";

    protected InventoryManagerImpl() {}

    @Nullable
    protected static ItemContainer getSectionById(ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, int sectionId) {
        if (sectionId >= 0) {
            Player playerComponent = store.getComponent(ref, Player.getComponentType());
            if (playerComponent != null) {
                Window window = playerComponent.getWindowManager().getWindow(sectionId);
                if (window instanceof ItemContainerWindow itemContainerWindow) {
                    return itemContainerWindow.getItemContainer();
                }
            }
            return null;
        }
        ComponentType<EntityStore, ? extends InventoryComponent> type = InventoryComponent.getComponentTypeById(sectionId);
        if (type == null) return null;
        InventoryComponent component = store.getComponent(ref, type);
        return component != null ? component.getInventory() : null;
    }

    protected void clearCursor(InventoryCursor cursor) {
        cursor.heldItem = null;
        cursor.lastClickedSection = -1;
        cursor.lastClickedSlot = -1;
        cursor.itemSlot = -1;
    }

    public void resyncInventory(ClientConnection<?, ?, ?, ?> connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref) {
        InventoryComponent.Storage storage = store.getComponent(ref, InventoryComponent.Storage.getComponentType());
        InventoryComponent.Armor armor = store.getComponent(ref, InventoryComponent.Armor.getComponentType());
        InventoryComponent.Hotbar hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        InventoryComponent.Utility utility = store.getComponent(ref, InventoryComponent.Utility.getComponentType());
        InventoryComponent.Tool tools = store.getComponent(ref, InventoryComponent.Tool.getComponentType());
        InventoryComponent.Backpack backpack = store.getComponent(ref, InventoryComponent.Backpack.getComponentType());
        InventoryComponent.AbilitySlots abilitySlots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        InventoryComponent.RuneBag runeBag = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());

        assert storage != null;
        assert armor != null;
        assert hotbar != null;
        assert utility != null;
        assert tools != null;
        assert backpack != null;
        assert abilitySlots != null;
        assert runeBag != null;
        UpdatePlayerInventory packet = new UpdatePlayerInventory(
                storage.getInventory().toPacket(),
                armor.getInventory().toPacket(),
                hotbar.getInventory().toPacket(),
                utility.getInventory().toPacket(),
                tools.getInventory().toPacket(),
                backpack.getInventory().toPacket(),
                abilitySlots.getInventory().toPacket(),
                runeBag.getInventory().toPacket()
        );

        this.handlePacket(packet, connection);
    }

    protected abstract void handlePacket(UpdatePlayerInventory packet, ClientConnection<?, ?, ?, ?> connection);

    protected record HytaleSlot(int sectionId, int slotId) {
    }

    protected static HytaleSlot newHytaleSlot(int sectionId, int slotId) {
        return new HytaleSlot(sectionId, slotId);
    }

    protected static boolean isHytaleItemEmpty(ItemStack item) {
        return item == null || item.getItemId().equals(EMPTY_ITEM_KEY);
    }
}
