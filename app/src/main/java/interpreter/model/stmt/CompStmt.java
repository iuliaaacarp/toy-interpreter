package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IStack;
import interpreter.model.type.IType;

import java.util.Optional;

public record CompStmt(IStmt first, IStmt second) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException{
        IStack<IStmt> stack = state.getExeStack();
        stack.push(second);
        stack.push(first);
        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        return second.typecheck(first.typecheck(typeEnv));
    }

    @Override
    public String toString() {
        return "(" + first + "; " + second + ")";
    }
}
