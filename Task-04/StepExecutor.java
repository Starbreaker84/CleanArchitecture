public class StepExecutor() {
  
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
}
