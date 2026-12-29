import java.util.List;
import java.util.Locale;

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

sealed interface Command {
    record Move(double distance) implements Command {}
    record Turn(int angle) implements Command {}
    record Set(Device device) implements Command {}
    record Start() implements Command {}
    record Stop() implements Command {}
}

record StepResult(RobotState state, String output) {}

// ==========================================
// 2. КОНТРАКТЫ / ИНТЕРФЕЙСЫ (Разделение ролей)
// ==========================================

// Контракт 1: Как общаться с физическим/виртуальным роботом (замена transfer_to_cleaner)
@FunctionalInterface
interface CleanerTransport {
    void transfer(String message);
}

// Контракт 2: Как превращать сырой текст в команды
interface CommandParser {
    Command parse(String rawLine);
}

// Контракт 3: Движок расчёта нового состояния (замена прямого вызова модуля pure_robot)
interface RobotEngine {
    StepResult execute(RobotState currentState, Command command);
}

// Контракт 4: Публичный API для клиента
interface CleanerApi {
    void activateCleaner(List<String> code);
    double getX();
    double getY();
    int getAngle();
    Device getState();
}

// ==========================================
// 3. РЕАЛИЗАЦИИ КОМПОНЕНТОВ
// ==========================================

// Реализация вывода в консоль
class ConsoleCleanerTransport implements CleanerTransport {
    @Override
    public void transfer(String message) {
        IO.println("[ROBOT HARDWARE]: " + message);
    }
}

// Реализация парсера DSL
class SimpleCommandParser implements CommandParser {
    @Override
    public Command parse(String rawLine) {
        String[] parts = rawLine.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            throw new IllegalArgumentException("Empty command");
        }
        return switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "move"  -> new Command.Move(Double.parseDouble(parts[1]));
            case "turn"  -> new Command.Turn(Integer.parseInt(parts[1]));
            case "set"   -> new Command.Set(Device.valueOf(parts[1].toUpperCase(Locale.ROOT)));
            case "start" -> new Command.Start();
            case "stop"  -> new Command.Stop();
            default      -> throw new IllegalArgumentException("Unknown command: " + parts[0]);
        };
    }
}

// Чистое функциональное ядро как реализация интерфейса движка
class PureRobotEngine implements RobotEngine {
    @Override
    public StepResult execute(RobotState state, Command command) {
        return switch (command) {
            case Command.Move(double dist) -> {
                double rad = Math.toRadians(state.angle());
                double newX = Math.round((state.x() + dist * Math.cos(rad)) * 100.0) / 100.0;
                double newY = Math.round((state.y() + dist * Math.sin(rad)) * 100.0) / 100.0;
                var next = new RobotState(newX, newY, state.angle(), state.device(), state.isWorking());
                yield new StepResult(next, "POS %s,%s".formatted(newX, newY));
            }
            case Command.Turn(int delta) -> {
                int newAngle = Math.floorMod(state.angle() + delta, 360);
                var next = new RobotState(state.x(), state.y(), newAngle, state.device(), state.isWorking());
                yield new StepResult(next, "ANGLE " + newAngle);
            }
            case Command.Set(Device dev) -> {
                var next = new RobotState(state.x(), state.y(), state.angle(), dev, state.isWorking());
                yield new StepResult(next, "STATE " + dev);
            }
            case Command.Start() -> {
                var next = new RobotState(state.x(), state.y(), state.angle(), state.device(), true);
                yield new StepResult(next, "START WITH " + state.device());
            }
            case Command.Stop() -> {
                var next = new RobotState(state.x(), state.y(), state.angle(), state.device(), false);
                yield new StepResult(next, "STOP");
            }
        };
    }
}

// ==========================================
// 4. СЕРВЕРНЫЙ API С DEPENDENCY INJECTION
// ==========================================
class CleanerApiImpl implements CleanerApi {
    // Зависимости внедряются через интерфейсы, класс ничего не знает о конкретных реализациях
    private final CommandParser parser;
    private final RobotEngine engine;
    private final CleanerTransport transport;

    private RobotState cleanerState;

    public CleanerApiImpl(
            RobotState initialState,
            CommandParser parser,
            RobotEngine engine,
            CleanerTransport transport
    ) {
        this.cleanerState = initialState;
        this.parser = parser;
        this.engine = engine;
        this.transport = transport;
    }

    @Override
    public void activateCleaner(List<String> code) {
        for (String rawLine : code) {
            try {
                Command cmd = parser.parse(rawLine);
                StepResult result = engine.execute(cleanerState, cmd);
                this.cleanerState = result.state();
                transport.transfer(result.output());
            } catch (Exception e) {
                transport.transfer("ERROR: " + e.getMessage());
            }
        }
    }

    @Override public double getX() { return cleanerState.x(); }
    @Override public double getY() { return cleanerState.y(); }
    @Override public int getAngle() { return cleanerState.angle(); }
    @Override public Device getState() { return cleanerState.device(); }
}

// ==========================================
// 5. COMPOSITION ROOT (Сборка зависимостей и запуск)
// ==========================================
void main() {
    // Собираем конкретные реализации только в одной точке - в самом верху (Composition Root)
    CommandParser parser = new SimpleCommandParser();
    RobotEngine engine = new PureRobotEngine();
    CleanerTransport transport = new ConsoleCleanerTransport();

    // Внедряем зависимости в наш API
    CleanerApi cleanerApi = new CleanerApiImpl(
        RobotState.initial(),
        parser,
        engine,
        transport
    );

    // Клиентский код работает строго с интерфейсом CleanerApi
    cleanerApi.activateCleaner(List.of(
        "move 100",
        "turn -90",
        "set soap",
        "start",
        "move 50",
        "stop"
    ));

    IO.println("Final state -> X: %s, Y: %s, Angle: %d, Device: %s"
        .formatted(cleanerApi.getX(), cleanerApi.getY(), cleanerApi.getAngle(), cleanerApi.getState()));
}
