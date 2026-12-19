sealed interface Command {
    record Move(double distance) implements Command {}
    record Turn(int angle) implements Command {}
    record Set(Device device) implements Command {}
    record Start() implements Command {}
    record Stop() implements Command {}
}
