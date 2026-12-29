import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

// ==========================================
// 1. МОДЕЛЬ ДАННЫХ (Иммутабельные структуры)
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

// ==========================================
// 2. СИГНАТУРЫ ОТДЕЛЬНЫХ ФУНКЦИЙ
// Вместо одного жирного интерфейса RobotEngine — отдельные типы функций под каждую задачу
// ==========================================
@FunctionalInterface
interface MoveFn {
    RobotState apply(Consumer<String> transfer, double distance, RobotState state);
}

@FunctionalInterface
interface TurnFn {
    RobotState apply(Consumer<String> transfer, int angle, RobotState state);
}

@FunctionalInterface
interface SetDeviceFn {
    RobotState apply(Consumer<String> transfer, Device device, RobotState state);
}

@FunctionalInterface
interface ActionFn {
    RobotState apply(Consumer<String> transfer, RobotState state);
}

// ==========================================
// 3. БАЗОВЫЙ МОДУЛЬ ЧИСТЫХ ФУНКЦИЙ (аналог pure_robot.py)
// ==========================================
final class PureRobot {
    private PureRobot() {}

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
// 4. ФУНКЦИОНАЛЬНАЯ ИНЪЕКЦИЯ ЗАВИСИМОСТЕЙ
// Каждая зависимость передаётся отдельным параметром-функцией при вызове!
// ==========================================
static RobotState make(
        Consumer<String> transfer,
        MoveFn moveFn,
        TurnFn turnFn,
        SetDeviceFn setDeviceFn,
        ActionFn startFn,
        ActionFn stopFn,
        List<String> commands,
        RobotState initialState
) {
    RobotState currentState = initialState;

    for (String rawLine : commands) {
        String[] parts = rawLine.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) continue;

        currentState = switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "move"  -> moveFn.apply(transfer, Double.parseDouble(parts[1]), currentState);
            case "turn"  -> turnFn.apply(transfer, Integer.parseInt(parts[1]), currentState);
            case "set"   -> setDeviceFn.apply(transfer, Device.valueOf(parts[1].toUpperCase(Locale.ROOT)), currentState);
            case "start" -> startFn.apply(transfer, currentState);
            case "stop"  -> stopFn.apply(transfer, currentState);
            default -> {
                transfer.accept("ERROR: Unknown command " + parts[0]);
                yield currentState;
            }
        };
    }

    return currentState;
}

// ==========================================
// 5. ВЫЗЫВАЮЩАЯ СТОРОНА (Composition / Injection в момент вызова)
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

    // Передаём все функции как параметры напрямую (Method References)
    RobotState finalState = make(
        IO::println,           // функция вывода (transfer_to_cleaner)
        PureRobot::move,       // функция движения
        PureRobot::turn,       // функция поворота
        PureRobot::setState,   // функция смены устройства
        PureRobot::start,      // функция запуска
        PureRobot::stop,       // функция остановки
        program,
        RobotState.initial()
    );

    IO.println("Final state: " + finalState);
}
