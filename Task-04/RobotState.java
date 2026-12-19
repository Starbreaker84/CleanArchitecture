record RobotState(long x, long y, int angle, Device device, boolean isWorking) {
    static RobotState initial() {
        return new RobotState(0, 0, 0, Device.WATER, false);
    }
}
