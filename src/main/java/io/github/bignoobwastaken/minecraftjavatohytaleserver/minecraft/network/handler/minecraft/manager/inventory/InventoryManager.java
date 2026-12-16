package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.manager.inventory;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.SmartMoveType;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.protocol.packets.inventory.MoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SmartMoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.UpdatePlayerInventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.api.ClientConnection;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.inventory.InventoryCursor;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.other.inventory.InventoryManagerImpl;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.hytale.HytaleClientPacketHandlerRegistry;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.*;

public class InventoryManager extends InventoryManagerImpl {
    public static InventoryManager INSTANCE = new InventoryManager();

    private InventoryManager() {}

    @Override
    protected void handlePacket(UpdatePlayerInventory packet, ClientConnection<?, ?, ?, ?> connection) {
        if (connection instanceof MinecraftClientConnection connection1)
            HytaleClientPacketHandlerRegistry.INSTANCE.handlePacket(packet, connection1);
    }

    public void handleClick(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short slot, ContainerAction button, ContainerActionType mode) {
        handleContainerClick(connection, store, ref, slot, button, mode, null, 9);
    }

    public void handleContainerClick(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short slot, ContainerAction button, ContainerActionType mode, Integer containerId, int guiSlotCount) {
        if (mode.equals(ContainerActionType.SPREAD_ITEM)) {
            if (slot == -999) return;
            mode = ContainerActionType.CLICK_ITEM;
            if (button.getId() == 1) button = ClickItemAction.LEFT_CLICK;
            else if (button.getId() == 5) button = ClickItemAction.RIGHT_CLICK;
        }

        if (slot == -999) {
            handleClickOutside(connection, store, ref);
            return;
        }

        switch (mode) {
            case CLICK_ITEM -> handleNormalClick(connection, store, ref, slot, (ClickItemAction) button, containerId, guiSlotCount);
            case SHIFT_CLICK_ITEM -> handleShiftClick(connection, store, ref, slot, containerId, guiSlotCount);
            case MOVE_TO_HOTBAR_SLOT -> handleNumberKey(connection, store, ref, slot, (MoveToHotbarAction) button, containerId, guiSlotCount);
            case DROP_ITEM -> handleDrop(connection, store, ref, slot, (DropItemAction) button, containerId, guiSlotCount);
            case FILL_STACK -> handleDoubleClick(connection, store, ref, slot, containerId, guiSlotCount);
        }
    }

    private void handleClickOutside(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref) {
        InventoryCursor cursor = connection.getCursor();
        if (cursor.heldItem == null) return;

        resyncInventory(connection, store, ref);
    }

