package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.adt.IStack;
import interpreter.model.exp.IExp;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IValue;

import java.util.Optional;

public record WhileStmt(IExp cond, IStmt body) implements IStmt { // S13
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        IDictionary<String, IValue> symTable = state.getSymTable();
        IHeap heap = state.getHeap();
        IValue evaluatedCond = cond.eval(symTable, heap);

        if (!(evaluatedCond instanceof BoolValue(boolean boolCond))) {
            throw new StatementException("while: condition " + cond + " is not a boolean");
        }

        if (boolCond) {
            IStack<IStmt> stack = state.getExeStack();
            stack.push(this);
            stack.push(body);
        }
        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv) throws MyException {
        if (!cond.typecheck(typeEnv).equals(new BoolType()))
            throw new TypeCheckException("the condition of " + this + " is not a boolean");
        body.typecheck(typeEnv.copy());
        return typeEnv;
    }

    @Override public String toString() {
        return "(while (" + cond + ") " + body + ")";
    }
}
