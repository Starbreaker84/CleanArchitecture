public class Parser {
  static Result<String[], String> parseArgCount(String[] parts, int expected) {
    return (parts.length - 1 == expected)
        ? new Result.Ok<>(parts)
        : new Result.Err<>("Command '%s' expects %d args".formatted(parts[0], expected));
  }

  static Result<Double, String> parseDouble(String val) {
      try { return new Result.Ok<>(Double.parseDouble(val)); }
      catch (NumberFormatException e) { return new Result.Err<>("Invalid number: " + val); }
  }
  
  static Result<Integer, String> parseInt(String val) {
      try { return new Result.Ok<>(Integer.parseInt(val)); }
      catch (NumberFormatException e) { return new Result.Err<>("Invalid int: " + val); }
  }
  
  static Result<Device, String> parseDevice(String val) {
      try { return new Result.Ok<>(Device.valueOf(val.toUpperCase(Locale.ROOT))); }
      catch (IllegalArgumentException e) { return new Result.Err<>("Unknown device: " + val); }
  }
}
