package pl.berrysmp.berrypunish;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PunishmentCommand implements CommandExecutor, TabCompleter {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private final BerryPunishPlugin plugin;

    public PunishmentCommand(BerryPunishPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        String permission = name.equals("punish") ? "berrypunish.gui" : "berrypunish." + name;
        if (!sender.hasPermission(permission) && !sender.hasPermission("berrypunish.admin")) {
            sender.sendMessage(plugin.message("no-permission", Map.of()));
            return true;
        }

        switch (name) {
            case "ban" -> handleBan(sender, args, false);
            case "tempban" -> handleBan(sender, args, true);
            case "mute" -> handleMute(sender, args, false);
            case "tempmute" -> handleMute(sender, args, true);
            case "unban" -> handleRevoke(sender, args, PunishmentType.BAN);
            case "unmute" -> handleRevoke(sender, args, PunishmentType.MUTE);
            case "kick" -> handleKick(sender, args);
            case "warn" -> handleWarn(sender, args);
            case "history" -> handleHistory(sender, args);
            case "check" -> handleCheck(sender, args);
            case "punish" -> handleGui(sender, args);
            default -> sender.sendMessage(plugin.color("&cNieznana komenda."));
        }
        return true;
    }

    private void handleBan(CommandSender sender, String[] args, boolean temporary) {
        int reasonIndex = temporary ? 2 : 1;
        if (args.length < (temporary ? 2 : 1)) {
            usage(sender, temporary ? "/tempban <gracz> <czas> [powód]" : "/ban <gracz> [powód]");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;

        long expiry = 0L;
        if (temporary) {
            try {
                expiry = Math.addExact(System.currentTimeMillis(), DurationParser.parseMillis(args[1]));
            } catch (IllegalArgumentException | ArithmeticException exception) {
                sender.sendMessage(plugin.message("invalid-time", Map.of()));
                return;
            }
        }
        String reason = join(args, reasonIndex, "Naruszenie regulaminu");
        plugin.applyPunishment(sender, target.getUniqueId(), plugin.safeName(target),
                PunishmentType.BAN, reason, expiry);
    }

    private void handleMute(CommandSender sender, String[] args, boolean temporary) {
        int reasonIndex = temporary ? 2 : 1;
        if (args.length < (temporary ? 2 : 1)) {
            usage(sender, temporary ? "/tempmute <gracz> <czas> [powód]" : "/mute <gracz> [powód]");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;

        long expiry = 0L;
        if (temporary) {
            try {
                expiry = Math.addExact(System.currentTimeMillis(), DurationParser.parseMillis(args[1]));
            } catch (IllegalArgumentException | ArithmeticException exception) {
                sender.sendMessage(plugin.message("invalid-time", Map.of()));
                return;
            }
        }
        String reason = join(args, reasonIndex, "Naruszenie regulaminu");
        plugin.applyPunishment(sender, target.getUniqueId(), plugin.safeName(target),
                PunishmentType.MUTE, reason, expiry);
    }

    private void handleRevoke(CommandSender sender, String[] args, PunishmentType type) {
        if (args.length < 1) {
            usage(sender, type == PunishmentType.BAN ? "/unban <gracz>" : "/unmute <gracz>");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        plugin.revokePunishment(sender, target.getUniqueId(), plugin.safeName(target), type);
    }

    private void handleKick(CommandSender sender, String[] args) {
        if (args.length < 1) {
            usage(sender, "/kick <gracz> [powód]");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        if (!target.isOnline()) {
            sender.sendMessage(plugin.message("kick-offline", Map.of()));
            return;
        }
        plugin.applyPunishment(sender, target.getUniqueId(), plugin.safeName(target),
                PunishmentType.KICK, join(args, 1, "Wyrzucony przez administrację"), System.currentTimeMillis());
    }

    private void handleWarn(CommandSender sender, String[] args) {
        if (args.length < 1) {
            usage(sender, "/warn <gracz> [powód]");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        plugin.applyPunishment(sender, target.getUniqueId(), plugin.safeName(target),
                PunishmentType.WARN, join(args, 1, "Ostrzeżenie administracyjne"), System.currentTimeMillis());
    }

    private void handleHistory(CommandSender sender, String[] args) {
        if (args.length < 1) {
            usage(sender, "/history <gracz>");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        List<Punishment> history = plugin.punishments().getHistory(target.getUniqueId());
        if (history.isEmpty()) {
            sender.sendMessage(plugin.message("no-history", Map.of("player", plugin.safeName(target))));
            return;
        }
        sender.sendMessage(plugin.message("history-header", Map.of("player", plugin.safeName(target))));
        int limit = Math.max(1, plugin.getConfig().getInt("settings.history-lines", 10));
        long now = System.currentTimeMillis();
        for (Punishment punishment : history.stream().limit(limit).toList()) {
            String status;
            if (punishment.revokedAt() > 0) {
                status = "&aUSUNIĘTA";
            } else if (punishment.expiresAt() > 0 && punishment.expiresAt() <= now) {
                status = "&7WYGASŁA";
            } else if (punishment.type() == PunishmentType.BAN || punishment.type() == PunishmentType.MUTE) {
                status = "&cAKTYWNA";
            } else {
                status = "&7WYKONANA";
            }
            sender.sendMessage(plugin.message("history-entry", Map.of(
                    "type", punishment.type().displayName(),
                    "reason", punishment.reason(),
                    "staff", punishment.staff(),
                    "date", DATE_FORMAT.format(Instant.ofEpochMilli(punishment.createdAt())),
                    "status", status)));
        }
    }

    private void handleCheck(CommandSender sender, String[] args) {
        if (args.length < 1) {
            usage(sender, "/check <gracz>");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        sender.sendMessage(plugin.message("check-header", Map.of("player", plugin.safeName(target))));
        Punishment ban = plugin.punishments().getActive(target.getUniqueId(), PunishmentType.BAN);
        Punishment mute = plugin.punishments().getActive(target.getUniqueId(), PunishmentType.MUTE);
        if (ban == null && mute == null) {
            sender.sendMessage(plugin.message("check-clean", Map.of()));
            return;
        }
        if (ban != null) {
            sender.sendMessage(plugin.message("check-ban", Map.of(
                    "reason", ban.reason(), "expires", plugin.formatExpiry(ban))));
        }
        if (mute != null) {
            sender.sendMessage(plugin.message("check-mute", Map.of(
                    "reason", mute.reason(), "expires", plugin.formatExpiry(mute))));
        }
    }

    private void handleGui(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("players-only", Map.of()));
            return;
        }
        if (args.length < 1) {
            usage(sender, "/punish <gracz> [powód]");
            return;
        }
        OfflinePlayer target = resolve(args[0]);
        if (!validateTarget(sender, target, args[0])) return;
        String reason = join(args, 1, "Naruszenie regulaminu");
        plugin.openPunishMenu(player, target, reason);
        sender.sendMessage(plugin.message("gui-opened", Map.of("player", plugin.safeName(target))));
    }

    private boolean validateTarget(CommandSender sender, OfflinePlayer target, String inputName) {
        if (target == null || (!target.isOnline() && target.getName() == null)) {
            sender.sendMessage(plugin.message("invalid-player", Map.of("player", inputName)));
            return false;
        }
        Player online = target.getPlayer();
        if (online != null && online.hasPermission("berrypunish.exempt")
                && !sender.hasPermission("berrypunish.override")
                && !sender.hasPermission("berrypunish.admin")) {
            sender.sendMessage(plugin.message("exempt", Map.of()));
            return false;
        }
        return true;
    }

    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayer(name);
    }

    private String join(String[] args, int start, String fallback) {
        if (args.length <= start) return fallback;
        String text = String.join(" ", java.util.Arrays.copyOfRange(args, start, args.length)).trim();
        return text.isEmpty() ? fallback : text;
    }

    private void usage(CommandSender sender, String usage) {
        sender.sendMessage(plugin.message("usage", Map.of("usage", usage)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command,
                                      String alias, String[] args) {
        if (args.length != 1) return List.of();
        String input = args[0].toLowerCase(Locale.ROOT);
        List<String> onlineNames = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(input)) {
                onlineNames.add(player.getName());
            }
        }
        return onlineNames;
    }
}
