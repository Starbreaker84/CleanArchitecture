Клиентский API должен выглядеть как простой фасад (сервис или контроллер), который полностью прячет функциональное ядро и текущее состояние робота внутри сервера.

Клиент вообще не знает ни про иммутабельные состояния, ни про функции перехода. Для него робот - это чёрный ящик, которому можно просто отдавать приказы и получать ответ.

Пример такого интерфейса может выглядеть вот так:
```Java
import java.util.List;

// 1. Публичный API для клиента (никаких упоминаний RobotState или PureRobot)
public interface CleanerApi {
    // Выполнение пакета команд (make из примера)
    List<String> executeScript(List<String> commands);

    // Точечные команды управления
    String move(double distance);
    String turn(int angle);
    String setDevice(String deviceName);
    String start();
    String stop();
}
```
