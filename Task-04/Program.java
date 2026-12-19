import java.util.List;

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
            Command cmd = Parser.parseCommand(line);
            StepResult result = StepExecutor.execute(currentState, cmd);
            currentState = result.state();
            IO.println(result.output());
        } catch (IllegalArgumentException e) {
            IO.println("ERROR [" + line + "]: " + e.getMessage());
        }
    }
}
