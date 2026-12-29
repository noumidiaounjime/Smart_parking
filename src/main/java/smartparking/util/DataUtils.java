package smartparking.util;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public final class DataUtils {
    private DataUtils() {
    }

    public static <T> List<T> filtrer(List<T> elements, Predicate<T> condition) {
        Objects.requireNonNull(elements, "La liste à filtrer ne peut pas être null.");
        Objects.requireNonNull(condition, "La condition de filtrage ne peut pas être null.");
        return elements.stream().filter(condition).toList();
    }
}
