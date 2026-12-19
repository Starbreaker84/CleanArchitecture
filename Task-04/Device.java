import java.util.Locale;

enum Device {
    WATER, SOAP, BRUSH;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
