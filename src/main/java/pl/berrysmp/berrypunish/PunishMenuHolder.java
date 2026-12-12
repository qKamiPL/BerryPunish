package pl.berrysmp.berrypunish;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class PunishMenuHolder implements InventoryHolder {
    private final UUID targetId;
    private final String targetName;
    private final String reason;
    private Inventory inventory;

    public PunishMenuHolder(UUID targetId, String targetName, String reason) {
        this.targetId = targetId;
        this.targetName = targetName;
        this.reason = reason;
    }

    public UUID targetId() { return targetId; }
    public String targetName() { return targetName; }
    public String reason() { return reason; }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
