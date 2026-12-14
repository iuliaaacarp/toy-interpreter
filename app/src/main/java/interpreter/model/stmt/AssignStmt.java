package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.exp.IExp;
import interpreter.model.type.IType;
import interpreter.model.value.IValue;

import java.util.Optional;

public record AssignStmt(String id, IExp exp) implements IStmt{
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        IDictionary<String, IValue> symTable = state.getSymTable();
        IHeap heap = state.getHeap();
        if (!symTable.isDefined(id)){
            throw new StatementException("Variable " + id + " is not declared");
        }

        IValue val = exp.eval(symTable, heap);
        IType declaredType = symTable.lookup(id).getType();

        if (!val.getType().equals(declaredType)){
            throw new StatementException("Declared type of variable " + id +
                    " and type of the assigned expression do not match");
        }

        symTable.update(id, val);
        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        if (!typeEnv.isDefined(id))
            throw new TypeCheckException("variable " + id + " is not declared");
        IType typeVar = typeEnv.lookup(id);
        IType typeExp = exp.typecheck(typeEnv);
        if (!typeVar.equals(typeExp))
            throw new TypeCheckException("assignment " + this + ": the variable has type "
                    + typeVar + ", the expression has type " + typeExp);
        return typeEnv;
    }

    @Override
    public String toString() {
        return id + " = " + exp;
    }
}
