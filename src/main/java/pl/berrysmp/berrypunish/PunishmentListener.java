package pl.berrysmp.berrypunish;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

public final class PunishmentListener implements Listener {
    private final BerryPunishPlugin plugin;

    public PunishmentListener(BerryPunishPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        Punishment ban = plugin.punishments().getActive(event.getUniqueId(), PunishmentType.BAN);
        if (ban != null) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    plugin.buildBanScreen(ban));
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Punishment mute = plugin.punishments().getActive(event.getPlayer().getUniqueId(), PunishmentType.MUTE);
        if (mute == null) {
            return;
        }
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(plugin, () -> event.getPlayer().sendMessage(
                plugin.message("chat-muted", Map.of(
                        "reason", mute.reason(), "expires", plugin.formatExpiry(mute)))));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Punishment mute = plugin.punishments().getActive(event.getPlayer().getUniqueId(), PunishmentType.MUTE);
        if (mute != null) {
            event.getPlayer().sendMessage(plugin.message("chat-muted", Map.of(
                    "reason", mute.reason(), "expires", plugin.formatExpiry(mute))));
        }
    }
}
