package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {

    @Test
    void idsAreDistinct() {
        PrgState p1 = PrgState.of(new NopStmt());
        PrgState p2 = PrgState.of(new NopStmt());
        assertNotEquals(p1.getId(), p2.getId());
    }

    @Test
    void isNotCompletedReflectsExecutionStack() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep(); // empties the stack
        assertThrows(StatementException.class, state::oneStep);
    }

    @Test
    void toStringAndToLogStringStartWithId() {
        PrgState state = PrgState.of(new NopStmt());
        String expectedPrefix = "Id: " + state.getId() + "\n";
        assertTrue(state.toString().startsWith(expectedPrefix));
        assertTrue(state.toLogString().startsWith(expectedPrefix));
    }

    @Test
    void concurrentCreationProducesDistinctIds() {
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 1_000).forEach(i ->
                    executor.submit(() -> ids.add(PrgState.of(new NopStmt()).getId())));
        }
        assertEquals(1_000, ids.size());
    }
}
