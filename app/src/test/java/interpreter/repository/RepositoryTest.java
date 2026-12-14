package interpreter.repository;

import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {
    @TempDir
    Path dir;

    @Test
    void getPrgListReturnsDefensiveCopy() {
        PrgState p1 = PrgState.of(new NopStmt());
        Repository repo = new Repository(p1, dir.resolve("log.txt").toString());

        List<PrgState> list = repo.getPrgList();
        list.clear();

        assertEquals(1, repo.getPrgList().size());
        assertSame(p1, repo.getPrgList().getFirst());
    }

    @Test
    void setPrgListStoresDefensiveCopy() {
        PrgState p1 = PrgState.of(new NopStmt());
        PrgState p2 = PrgState.of(new NopStmt());
        Repository repo = new Repository(p1, dir.resolve("log2.txt").toString());

        List<PrgState> updated = new ArrayList<>(List.of(p1, p2));
        repo.setPrgList(updated);
        updated.clear();

        assertEquals(2, repo.getPrgList().size());
    }

    @Test
    void logPrgStateExecWritesStateStartingWithId() throws Exception {
        PrgState p1 = PrgState.of(new NopStmt());
        Path logPath = dir.resolve("repo_log.txt");
        Repository repo = new Repository(p1, logPath.toString());

        repo.logPrgStateExec(p1);

        String content = Files.readString(logPath);
        assertTrue(content.startsWith("Id: " + p1.getId() + "\n"));
    }
}
