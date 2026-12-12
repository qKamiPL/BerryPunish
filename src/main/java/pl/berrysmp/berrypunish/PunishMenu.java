package pl.berrysmp.berrypunish;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class PunishMenu implements Listener {
    private final BerryPunishPlugin plugin;

    public PunishMenu(BerryPunishPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player staff, java.util.UUID targetId, String targetName, String reason) {
        PunishMenuHolder holder = new PunishMenuHolder(targetId, targetName, reason);
        String title = plugin.getConfig().getString("settings.gui-title", "&8BerryPunish &7» &f{player}")
                .replace("{player}", targetName);
        Inventory inventory = Bukkit.createInventory(holder, 27, plugin.color(title));
        holder.setInventory(inventory);

        ItemStack pane = item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, pane.clone());
        }
        inventory.setItem(10, item(Material.REDSTONE_BLOCK, "&c&lBAN NA ZAWSZE",
                List.of("&7Stała blokada wejścia", "&7Powód: &f" + reason, "", "&eKliknij, aby nałożyć.")));
        inventory.setItem(11, item(Material.CLOCK, "&6&lTEMPBAN 1 DZIEŃ",
                List.of("&7Ban na 24 godziny", "&7Powód: &f" + reason, "", "&eKliknij, aby nałożyć.")));
        inventory.setItem(12, item(Material.BARRIER, "&c&lMUTE NA ZAWSZE",
                List.of("&7Blokada pisania na czacie", "&7Powód: &f" + reason, "", "&eKliknij, aby nałożyć.")));
        inventory.setItem(13, item(Material.CLOCK, "&6&lTEMPMUTE 1 GODZINA",
                List.of("&7Wyciszenie na 60 minut", "&7Powód: &f" + reason, "", "&eKliknij, aby nałożyć.")));
        inventory.setItem(14, item(Material.IRON_BOOTS, "&e&lKICK",
                List.of("&7Wyrzuć gracza z serwera", "&7Powód: &f" + reason, "", "&eKliknij, aby wykonać.")));
        inventory.setItem(15, item(Material.PAPER, "&b&lWARN",
                List.of("&7Nadaj ostrzeżenie", "&7Powód: &f" + reason, "", "&eKliknij, aby nadać.")));
        inventory.setItem(22, item(Material.BARRIER, "&cZamknij", List.of()));
        staff.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player staff)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof PunishMenuHolder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getRawSlot();
        if (slot == 22) {
            staff.closeInventory();
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(holder.targetId());
        long now = System.currentTimeMillis();
        switch (slot) {
            case 10 -> plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                    PunishmentType.BAN, holder.reason(), 0L);
            case 11 -> plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                    PunishmentType.BAN, holder.reason(), now + 86_400_000L);
            case 12 -> plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                    PunishmentType.MUTE, holder.reason(), 0L);
            case 13 -> plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                    PunishmentType.MUTE, holder.reason(), now + 3_600_000L);
            case 14 -> {
                if (!target.isOnline()) {
                    staff.sendMessage(plugin.message("kick-offline", java.util.Map.of()));
                    return;
                }
                plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                        PunishmentType.KICK, holder.reason(), now);
            }
            case 15 -> plugin.applyPunishment(staff, holder.targetId(), holder.targetName(),
                    PunishmentType.WARN, holder.reason(), now);
            default -> { return; }
        }
        staff.closeInventory();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof PunishMenuHolder) {
            event.setCancelled(true);
        }
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color(name));
            meta.setLore(lore.stream().map(plugin::color).toList());
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
