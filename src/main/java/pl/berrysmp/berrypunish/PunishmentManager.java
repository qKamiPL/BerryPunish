package pl.berrysmp.berrypunish;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PunishmentManager {
    private final File file;
    private final Map<UUID, List<Punishment>> history = new HashMap<>();

    public PunishmentManager(File dataFolder) {
        this.file = new File(dataFolder, "punishments.yml");
    }

    public synchronized void load() throws IOException {
        history.clear();
        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Could not create plugin data folder");
            }
            if (!file.createNewFile()) {
                throw new IOException("Could not create punishments.yml");
            }
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) {
            return;
        }

        for (String uuidText : players.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(uuidText);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            ConfigurationSection playerSection = players.getConfigurationSection(uuidText);
            if (playerSection == null) {
                continue;
            }

            List<Punishment> entries = new ArrayList<>();
            for (String index : playerSection.getKeys(false)) {
                ConfigurationSection section = playerSection.getConfigurationSection(index);
                if (section == null) {
                    continue;
                }
                try {
                    entries.add(new Punishment(
                            section.getString("id", UUID.randomUUID().toString()),
                            uuid,
                            section.getString("targetName", "Unknown"),
                            PunishmentType.valueOf(section.getString("type", "WARN")),
                            section.getString("reason", "No reason"),
                            section.getString("staff", "Console"),
                            section.getLong("createdAt"),
                            section.getLong("expiresAt"),
                            section.getLong("revokedAt"),
                            section.getString("revokedBy", "")
                    ));
                } catch (IllegalArgumentException ignored) {
                    // Skip malformed entries without preventing the plugin from loading.
                }
            }
            entries.sort(Comparator.comparingLong(Punishment::createdAt));
            history.put(uuid, entries);
        }
    }

    public synchronized Punishment add(UUID targetId, String targetName, PunishmentType type,
                                       String reason, String staff, long expiresAt) throws IOException {
        if (type == PunishmentType.BAN || type == PunishmentType.MUTE) {
            revokeExisting(targetId, type, "SYSTEM");
        }
        Punishment punishment = new Punishment(
                UUID.randomUUID().toString(), targetId, targetName, type,
                reason, staff, System.currentTimeMillis(), expiresAt, 0L, ""
        );
        history.computeIfAbsent(targetId, ignored -> new ArrayList<>()).add(punishment);
        save();
        return punishment;
    }

    public synchronized Punishment revoke(UUID targetId, PunishmentType type, String staff) throws IOException {
        List<Punishment> entries = history.get(targetId);
        if (entries == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        for (int i = entries.size() - 1; i >= 0; i--) {
            Punishment current = entries.get(i);
            if (current.type() == type && current.isActive(now)) {
                Punishment revoked = current.revoke(now, staff);
                entries.set(i, revoked);
                save();
                return revoked;
            }
        }
        return null;
    }

    private void revokeExisting(UUID targetId, PunishmentType type, String staff) {
        List<Punishment> entries = history.get(targetId);
        if (entries == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < entries.size(); i++) {
            Punishment current = entries.get(i);
            if (current.type() == type && current.isActive(now)) {
                entries.set(i, current.revoke(now, staff));
            }
        }
    }

    public synchronized Punishment getActive(UUID targetId, PunishmentType type) {
        List<Punishment> entries = history.get(targetId);
        if (entries == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        for (int i = entries.size() - 1; i >= 0; i--) {
            Punishment punishment = entries.get(i);
            if (punishment.type() == type && punishment.isActive(now)) {
                return punishment;
            }
        }
        return null;
    }

    public synchronized List<Punishment> getHistory(UUID targetId) {
        List<Punishment> entries = history.get(targetId);
        if (entries == null) {
            return List.of();
        }
        List<Punishment> copy = new ArrayList<>(entries);
        copy.sort((first, second) -> Long.compare(second.createdAt(), first.createdAt()));
        return copy;
    }

    private void save() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, List<Punishment>> playerEntry : history.entrySet()) {
            String base = "players." + playerEntry.getKey();
            List<Punishment> entries = playerEntry.getValue();
            for (int i = 0; i < entries.size(); i++) {
                Punishment p = entries.get(i);
                String path = base + "." + i + ".";
                yaml.set(path + "id", p.id());
                yaml.set(path + "targetName", p.targetName());
                yaml.set(path + "type", p.type().name());
                yaml.set(path + "reason", p.reason());
                yaml.set(path + "staff", p.staff());
                yaml.set(path + "createdAt", p.createdAt());
                yaml.set(path + "expiresAt", p.expiresAt());
                yaml.set(path + "revokedAt", p.revokedAt());
                yaml.set(path + "revokedBy", p.revokedBy());
            }
        }
        yaml.save(file);
    }
}
