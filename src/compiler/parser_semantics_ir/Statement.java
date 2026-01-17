package parser_semantics_ir;

abstract class Statement {
    Scope scope;
}

class LetStatement extends Statement{
    public Pattern pat;
    public Expression expr;
    public Type type;
    public ExprStatement selfStatement;
    public LetStatement(Pattern pat, Expression expr, Type type) {
        this.pat = pat;
        this.expr = expr;
        this.type = type;
        this.selfStatement = new ExprStatement(expr);
    }
}

class ExprStatement extends Statement{
    public Expression expr;
    public ExprStatement(Expression expr){
        this.expr = expr;
    }
}