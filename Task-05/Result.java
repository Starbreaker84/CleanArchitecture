sealed interface Result<T, E> {
    record Ok<T, E>(T value) implements Result<T, E> {}
    record Err<T, E>(E error) implements Result<T, E> {}

    default <U> Result<U, E> map(java.util.function.Function<T, U> fn) {
        return switch (this) {
            case Ok(var v) -> new Ok<>(fn.apply(v));
            case Err(var e) -> new Err<>(e);
        };
    }

    default <U> Result<U, E> flatMap(java.util.function.Function<T, Result<U, E>> fn) {
        return switch (this) {
            case Ok(var v) -> fn.apply(v);
            case Err(var e) -> new Err<>(e);
        };
    }
}
