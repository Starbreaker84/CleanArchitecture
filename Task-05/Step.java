record Step(RobotState state, String output) {
    static Step initial() {
        return new Step(RobotState.initial(), "");
    }
}
