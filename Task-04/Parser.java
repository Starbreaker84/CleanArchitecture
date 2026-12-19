import java.util.Locale;

public class Parser() {
    static Command parseCommand(String rawLine) {
        String[] parts = rawLine.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            throw new IllegalArgumentException("Empty command");
        }

        String cmd = parts[0].toLowerCase(Locale.ROOT);
        return switch (cmd) {
            case "move" -> {
                requireArgs(parts, 1);
                yield new Command.Move(parseDouble(parts[1]));
            }
            case "turn" -> {
                requireArgs(parts, 1);
                yield new Command.Turn(parseInt(parts[1]));
            }
            case "set" -> {
                requireArgs(parts, 1);
                yield new Command.Set(parseDevice(parts[1]));
            }
            case "start" -> {
                requireArgs(parts, 0);
                yield new Command.Start();
            }
            case "stop" -> {
                requireArgs(parts, 0);
                yield new Command.Stop();
            }
            default -> throw new IllegalArgumentException("Unknown command: " + cmd);
        };
    }

    static void requireArgs(String[] parts, int expectedCount) {
        if (parts.length - 1 != expectedCount) {
            throw new IllegalArgumentException(
                    "Command '%s' expects %d argument(s), got %d".formatted(parts[0], expectedCount, parts.length - 1)
            );
        }
    }
    
    static double parseDouble(String val) {
        try {
            return Double.parseDouble(val);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number: " + val);
        }
    }
    
    static int parseInt(String val) {
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid integer: " + val);
        }
    }
    
    static Device parseDevice(String val) {
        try {
            return Device.valueOf(val.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown device: " + val + " (allowed: water, soap, brush)");
        }
    }
}
