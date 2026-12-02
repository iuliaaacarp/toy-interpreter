package interpreter.model.stmt;

import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.BoolType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() {
        state = PrgState.of(new NopStmt());
        try { state.getExeStack().pop(); } catch (Exception ignored) {}
    }

    @Test
    void varDeclAddsVariableWithDefaultValue() throws Exception {
        new VarDeclStmt("v", new IntType()).execute(state);
        assertTrue(state.getSymTable().isDefined("v"));
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));
    }

    @Test
    void redeclaredVariableThrows() throws Exception {
        new VarDeclStmt("v", new IntType()).execute(state);
        var ex = assertThrows(StatementException.class, () -> new VarDeclStmt("v", new BoolType()).execute(state));
        assertTrue(ex.getMessage().contains("already declared"));
    }

    @Test
    void assignUpdatesVariableValue() throws Exception {
        state.getSymTable().put("v", new IntValue(0));
        new AssignStmt("v", new ValueExp(new IntValue(5))).execute(state);
        assertEquals(new IntValue(5), state.getSymTable().lookup("v"));
    }

    @Test
    void assignmentToUndeclaredVariableThrows() {
        var ex = assertThrows(StatementException.class, () -> new AssignStmt("v", new ValueExp(new IntValue(5))).execute(state));
        assertTrue(ex.getMessage().contains("not declared"));
    }

    @Test
    void typeMismatchInAssignmentThrows() {
        state.getSymTable().put("v", new IntValue(0));
        var ex = assertThrows(StatementException.class, () -> new AssignStmt("v", new ValueExp(new BoolValue(true))).execute(state));
        assertTrue(ex.getMessage().contains("do not match"));
    }

    @Test
    void ifStmtPushesCorrectBranch() throws Exception {
        IStmt thenS = new PrintStmt(new ValueExp(new IntValue(1)));
        IStmt elseS = new PrintStmt(new ValueExp(new IntValue(2)));

        new IfStmt(new ValueExp(new BoolValue(true)), thenS, elseS).execute(state);
        assertEquals(thenS, state.getExeStack().pop());
    }

    @Test
    void nonBooleanIfConditionThrows() {
        var ex = assertThrows(StatementException.class, () ->
                new IfStmt(new ValueExp(new IntValue(1)), new NopStmt(), new NopStmt()).execute(state));
        assertTrue(ex.getMessage().contains("not a boolean"));
    }

    @Test
    void compStmtPushesInCorrectOrder() throws Exception {
        IStmt s1 = new NopStmt();
        IStmt s2 = new PrintStmt(new ValueExp(new IntValue(5)));

        new CompStmt(s1, s2).execute(state);

        assertEquals(s1, state.getExeStack().pop());
        assertEquals(s2, state.getExeStack().pop());
    }

    @Test
    void printStmtAddsToOutList() throws Exception {
        new PrintStmt(new ValueExp(new IntValue(42))).execute(state);
        assertTrue(state.getOut().toString().contains("42"), "Output list should contain the printed value");
    }

    @Test
    void nopStmtDoesNothingToState() throws Exception {
        assertTrue(new NopStmt().execute(state).isEmpty(), "NopStmt should not create a new thread");
        assertTrue(state.getExeStack().isEmpty(), "ExeStack should remain empty");
    }

    @Test
    void ifStmtPushesElseBranchWhenConditionIsFalse() throws Exception {
        IStmt thenS = new PrintStmt(new ValueExp(new IntValue(1)));
        IStmt elseS = new PrintStmt(new ValueExp(new IntValue(2)));

        new IfStmt(new ValueExp(new BoolValue(false)), thenS, elseS).execute(state);

        assertEquals(elseS, state.getExeStack().pop());
    }

    @Test
    void varDeclStringHasEmptyDefaultValue() throws Exception {
        new VarDeclStmt("s", new StringType()).execute(state);
        assertTrue(state.getSymTable().isDefined("s"));
        assertEquals(new StringValue(""), state.getSymTable().lookup("s"));
    }

    @Test
    void varDeclRefHasDefaultValueZeroAndLocationType() throws Exception {
        new VarDeclStmt("r", new RefType(new IntType())).execute(state);
        assertTrue(state.getSymTable().isDefined("r"));
        assertEquals(new RefValue(0, new IntType()), state.getSymTable().lookup("r"));
    }

    @Test
    void statementsOfA2ToA4ReturnEmptyOptional(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("test.in");
        Files.writeString(file, "10\n");

        assertTrue(new NopStmt().execute(state).isEmpty());
        assertTrue(new VarDeclStmt("v", new IntType()).execute(state).isEmpty());
        assertTrue(new AssignStmt("v", new ValueExp(new IntValue(5))).execute(state).isEmpty());
        assertTrue(new PrintStmt(new VarExp("v")).execute(state).isEmpty());
        assertTrue(new CompStmt(new NopStmt(), new NopStmt()).execute(state).isEmpty());
        assertTrue(new IfStmt(new ValueExp(new BoolValue(true)), new NopStmt(), new NopStmt()).execute(state).isEmpty());
        assertTrue(new WhileStmt(new ValueExp(new BoolValue(false)), new NopStmt()).execute(state).isEmpty());

        assertTrue(new VarDeclStmt("r", new RefType(new IntType())).execute(state).isEmpty());
        assertTrue(new NewStmt("r", new ValueExp(new IntValue(20))).execute(state).isEmpty());
        assertTrue(new WriteHeapStmt("r", new ValueExp(new IntValue(30))).execute(state).isEmpty());

        var fileExp = new ValueExp(new StringValue(file.toString()));
        assertTrue(new OpenRFileStmt(fileExp).execute(state).isEmpty());
        assertTrue(new ReadFileStmt(fileExp, "v").execute(state).isEmpty());
        assertTrue(new CloseRFileStmt(fileExp).execute(state).isEmpty());
    }
}