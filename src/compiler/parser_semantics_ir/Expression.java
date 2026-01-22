package parser_semantics_ir;
import java.util.*;

import lexer.TokenType;

public abstract class Expression {}

class SingleOpExpr extends Expression {
    public String op;
    public Expression rhs;
    public boolean mut;
    public SingleOpExpr(String op, Expression rhs, boolean mut) {
        this.op = op;
        this.rhs = rhs;
        this.mut = mut;
    }
}

class DoubleOpExpr extends Expression {
    public Expression lhs;
    public Expression rhs;
    public String op;
    public Type type;
    public Statement selfStatement;
    public DoubleOpExpr(Expression lhs, Expression rhs, String op, Type type, Statement selfStatement) {
        this.lhs = lhs;
        this.rhs = rhs;
        this.op = op;
        this.type = type;
        this.selfStatement = selfStatement;
    }
}

class IdentifierExpr extends Expression {
    public String name;
    public IdentifierExpr(String name) {
        this.name = name;
    }
}

class LiteralExpr extends Expression {
    public Object value;
    public TokenType type;
    public LiteralExpr(Object value, TokenType type) {
        this.value = value;
        this.type = type;
    }
}

class FunctionExpr extends Expression {
    public Expression func;
    public List<Expression> args;
    public FunctionExpr(Expression func,  List<Expression> args) {
        this.func = func;
        this.args = args;
    }
}

class MethodExpr extends Expression {
    public Expression obj;
    public String method;
    public List<Expression> args;
    public MethodExpr(Expression obj, String method, List<Expression> args) {
        this.obj = obj;
        this.method = method;
        this.args = args;
    }
}

class IndexExpr extends Expression {
    public Expression arr;
    public Expression id;
    public IndexExpr(Expression arr, Expression id) {
        this.arr = arr;
        this.id = id;
    }
}

class LoopExpr extends Expression {
    public BlockExpr body;
    public LoopExpr (BlockExpr body) {
        this.body = body;
    }
}

class BlockExpr extends Expression {
    public List<Statement> statements;
    public Expression value;
    public BlockExpr(List<Statement> statements, Expression value) {
        this.statements = statements;
        this.value = value;
    }
}

class IfExpr extends Expression {
    public Expression cond;
    public BlockExpr thenExpr;
    public Expression elseExpr;
    public Statement selfStatement;
    public Statement elseStatement;
    public IfExpr(Expression cond, BlockExpr thenExpr, Expression elseExpr) {
        this.cond = cond;
        this.thenExpr = thenExpr;
        this.elseExpr = elseExpr;
        this.elseStatement = new ExprStatement(elseExpr);
    }
}

class BreakExpr extends Expression {
    public Expression value;
    public BreakExpr(Expression value) {
        this.value = value;
    }
}

class ContinueExpr extends Expression {

}

class ReturnExpr extends Expression {
    public Expression ret;
    public ReturnExpr(Expression ret) {
        this.ret = ret;
    }
}

class WhileExpr extends Expression {
    public Expression cond;
    public BlockExpr body;
    public WhileExpr(Expression cond, BlockExpr body) {
        this.cond = cond;
        this.body = body;
    }
}

class GroupExpr extends Expression {
    public Expression expr;
    public GroupExpr(Expression expr) {
        this.expr = expr;
    }
}

class ArrayExpr extends Expression {
    public List<Expression> items;
    public boolean semicolon;
    /*
        semicolon == true: [val; num];
        semicolon == false: [num_1, num_2 .. num_k];
    */
    public ArrayExpr(List<Expression> items, boolean semicolon) {
        this.items = items;
        this.semicolon = semicolon;
    }
}

class PathExpr extends Expression {
    public String parent;
    public String child;
    public PathExpr(String parent, String child) {
        this.parent = parent;
        this.child = child;
    }
}

class FieldExpr extends Expression {
    public String name;
    public Expression member;
    public FieldExpr(String name, Expression member) {
        this.name = name;
        this.member = member;
    }
}

class StructExprField {
    public String name;
    public Expression value;
    public StructExprField(String name, Expression value) {
        this.name = name;
        this.value = value;
    }
}

class StructExpr extends Expression {
    public String name;
    public String sub;
    public List<StructExprField> fields;
    public StructExpr(String name, String sub, List<StructExprField> fields) {
        this.name = name;
        this.sub = sub;
        this.fields = fields;
    }
}

class UnderscoreExpr extends Expression {

}