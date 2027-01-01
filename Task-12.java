import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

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

// Состояние для монады: физическое состояние робота
record CleanerContext(RobotState robot, List<String> logs) {
    static CleanerContext initial() {
        return new CleanerContext(RobotState.initial(), List.of());
    }

    CleanerContext update(RobotState nextRobot, String message) {
        var nextLogs = new ArrayList<>(logs);
        nextLogs.add(message);
        return new CleanerContext(nextRobot, List.copyOf(nextLogs));
    }
}

// ==========================================
// 2. МОНАДА СОСТОЯНИЯ State<S, A>
// ==========================================
@FunctionalInterface
interface State<S, A> {
    record Result<S, A>(A value, S state) {}

    Result<S, A> run(S state);

    static <S, A> State<S, A> pure(A value) {
        return s -> new Result<>(value, s);
    }

    default <B> State<S, B> flatMap(Function<A, State<S, B>> mapper) {
        return s -> {
            Result<S, A> step = this.run(s);
            return mapper.apply(step.value()).run(step.state());
        };
    }

    // Аналог оператора >> (bind без использования промежуточного значения)
    default <B> State<S, B> then(State<S, B> next) {
        return this.flatMap(_ -> next);
    }
}

// ==========================================
// 3. МОНАДИЧЕСКИЕ ОБЁРТКИ НАД PURE_ROBOT
// Каждая функция возвращает не новый RobotState, а отложенное вычисление State<CleanerContext, String>
// ==========================================
final class MonadicRobot {
    private MonadicRobot() {}

    static State<CleanerContext, String> move(double distance) {
        return ctx -> {
            RobotState st = ctx.robot();
            double rad = Math.toRadians(st.angle());
            double newX = Math.round((st.x() + distance * Math.cos(rad)) * 100.0) / 100.0;
            double newY = Math.round((st.y() + distance * Math.sin(rad)) * 100.0) / 100.0;

            String msg = "POS %s,%s".formatted(newX, newY);
            var nextRobot = new RobotState(newX, newY, st.angle(), st.device(), st.isWorking());
            return new State.Result<>(msg, ctx.update(nextRobot, msg));
        };
    }

    static State<CleanerContext, String> turn(int deltaAngle) {
        return ctx -> {
            RobotState st = ctx.robot();
            int newAngle = Math.floorMod(st.angle() + deltaAngle, 360);

            String msg = "ANGLE " + newAngle;
            var nextRobot = new RobotState(st.x(), st.y(), newAngle, st.device(), st.isWorking());
            return new State.Result<>(msg, ctx.update(nextRobot, msg));
        };
    }

    static State<CleanerContext, String> setState(Device newDevice) {
        return ctx -> {
            RobotState st = ctx.robot();
            String msg = "STATE " + newDevice;
            var nextRobot = new RobotState(st.x(), st.y(), st.angle(), newDevice, st.isWorking());
            return new State.Result<>(msg, ctx.update(nextRobot, msg));
        };
    }

    static State<CleanerContext, String> start() {
        return ctx -> {
            RobotState st = ctx.robot();
            String msg = "START WITH " + st.device();
            var nextRobot = new RobotState(st.x(), st.y(), st.angle(), st.device(), true);
            return new State.Result<>(msg, ctx.update(nextRobot, msg));
        };
    }

    static State<CleanerContext, String> stop() {
        return ctx -> {
            RobotState st = ctx.robot();
            String msg = "STOP";
            var nextRobot = new RobotState(st.x(), st.y(), st.angle(), st.device(), false);
            return new State.Result<>(msg, ctx.update(nextRobot, msg));
        };
    }
}

// ==========================================
// 4. КЛИЕНТСКИЙ КОД (Декларативный конвейер)
// ==========================================
void main() {
    // 1. Строим цепочку вычислений (полный аналог: move(100) >> turn(-90) >> set_state(SOAP) ...)
    // В этот момент ни одна команда ещё НЕ выполнилась! Мы просто скомпоновали функции.
    State<CleanerContext, String> workflow = MonadicRobot.move(100)
        .then(MonadicRobot.turn(-90))
        .then(MonadicRobot.setState(Device.SOAP))
        .then(MonadicRobot.start())
        .then(MonadicRobot.move(50))
        .then(MonadicRobot.stop());

    // 2. А вот и пример с bind (flatMap), когда следующий шаг зависит от результата предыдущего:
    State<CleanerContext, String> dynamicWorkflow = workflow.flatMap(lastMsg -> {
        // Если последняя команда была STOP, сделаем контрольный поворот на 180 градусов
        if ("STOP".equals(lastMsg)) {
            return MonadicRobot.turn(180);
        }
        return State.pure("NO EXTRA TURN");
    });

    // 3. Запускаем всю собранную монаду на начальном состоянии (только здесь происходят расчёты)
    State.Result<CleanerContext, String> finalResult = dynamicWorkflow.run(CleanerContext.initial());

    // 4. Выводим накопленный фоновый лог и итоговое состояние
    finalResult.state().logs().forEach(IO::println);
    IO.println("Final RobotState: " + finalResult.state().robot());
}
