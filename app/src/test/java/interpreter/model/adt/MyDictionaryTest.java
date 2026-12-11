package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MyDictionaryTest {
    private IDictionary<String, Integer> dictionary;

    @BeforeEach
    void setUp() {
        dictionary = new MyDictionary<>();
    }

    @Test
    void putAndLookupWorkCorrectly() throws ADTException {
        dictionary.put("a", 10);
        assertTrue(dictionary.isDefined("a"));
        assertEquals(10, dictionary.lookup("a"));
    }

    @Test
    void updateChangesExistingValue() throws ADTException {
        dictionary.put("a", 10);
        dictionary.update("a", 20);
        assertEquals(20, dictionary.lookup("a"));
    }

    @Test
    void removeDeletesKey() throws Exception {
        dictionary.put("a", new IntValue(1).val());
        dictionary.remove("a");
        assertFalse(dictionary.isDefined("a"));
    }

    @Test
    void removeMissingKeyThrows() {
        assertThrows(Exception.class, () -> dictionary.remove("missing_key")); // Adjust to ADTException if applicable
    }

    @Test
    void lookupMissingKeyThrows() {
        var ex = assertThrows(ADTException.class, () -> dictionary.lookup("missing"));
        assertEquals("Key missing is not defined", ex.getMessage());
    }

    @Test
    void updateMissingKeyThrows() {
        assertThrows(ADTException.class, () -> dictionary.update("missing", 5));
    }

    @Test
    void copyCreatesIndependentDictionaryWithSameEntries() throws ADTException {
        dictionary.put("a", 10);
        dictionary.put("b", 20);
        IDictionary<String, Integer> copy = dictionary.copy();

        assertNotSame(dictionary, copy);
        assertEquals(10, copy.lookup("a"));
        assertEquals(20, copy.lookup("b"));

        copy.update("a", 99);
        copy.put("c", 30);

        assertEquals(10, dictionary.lookup("a"));
        assertFalse(dictionary.isDefined("c"));
    }

    @Test
    void concurrentPutsDoNotLoseEntries() {
        IDictionary<Integer, Integer> shared = new MyDictionary<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i ->
                    executor.submit(() -> shared.put(i, i)));
        }
        assertEquals(10_000, shared.toMap().size());
    }
}