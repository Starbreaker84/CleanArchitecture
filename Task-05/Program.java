void main() {
    var program = List.of(
        "move 100",
        "turn -90",
        "set soap",
        "invalid_cmd 123",
        "start",
        "move 50",
        "stop"
    );

    // Весь ввод-вывод в самом конце, после завершения всех чистых вычислений
    ProgramExecutor.runProgram(program).forEach(IO::println);
}
