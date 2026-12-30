import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

// ==========================================
// 1. МОДЕЛЬ ДАННЫХ И КОМАНДЫ
// ==========================================
enum Device {
    WATER, SOAP, BRUSH;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}

record RobotState(double x, double y, int angle, Device device, boolean isWorking) {
    static RobotState initial() {
        return new RobotState(0.0, 0.0, 0, Device.WATER, false);
    }
}

sealed interface Command {
    record Move(double distance) implements Command {}
    record Turn(int angle) implements Command {}
    record Set(Device device) implements Command {}
    record Start() implements Command {}
    record Stop() implements Command {}
}

// ==========================================
// 2. ЕДИНЫЙ ФУНКЦИОНАЛЬНЫЙ КОНТРАКТ
// ==========================================
@FunctionalInterface
interface CommandExecutor {
    RobotState apply(Consumer<String> transfer, Command command, RobotState state);
}

// ==========================================
// 3. БАЗОВЫЙ МОДУЛЬ ЧИСТЫХ ФУНКЦИЙ (pure_robot)
// ==========================================
final class PureRobot {
    private PureRobot() {}

    static RobotState execute(Consumer<String> transfer, Command command, RobotState state) {
        return switch (command) {
            case Command.Move(double dist)    -> move(transfer, dist, state);
            case Command.Turn(int delta)      -> turn(transfer, delta, state);
            case Command.Set(Device dev)      -> setState(transfer, dev, state);
            case Command.Start()              -> start(transfer, state);
            case Command.Stop()               -> stop(transfer, state);
        };
    }

    static RobotState move(Consumer<String> transfer, double distance, RobotState state) {
        double rad = Math.toRadians(state.angle());
        double newX = Math.round((state.x() + distance * Math.cos(rad)) * 100.0) / 100.0;
        double newY = Math.round((state.y() + distance * Math.sin(rad)) * 100.0) / 100.0;
        transfer.accept("POS %s,%s".formatted(newX, newY));
        return new RobotState(newX, newY, state.angle(), state.device(), state.isWorking());
    }

    static RobotState turn(Consumer<String> transfer, int deltaAngle, RobotState state) {
        int newAngle = Math.floorMod(state.angle() + deltaAngle, 360);
        transfer.accept("ANGLE " + newAngle);
        return new RobotState(state.x(), state.y(), newAngle, state.device(), state.isWorking());
    }

    static RobotState setState(Consumer<String> transfer, Device newDevice, RobotState state) {
        transfer.accept("STATE " + newDevice);
        return new RobotState(state.x(), state.y(), state.angle(), newDevice, state.isWorking());
    }

    static RobotState start(Consumer<String> transfer, RobotState state) {
        transfer.accept("START WITH " + state.device());
        return new RobotState(state.x(), state.y(), state.angle(), state.device(), true);
    }

    static RobotState stop(Consumer<String> transfer, RobotState state) {
        transfer.accept("STOP");
        return new RobotState(state.x(), state.y(), state.angle(), state.device(), false);
    }
}

// ==========================================
// 4. ПАРСЕР И ИНТЕРПРЕТАТОР С ИНЪЕКЦИЕЙ ОДНОЙ ФУНКЦИИ
// ==========================================
static Command parseCommand(String rawLine) {
    String[] parts = rawLine.trim().split("\\s+");
    return switch (parts[0].toLowerCase(Locale.ROOT)) {
        case "move"  -> new Command.Move(Double.parseDouble(parts[1]));
        case "turn"  -> new Command.Turn(Integer.parseInt(parts[1]));
        case "set"   -> new Command.Set(Device.valueOf(parts[1].toUpperCase(Locale.ROOT)));
        case "start" -> new Command.Start();
        case "stop"  -> new Command.Stop();
        default      -> throw new IllegalArgumentException("Unknown command: " + parts[0]);
    };
}

// Теперь make принимает всего ОДНУ функцию-исполнитель вместо пяти
static RobotState make(
        Consumer<String> transfer,
        CommandExecutor executor,
        List<String> commands,
        RobotState initialState
) {
    RobotState currentState = initialState;
    for (String rawLine : commands) {
        if (rawLine.isBlank()) continue;
        try {
            Command cmd = parseCommand(rawLine);
            currentState = executor.apply(transfer, cmd, currentState);
        } catch (Exception e) {
            transfer.accept("ERROR: " + e.getMessage());
        }
    }
    return currentState;
}

// ==========================================
// 5. ВЫЗЫВАЮЩАЯ СТОРОНА
// ==========================================
void main() {
    var program = List.of(
        "move 100",
        "turn -90",
        "set soap",
        "start",
        "move 50",
        "stop"
    );

    IO.println("--- Standard Run ---");
    RobotState state1 = make(IO::println, PureRobot::execute, program, RobotState.initial());
}
