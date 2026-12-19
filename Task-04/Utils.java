import java.util.Locale;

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

// Вспомогательные методы валидации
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

static StepResult execute(RobotState state, Command command) {
    return switch (command) {
        case Command.Move(double dist) -> {
            double rad = Math.toRadians(state.angle());
            long newX =Math.round(state.x() + dist * Math.cos(rad));
            long newY = Math.round(state.y() + dist * Math.sin(rad));
            var nextState = new RobotState(newX, newY, state.angle(), state.device(), state.isWorking());
            yield new StepResult(nextState, "POS %s,%s".formatted(newX, newY));
        }
        case Command.Turn(int deltaAngle) -> {
            int newAngle = Math.floorMod(state.angle() + deltaAngle, 360); // Нормализуем угол в диапазон [0, 359]
            var nextState = new RobotState(state.x(), state.y(), newAngle, state.device(), state.isWorking());
            yield new StepResult(nextState, "ANGLE " + newAngle);
        }
        case Command.Set(Device newDevice) -> {
            var nextState = new RobotState(state.x(), state.y(), state.angle(), newDevice, state.isWorking());
            yield new StepResult(nextState, "STATE " + newDevice);
        }
        case Command.Start() -> {
            var nextState = new RobotState(state.x(), state.y(), state.angle(), state.device(), true);
            yield new StepResult(nextState, "START WITH " + state.device());
        }
        case Command.Stop() -> {
            var nextState = new RobotState(state.x(), state.y(), state.angle(), state.device(), false);
            yield new StepResult(nextState, "STOP");
        }
    };
}
