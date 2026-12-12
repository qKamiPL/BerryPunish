package pl.berrysmp.berrypunish;

import java.util.UUID;

public record Punishment(
        String id,
        UUID targetId,
        String targetName,
        PunishmentType type,
        String reason,
        String staff,
        long createdAt,
        long expiresAt,
        long revokedAt,
        String revokedBy
) {
    public boolean isActive(long now) {
        return revokedAt == 0 && (expiresAt == 0 || expiresAt > now)
                && (type == PunishmentType.BAN || type == PunishmentType.MUTE);
    }

    public boolean isPermanent() {
        return expiresAt == 0;
    }

    public Punishment revoke(long time, String staffName) {
        return new Punishment(id, targetId, targetName, type, reason, staff,
                createdAt, expiresAt, time, staffName);
    }
}
