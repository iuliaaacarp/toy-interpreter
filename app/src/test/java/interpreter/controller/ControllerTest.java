package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.IRepository;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {
    @TempDir
    Path dir;

    private IStmt validProgram;
    private IStmt invalidProgram;

    private PrgState run(IStmt program) throws Exception  {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        return state;
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void logFileContainsTheFourSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:");
        assertTrue(0 <= a && a < b && b < c && c < d);
    }

    @Test
    void example1PrintsTwo() throws Exception  {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void example2PrintsEighteen() throws Exception  {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void ex4WithEmptyFilePrintsTwoZeros() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");

        PrgState s = run(Examples.fileExample(in.toString()));

        assertEquals(2, s.getOut().toList().size());
        assertEquals(new IntValue(0), s.getOut().get(0));
        assertEquals(new IntValue(0), s.getOut().get(1));
    }

    @Test
    void ex5PrintsFiveUsingRelationalOperator() throws Exception {
        PrgState s = run(Examples.EX5);
        assertEquals(1, s.getOut().toList().size());
        assertEquals(new IntValue(5), s.getOut().get(0));
    }

    @Test
    void oneStepOnEmptyStackThrows() {
        PrgState state = PrgState.of(new NopStmt());
        try { state.getExeStack().pop(); } catch (Exception ignored) {}

        Controller controller = new Controller(new Repository(state, dir.resolve("empty.txt").toString()), false);

        assertThrows(StatementException.class, state::oneStep);
    }

    @BeforeEach
    void setUp() {
        validProgram = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", new ValueExp(new IntValue(5)))
        );

        invalidProgram = new AssignStmt("v", new ValueExp(new IntValue(5)));
    }

    @Test
    void allStepExecutesValidProgramCorrectly() throws Exception  {
        PrgState state = PrgState.of(validProgram);
        IRepository repo = new Repository(state, dir.resolve("valid_log.txt").toString());

        Controller controller = new Controller(repo, false);

        controller.allStep();

        assertTrue(state.getExeStack().isEmpty(), "Execution stack should be empty after execution");
        assertTrue(state.getSymTable().isDefined("v"), "Variable 'v' should be in the symbol table");
        assertEquals(new IntValue(5), state.getSymTable().lookup("v"), "Variable 'v' should equal 5");
    }

    @Test
    void allStepThrowsExceptionForInvalidProgram() {
        PrgState state = PrgState.of(invalidProgram);
        IRepository repo = new Repository(state, dir.resolve("invalid_log.txt").toString());
        Controller controller = new Controller(repo, false);

        var ex = assertThrows(MyException.class, controller::allStep);
        assertTrue(ex.getMessage().contains("not declared"), "Exception message should mention undeclared variable");
    }

    @Test
    void removeCompletedPrgKeepsOnlyRunningStates() throws MyException {
        PrgState running = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();

        Controller controller = new Controller(
                new Repository(running, dir.resolve("rem.txt").toString()), false);

        List<PrgState> result = controller.removeCompletedPrg(List.of(running, completed));
        assertEquals(List.of(running), result);
    }

    @Test
    void example11RunsForkAndProducesExpectedState() throws Exception {
        PrgState main = PrgState.of(Examples.EX11);
        IRepository repo = new Repository(main, dir.resolve("log11.txt").toString());
        new Controller(repo, false).allStep();

        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));

        PrgState child = repo.getPrgList().stream()
                .filter(p -> p.getId() != main.getId())
                .findFirst()
                .orElseThrow();
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), child.getSymTable().lookup("a"));

        assertEquals(1, main.getHeap().getContent().size());
        assertEquals(new IntValue(30), main.getHeap().get(1));

        List<IValue> out = main.getOut().toList();
        assertEquals(4, out.size());
        assertEquals(1, Collections.frequency(out, new IntValue(10)));
        assertEquals(1, Collections.frequency(out, new IntValue(32)));
        assertEquals(2, Collections.frequency(out, new IntValue(30)));
    }

    @Test
    void garbageCollectorKeepsLocationReachableOnlyFromChildThread() throws Exception {
        IStmt program = new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(new ForkStmt(
                                new CompStmt(new NopStmt(),
                                        new CompStmt(new NopStmt(),
                                                new PrintStmt(new ReadHeapExp(new VarExp("v")))))),
                                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(30))),
                                        new CompStmt(new NopStmt(), new NopStmt())))));

        PrgState main = run(program);
        assertEquals(List.of(new IntValue(20)), main.getOut().toList());
    }

    @Test
    void multipleAndNestedForksExecuteAllThreads() throws Exception {
        // fork(print(2); fork(print(3))); fork(print(4)); print(1)
        IStmt program = new CompStmt(
                new ForkStmt(new CompStmt(
                        new PrintStmt(new ValueExp(new IntValue(2))),
                        new ForkStmt(new PrintStmt(new ValueExp(new IntValue(3)))))),
                new CompStmt(
                        new ForkStmt(new PrintStmt(new ValueExp(new IntValue(4)))),
                        new PrintStmt(new ValueExp(new IntValue(1)))));

        PrgState main = run(program);
        List<IValue> out = main.getOut().toList();
        assertEquals(4, out.size());
        assertTrue(out.containsAll(List.of(
                new IntValue(1), new IntValue(2), new IntValue(3), new IntValue(4))));
    }

    @Test
    void errorInChildThreadPropagatesAsMyException() {
        IStmt program = new ForkStmt(new AssignStmt("undeclared", new ValueExp(new IntValue(1))));
        PrgState state = PrgState.of(program);
        IRepository repo = new Repository(state, dir.resolve("child_err.txt").toString());
        Controller controller = new Controller(repo, false);

        var ex = assertThrows(StatementException.class, controller::allStep);
        assertTrue(ex.getMessage().contains("not declared"));
    }
}