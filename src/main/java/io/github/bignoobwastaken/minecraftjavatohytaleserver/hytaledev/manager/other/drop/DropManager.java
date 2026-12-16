package io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.drop;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.ClientConnection;

public class DropManager {
    public static void handleItemDrop(ClientConnection connection, boolean itemStack) {
        Ref<EntityStore> ref = connection.getPlayerRef().getReference();
        assert ref != null;
        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();

        world.execute(() -> {
            ItemStack hand = InventoryComponent.getItemInHand(store, ref);
            if (hand == null || hand.isEmpty()) return;

            InventoryComponent.Hotbar hotbarComponent = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
            if (hotbarComponent == null) return;

            int quantity = itemStack ? hand.getQuantity(): 1;
            int slotId = hotbarComponent.getActiveSlot();

            DropItemStack packet = new DropItemStack(InventoryComponent.HOTBAR_SECTION_ID, slotId, quantity);
            connection.getHytaleChannel().sendPacket(packet);
        });
    }
}
