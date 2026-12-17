import java.util.List;
import java.util.Locale;

// Модель предметной области и состояние
enum Device {
    WATER, SOAP, BRUSH;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}

record RobotState(long x, long y, int angle, Device device, boolean isWorking) {
    static RobotState initial() {
        return new RobotState(0, 0, 0, Device.WATER, false);
    }
}

// Результат выполнения одного шага: новое состояние + сообщение для вывода
record StepResult(RobotState state, String output) {}

// Типизированное представление команд DSL (AST)
sealed interface Command {
    record Move(double distance) implements Command {}
    record Turn(int angle) implements Command {}
    record Set(Device device) implements Command {}
    record Start() implements Command {}
    record Stop() implements Command {}
}

// Парсер DSL (превращает сырые строки в команды или кидает понятную ошибку)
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

// Точка входа
void main() {
    var program = List.of(
            "move 100",
            "turn -90",
            "set soap",
            "start",
            "move 50",
            "stop"
    );

    var currentState = RobotState.initial();

    for (String line : program) {
        try {
            Command cmd = parseCommand(line);
            StepResult result = execute(currentState, cmd);
            currentState = result.state();
            IO.println(result.output());
        } catch (IllegalArgumentException e) {
            IO.println("ERROR [" + line + "]: " + e.getMessage());
        }
    }
}
