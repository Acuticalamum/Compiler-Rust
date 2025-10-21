package parser;

abstract class Statement{}

class LetStatement extends Statement{
    public Pattern pat;
    public Expression expr;
    public LetStatement(Pattern pat, Expression expr){
        this.pat = pat;
        this.expr = expr;
    }
}

class ExprStatement extends Statement{
    public Expression expr;
    public ExprStatement(Expression expr){
        this.expr = expr;
    }
}