    private void handleNormalClick(MinecraftClientConnection connection, short mcSlot, HytaleSlot hytaleSlot, ItemStack slotItem, boolean rightClick) {
        InventoryCursor cursor = connection.getCursor();
        boolean slotEmpty = isHytaleItemEmpty(slotItem);
        boolean cursorEmpty = cursor.heldItem == null;

        if (cursorEmpty && !slotEmpty) {
            int totalQuantity = slotItem.getQuantity();
            int pickUpAmount = Math.ceilDiv(totalQuantity, 2);

            cursor.heldItem = (rightClick) ? slotItem.withQuantity(pickUpAmount) : slotItem;
            cursor.lastClickedSection = hytaleSlot.sectionId();
            cursor.lastClickedSlot = hytaleSlot.slotId();
            cursor.itemSlot = mcSlot;
            return;
        }

        if (!cursorEmpty) {
            if (slotEmpty) {
                MoveItemStack movePacket = new MoveItemStack(
                        cursor.lastClickedSection, cursor.lastClickedSlot,
                        cursor.heldItem.getQuantity(),
                        hytaleSlot.sectionId(), hytaleSlot.slotId()
                );
                connection.getHytaleChannel().sendPacket(movePacket);
                clearCursor(cursor);
            } else  {
                boolean sameType = cursor.heldItem.getItemId().equals(slotItem.getItemId());

                if (sameType) {
                    int total = cursor.heldItem.getQuantity() + slotItem.getQuantity();
                    int maxStack = cursor.heldItem.getItem().getMaxStack();

                    if (total <= maxStack) {
                        MoveItemStack movePacket = new MoveItemStack(
                                cursor.lastClickedSection, cursor.lastClickedSlot,
                                cursor.heldItem.getQuantity(),
                                hytaleSlot.sectionId(), hytaleSlot.slotId()
                        );
                        connection.getHytaleChannel().sendPacket(movePacket);
                        clearCursor(cursor);
                    } else {
                        int canMove = maxStack - slotItem.getQuantity();
                        if (canMove > 0) {
                            MoveItemStack movePacket = new MoveItemStack(
                                    cursor.lastClickedSection, cursor.lastClickedSlot,
                                    canMove,
                                    hytaleSlot.sectionId(), hytaleSlot.slotId()
                            );
                            connection.getHytaleChannel().sendPacket(movePacket);
                            cursor.heldItem = cursor.heldItem.withQuantity(cursor.heldItem.getQuantity() - canMove);
                        }
                    }
                } else {
                    MoveItemStack movePacket = new MoveItemStack(
                            cursor.lastClickedSection, cursor.lastClickedSlot,
                            cursor.heldItem.getQuantity(),
                            hytaleSlot.sectionId(), hytaleSlot.slotId()
                    );
                    connection.getHytaleChannel().sendPacket(movePacket);

                    cursor.heldItem = slotItem;
                    if (cursor.itemSlot < 0) cursor.itemSlot = mcSlot;
                }
            }
        }
    }

    private void handleNormalClick(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short mcSlot, ClickItemAction button, Integer containerId, int guiSlotCount) {
        HytaleSlot hytaleSlot = mcSlotToHytale(mcSlot, containerId, guiSlotCount);
        if (hytaleSlot == null) {
            resyncInventory(connection, store, ref);
            return;
        }

        ItemContainer container = getSectionById(store, ref, hytaleSlot.sectionId());
        if (container == null) return;

        ItemStack slotItem = container.getItemStack((short) hytaleSlot.slotId());

        handleNormalClick(connection, mcSlot, hytaleSlot, slotItem, button == ClickItemAction.RIGHT_CLICK);
    }

    private void handleShiftClick(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short mcSlot, Integer containerId, int guiSlotCount) {
        HytaleSlot hytaleSlot = mcSlotToHytale(mcSlot, containerId, guiSlotCount);
        if (hytaleSlot == null) return;

        ItemContainer container = getSectionById(store, ref, hytaleSlot.sectionId());
        if (container == null) return;

        ItemStack slotItem = container.getItemStack((short) hytaleSlot.slotId());

        if (slotItem == null || slotItem.isEmpty()) return;

        SmartMoveItemStack smartMove = new SmartMoveItemStack(
                hytaleSlot.sectionId(),
                hytaleSlot.slotId(),
                slotItem.getQuantity(),
                SmartMoveType.PutInHotbarOrWindow
        );
        connection.getHytaleChannel().sendPacket(smartMove);
    }

    private void handleNumberKey(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short mcSlot, MoveToHotbarAction button, Integer containerId, int guiSlotCount) {
        InventoryCursor cursor = connection.getCursor();
        if (button.getId() < 0 || button.getId() > 8) return;

        HytaleSlot clickedSlot = mcSlotToHytale(mcSlot, containerId, guiSlotCount);
        if (clickedSlot == null) return;

        HytaleSlot hotbarSlot = newHytaleSlot(-1, button.getId());

        ItemContainer clickedContainer = getSectionById(store, ref, clickedSlot.sectionId());
        ItemContainer hotbarContainer = getSectionById(store, ref, hotbarSlot.sectionId());

        if (clickedContainer == null || hotbarContainer == null) return;

        ItemStack clickedItem = clickedContainer.getItemStack((short) clickedSlot.slotId());
        ItemStack hotbarItem = hotbarContainer.getItemStack((short) hotbarSlot.slotId());

        boolean clickedEmpty = isHytaleItemEmpty(clickedItem);
        boolean hotbarEmpty = isHytaleItemEmpty(hotbarItem);

        if (!clickedEmpty) {
            MoveItemStack move1 = new MoveItemStack(
                    clickedSlot.sectionId(), clickedSlot.slotId(),
                    clickedItem.getQuantity(),
                    hotbarSlot.sectionId(), hotbarSlot.slotId()
            );
            connection.getHytaleChannel().sendPacket(move1);
        } else if (!hotbarEmpty) {
            MoveItemStack move = new MoveItemStack(
                    hotbarSlot.sectionId(), hotbarSlot.slotId(),
                    hotbarItem.getQuantity(),
                    clickedSlot.sectionId(), clickedSlot.slotId()
            );
            connection.getHytaleChannel().sendPacket(move);
        }

        cursor.heldItem = null;
    }

