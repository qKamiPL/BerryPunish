package pl.berrysmp.berrypunish;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {
    private static final Pattern PART = Pattern.compile("(\\d+)([smhdw])", Pattern.CASE_INSENSITIVE);

    private DurationParser() {
    }

    public static long parseMillis(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Duration is empty");
        }

        String value = input.toLowerCase(Locale.ROOT);
        Matcher matcher = PART.matcher(value);
        int position = 0;
        long total = 0L;

        while (matcher.find()) {
            if (matcher.start() != position) {
                throw new IllegalArgumentException("Invalid duration: " + input);
            }
            long amount;
            try {
                amount = Long.parseLong(matcher.group(1));
                long multiplier = switch (matcher.group(2).charAt(0)) {
                    case 's' -> 1_000L;
                    case 'm' -> 60_000L;
                    case 'h' -> 3_600_000L;
                    case 'd' -> 86_400_000L;
                    case 'w' -> 604_800_000L;
                    default -> throw new IllegalArgumentException("Unknown unit");
                };
                total = Math.addExact(total, Math.multiplyExact(amount, multiplier));
            } catch (ArithmeticException | NumberFormatException exception) {
                throw new IllegalArgumentException("Duration is too large", exception);
            }
            position = matcher.end();
        }

        if (position != value.length() || total <= 0L) {
            throw new IllegalArgumentException("Invalid duration: " + input);
        }
        return total;
    }
}
