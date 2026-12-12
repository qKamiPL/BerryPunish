package pl.berrysmp.berrypunish;

public enum PunishmentType {
    BAN("BAN"),
    MUTE("MUTE"),
    KICK("KICK"),
    WARN("WARN");

    private final String displayName;

    PunishmentType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