    private void handleDoubleClick(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short mcSlot, Integer containerId, int guiSlotCount) {
        InventoryCursor cursor = connection.getCursor();
        HytaleSlot hytaleSlot = mcSlotToHytale(mcSlot, containerId, guiSlotCount);
        if (hytaleSlot == null) return;

        ItemContainer container = getSectionById(store, ref, hytaleSlot.sectionId());
        if (container == null) return;

        ItemStack slotItem = container.getItemStack((short) hytaleSlot.slotId());

        if (isHytaleItemEmpty(slotItem)) return;

        SmartMoveItemStack smartMove = new SmartMoveItemStack(
                hytaleSlot.sectionId(),
                hytaleSlot.slotId(),
                slotItem.getQuantity(),
                SmartMoveType.EquipOrMergeStack
        );
        connection.getHytaleChannel().sendPacket(smartMove);

        cursor.heldItem = null;
    }

    private void handleDrop(MinecraftClientConnection connection, ComponentAccessor<EntityStore> store, Ref<EntityStore> ref, short mcSlot, DropItemAction button, Integer containerId, int guiSlotCount) {
        HytaleSlot hytaleSlot = mcSlotToHytale(mcSlot, containerId, guiSlotCount);
        if (hytaleSlot == null) {
            resyncInventory(connection, store, ref);
            return;
        }

        ItemContainer container = getSectionById(store, ref, hytaleSlot.sectionId());
        if (container == null) return;

        ItemStack item = container.getItemStack((short) hytaleSlot.slotId());
        if (item == null || item.isEmpty()) {
            resyncInventory(connection, store, ref);
            return;
        }

        int quantity = button == DropItemAction.DROP_FROM_SELECTED ? 1 : item.getQuantity();

        DropItemStack packet = new DropItemStack(hytaleSlot.sectionId(), hytaleSlot.slotId(), quantity);
        connection.getHytaleChannel().sendPacket(packet);
    }

    private static HytaleSlot mcSlotToHytale(short mcSlot) {
        if (mcSlot >= 0 && mcSlot <= 4) {
            return null;
        } else if (mcSlot >= 5 && mcSlot <= 8) {
            return newHytaleSlot(-3, mcSlot - 5);
        } else if (mcSlot >= 9 && mcSlot <= 35) {
            return newHytaleSlot(-2, mcSlot - 9);
        } else if (mcSlot >= 36 && mcSlot <= 44) {
            return newHytaleSlot(-1, mcSlot - 36);
        } else if (mcSlot == 45) {
            return newHytaleSlot(-5, 0);
        }
        return null;
    }

    private static HytaleSlot mcSlotToHytale(short mcSlot, Integer containerId, int guiSlotCount) {
        if (containerId == null) return mcSlotToHytale(mcSlot);
        if (mcSlot >= 0 && mcSlot < guiSlotCount) {
            return newHytaleSlot(containerId, mcSlot);
        }
        int offset = mcSlot - guiSlotCount;
        if (offset >= 0 && offset <= 26) {
            return newHytaleSlot(-2, offset);
        }
        if (offset >= 27 && offset <= 35) {
            return newHytaleSlot(-1, offset - 27);
        }
        return null;
    }
}