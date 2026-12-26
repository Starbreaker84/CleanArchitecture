import java.util.List;
import java.util.stream.Gatherers;

public class ProgramExecutor {
  static Step applyCommand(RobotState state, Command command) {
    return switch (command) {
        case Command.Move(double dist) -> {
            double rad = Math.toRadians(state.angle());
            long newX = state.x() + Math.round(dist * Math.cos(rad));
            long newY = state.y() + Math.round(dist * Math.sin(rad));
            var next = new RobotState(newX, newY, state.angle(), state.device(), state.isWorking());
            yield new Step(next, "POS %s,%s".formatted(formatCoord(newX), formatCoord(newY)));
        }
        case Command.Turn(int delta) -> {
            int newAngle = Math.floorMod(state.angle() + delta, 360);
            var next = new RobotState(state.x(), state.y(), newAngle, state.device(), state.isWorking());
            yield new Step(next, "ANGLE " + newAngle);
        }
        case Command.Set(Device dev) -> {
            var next = new RobotState(state.x(), state.y(), state.angle(), dev, state.isWorking());
            yield new Step(next, "STATE " + dev);
        }
        case Command.Start() -> {
            var next = new RobotState(state.x(), state.y(), state.angle(), state.device(), true);
            yield new Step(next, "START WITH " + state.device());
        }
        case Command.Stop() -> {
            var next = new RobotState(state.x(), state.y(), state.angle(), state.device(), false);
            yield new Step(next, "STOP");
        }
    };
  }

  static Step transition(Step current, Result<Command, String> parsedLine) {
    return switch (parsedLine) {
        case Result.Ok(var cmd) -> applyCommand(current.state(), cmd);
        case Result.Err(var err) -> new Step(current.state(), "ERROR: " + err);
    };
  }

  static String formatCoord(double val) {
      double rounded = Math.round(val * 100.0) / 100.0;
      return (rounded == (long) rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
  }

  static List<String> runProgram(List<String> rawCommands) {
    return rawCommands.stream()
        .map(Parser::parseCommand)                // 1. Парсим всё в данные (AST или Ошибки)
        .gather(Gatherers.scan(                   // 2. Левая свёртка с сохранением промежуточных шагов!
            Step::initial,
            ProgramExecutor::transition
        ))
        .map(Step::output)                        // 3. Достаём только строки вывода
        .toList();
  }
}
