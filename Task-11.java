import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

// ==========================================
// 1. МОДЕЛЬ ДАННЫХ И СОСТОЯНИЕ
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
// 2. БАЗОВЫЙ МОДУЛЬ ЧИСТЫХ ФУНКЦИЙ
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
// 3. СТЕКОВАЯ МАШИНА
// ==========================================

// Контекст выполнения: Стек данных + Состояние робота
record ConcatContext(List<String> stack, RobotState state) {
    static ConcatContext initial() {
        return new ConcatContext(List.of(), RobotState.initial());
    }

    // Положить значение на вершину стека (иммутабельно)
    ConcatContext push(String value) {
        var nextStack = new ArrayList<>(stack);
        nextStack.add(value);
        return new ConcatContext(List.copyOf(nextStack), state);
    }

    // Снять верхний элемент со стека -> пара (значение + обновлённый контекст)
    PopResult pop() {
        if (stack.isEmpty()) {
            throw new IllegalStateException("Stack underflow: не хватает аргументов для команды");
        }
        var nextStack = new ArrayList<>(stack);
        String top = nextStack.removeLast();
        return new PopResult(top, new ConcatContext(List.copyOf(nextStack), state));
    }

    ConcatContext withState(RobotState newState) {
        return new ConcatContext(stack, newState);
    }
}

record PopResult(String value, ConcatContext context) {}

// Слово в словаре конкатенативного языка: функция (Контекст, Транспорт) -> Новый Контекст
@FunctionalInterface
interface Word {
    ConcatContext apply(ConcatContext ctx, Consumer<String> transfer);
}

// Интерпретатор потока токенов
static RobotState evaluateStream(String streamWorkflow, Consumer<String> transfer) {
    // Словарь встроенных слов (команд)
    Map<String, Word> dictionary = Map.of(
        "move", (ctx, tr) -> {
            var popped = ctx.pop();
            double dist = Double.parseDouble(popped.value());
            RobotState nextState = PureRobot.move(tr, dist, popped.context().state());
            return popped.context().withState(nextState);
        },
        "turn", (ctx, tr) -> {
            var popped = ctx.pop();
            int angle = Integer.parseInt(popped.value());
            RobotState nextState = PureRobot.turn(tr, angle, popped.context().state());
            return popped.context().withState(nextState);
        },
        "set", (ctx, tr) -> {
            var popped = ctx.pop();
            Device dev = Device.valueOf(popped.value().toUpperCase(Locale.ROOT));
            RobotState nextState = PureRobot.setState(tr, dev, popped.context().state());
            return popped.context().withState(nextState);
        },
        "start", (ctx, tr) -> {
            RobotState nextState = PureRobot.start(tr, ctx.state());
            return ctx.withState(nextState);
        },
        "stop", (ctx, tr) -> {
            RobotState nextState = PureRobot.stop(tr, ctx.state());
            return ctx.withState(nextState);
        }
    );

    // Прогоняем единую строку-стрим через левую свёртку (reduce)
    String[] tokens = streamWorkflow.trim().split("\\s+");
    ConcatContext finalCtx = ConcatContext.initial();

    for (String token : tokens) {
        if (token.isEmpty()) continue;
        String key = token.toLowerCase(Locale.ROOT);

        Word word = dictionary.get(key);
        if (word != null) {
            // Если токен — известное слово, выполняем его над стеком и состоянием
            finalCtx = word.apply(finalCtx, transfer);
        } else {
            // Иначе это данные (литерал) — просто кладём на стек!
            finalCtx = finalCtx.push(token);
        }
    }

    if (!finalCtx.stack().isEmpty()) {
        transfer.accept("WARNING: на стеке остались неиспользованные значения: " + finalCtx.stack());
    }

    return finalCtx.state();
}

// ==========================================
// 4. КЛИЕНТСКАЯ СТОРОНА
// ==========================================
void main() {
    // Клиент отправляет весь workflow одной строкой в постфиксной нотации
    String workflow = "100 move -90 turn soap set start 50 move stop";

    RobotState finalState = evaluateStream(workflow, IO::println);
    IO.println("Final state: " + finalState);
}
