package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.exp.IExp;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.StringType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import interpreter.model.value.IValue;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Optional;

public record ReadFileStmt(IExp exp, String varName) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        IDictionary<String, IValue> symTable = state.getSymTable();
        IHeap heap = state.getHeap();
        IDictionary<StringValue, BufferedReader> fileTable = state.getFileTable();

        if (!symTable.isDefined(varName)) {
            throw new StatementException("Variable " + varName + " is not defined in the symbol table.");
        }
        if (!symTable.lookup(varName).getType().equals(new IntType())) {
            throw new StatementException("Variable " + varName + " is not of type int.");
        }

        IValue evaluatedExp = exp.eval(symTable, heap);
        if (!(evaluatedExp instanceof StringValue fileName)) {
            throw new StatementException("Expression " + exp + " does not evaluate to a string.");
        }

        if (!fileTable.isDefined(fileName)) {
            throw new StatementException("File " + fileName.val() + " is not open in the FileTable.");
        }

        BufferedReader reader = fileTable.lookup(fileName);
        try {
            String line = reader.readLine();
            int value = 0;

            if (line != null) {
                value = Integer.parseInt(line.strip());
            }

            symTable.update(varName, new IntValue(value));

        } catch (IOException e) {
            throw new StatementException("Cannot read from file " + fileName.val() + ": " + e.getMessage());
        } catch (NumberFormatException e) {
            throw new StatementException("The value read from file is not an integer.");
        }

        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv) throws MyException {
        if (!exp.typecheck(typeEnv).equals(new StringType()))
            throw new TypeCheckException("readFile: expression " + exp + " is not a string");
        if (!typeEnv.isDefined(varName))
            throw new TypeCheckException("readFile: variable " + varName + " is not declared");
        if (!typeEnv.lookup(varName).equals(new IntType()))
            throw new TypeCheckException("readFile: variable " + varName + " is not an integer");
        return typeEnv;
    }

    @Override
    public String toString() {
        return "readFile(" + exp + ", " + varName + ")";
    }
}