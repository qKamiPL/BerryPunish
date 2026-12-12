package pl.berrysmp.berrypunish;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BerryPunishPlugin extends JavaPlugin {
    private PunishmentManager punishmentManager;
    private PunishMenu punishMenu;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        punishmentManager = new PunishmentManager(getDataFolder());
        try {
            punishmentManager.load();
        } catch (IOException exception) {
            getLogger().severe("Could not load punishments.yml: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        punishMenu = new PunishMenu(this);
        PunishmentCommand commandHandler = new PunishmentCommand(this);
        String[] commands = {"ban", "tempban", "unban", "mute", "tempmute", "unmute",
                "kick", "warn", "history", "check", "punish"};
        for (String commandName : commands) {
            if (getCommand(commandName) == null) {
                getLogger().severe("Command '" + commandName + "' is missing from plugin.yml.");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            getCommand(commandName).setExecutor(commandHandler);
            getCommand(commandName).setTabCompleter(commandHandler);
        }

        getServer().getPluginManager().registerEvents(new PunishmentListener(this), this);
        getServer().getPluginManager().registerEvents(punishMenu, this);
        getLogger().info("BerryPunish 1.0.0 enabled. Loaded punishment data.");
    }

    public PunishmentManager punishments() {
        return punishmentManager;
    }

    public void openPunishMenu(Player staff, OfflinePlayer target, String reason) {
        punishMenu.open(staff, target.getUniqueId(), safeName(target), reason);
    }

    public String safeName(OfflinePlayer player) {
        return player.getName() == null ? player.getUniqueId().toString().substring(0, 8) : player.getName();
    }

    public void applyPunishment(CommandSender staff, UUID targetId, String targetName,
                                PunishmentType type, String reason, long expiresAt) {
        String staffName = staff instanceof Player player ? player.getName() : "CONSOLE";
        try {
            Punishment punishment = punishmentManager.add(targetId, targetName, type,
                    reason, staffName, expiresAt);
            Player target = Bukkit.getPlayer(targetId);
            String expires = formatExpiry(punishment);

            if (target != null) {
                switch (type) {
                    case BAN -> target.kickPlayer(buildBanScreen(punishment));
                    case MUTE -> target.sendMessage(message("target-muted", Map.of(
                            "reason", reason, "expires", expires)));
                    case KICK -> target.kickPlayer(message("target-kicked", Map.of("reason", reason)));
                    case WARN -> target.sendMessage(message("target-warned", Map.of("reason", reason)));
                }
            }

            staff.sendMessage(message("punishment-created", Map.of(
                    "type", type.displayName(), "player", targetName, "reason", reason)));
        } catch (IOException exception) {
            staff.sendMessage(color("&cNie udało się zapisać kary. Sprawdź konsolę serwera."));
            getLogger().severe("Could not save punishment: " + exception.getMessage());
        }
    }

    public boolean revokePunishment(CommandSender staff, UUID targetId, String targetName,
                                    PunishmentType type) {
        String staffName = staff instanceof Player player ? player.getName() : "CONSOLE";
        try {
            Punishment revoked = punishmentManager.revoke(targetId, type, staffName);
            if (revoked == null) {
                staff.sendMessage(message("no-active-punishment", Map.of(
                        "type", type.displayName(), "player", targetName)));
                return false;
            }
            staff.sendMessage(message("punishment-revoked", Map.of(
                    "type", type.displayName(), "player", targetName)));
            Player target = Bukkit.getPlayer(targetId);
            if (target != null && type == PunishmentType.MUTE) {
                target.sendMessage(color("&aTwoje wyciszenie zostało zdjęte."));
            }
            return true;
        } catch (IOException exception) {
            staff.sendMessage(color("&cNie udało się zapisać zmiany kary."));
            getLogger().severe("Could not save punishment revocation: " + exception.getMessage());
            return false;
        }
    }

    public String buildBanScreen(Punishment punishment) {
        List<String> lines = getConfig().getStringList("settings.ban-screen");
        List<String> rendered = new ArrayList<>();
        for (String line : lines) {
            rendered.add(replace(line, Map.of(
                    "reason", punishment.reason(),
                    "staff", punishment.staff(),
                    "expires", formatExpiry(punishment))));
        }
        if (rendered.isEmpty()) {
            return color("&cZostałeś zbanowany. Powód: &f" + punishment.reason());
        }
        return color(String.join("\n", rendered));
    }

    public String formatExpiry(Punishment punishment) {
        if (punishment.expiresAt() == 0L) {
            return "Nigdy";
        }
        long remaining = Math.max(0L, punishment.expiresAt() - System.currentTimeMillis());
        if (remaining == 0L) {
            return "Wygasła";
        }
        Duration duration = Duration.ofMillis(remaining);
        long days = duration.toDays();
        long hours = duration.minusDays(days).toHours();
        long minutes = duration.minusDays(days).minusHours(hours).toMinutes();
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        return Math.max(1L, duration.toMinutes()) + "m";
    }

    public String message(String key, Map<String, String> placeholders) {
        String prefix = getConfig().getString("messages.prefix", "&8[&dBerryPunish&8] ");
        String body = getConfig().getString("messages." + key, "&cMissing message: " + key);
        return color(replace(prefix + body, placeholders));
    }

    public String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }

    public String replace(String input, Map<String, String> placeholders) {
        String output = input == null ? "" : input;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            output = output.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return output;
    }
}
