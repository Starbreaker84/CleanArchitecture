Анализируя свой предыдущий подход я пришёл к двум возможным решениям:

**1. Состояние у клиента**

API сервера становится полностью без сохранения состояния (StatelessCleanerApi): на вход он принимает текущее состояние и команду (или пакет команд), а на выходе возвращает новое состояние и лог ответа (Step или ProgramResult(RobotState, List<String>)). Клиент сам хранит свой RobotState и при следующем вызове отправляет его обратно на сервер. Серверу вообще плевать, какой инстанс обработает запрос.

**2. Состояние во внешней БД/кэше**

Сервер не хранит RobotState, а при каждом запросе достаёт его по clientId из условного Redis/БД, прогоняет через чистое ядро и сохраняет новое состояние обратно. Сами инстансы приложения остаются полностью stateless.

Вот так могло бы выглядеть обновленное API:
```Java
public record ProgramResult(RobotState newState, List<String> outputs) {}

public interface StatelessCleanerApi {
    // Выполнение пакета команд (make из примера)
    ProgramResult List<String> executeScript(List<String> commands, RobotState state);

    // Точечные команды управления
    ProgramResult String move(double distance, RobotState state);
    ProgramResult String turn(int angle, RobotState state);
    ProgramResult String setDevice(String deviceName, RobotState state);
    ProgramResult String start(RobotState state);
    ProgramResult String stop(RobotState state);
}
```
