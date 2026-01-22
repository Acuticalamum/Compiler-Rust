package parser_semantics_ir;
import lexer.*;

import java.util.*;
import java.util.HashMap;

public class Parser {
    private static final Map<String, Integer> Priorities = new HashMap<>();
    static {
        Priorities.put("=", 1);
        Priorities.put("+=", 1);
        Priorities.put("-=", 1);
        Priorities.put("*=", 1);
        Priorities.put("/=", 1);
        Priorities.put("%=", 1);
        Priorities.put("^=", 1);
        Priorities.put("&=", 1);
        Priorities.put("|=", 1);
        Priorities.put("<<=", 1);
        Priorities.put(">>=", 1);
        Priorities.put("||", 2);
        Priorities.put("&&", 3);
        Priorities.put("|", 4);
        Priorities.put("^", 5);
        Priorities.put("&", 6);
        Priorities.put("==", 7);
        Priorities.put("!=", 7);
        Priorities.put("<", 8);
        Priorities.put("<=", 8);
        Priorities.put(">", 8);
        Priorities.put(">=", 8);
        Priorities.put("<<", 9);
        Priorities.put(">>", 9);
        Priorities.put("..", 10);
        Priorities.put("..=", 10);
        Priorities.put("...", 10);
        Priorities.put("+", 11);
        Priorities.put("-", 11);
        Priorities.put("*", 12);
        Priorities.put("/", 12);
        Priorities.put("%", 12);
        Priorities.put("as", 13);
    }
    public final List<Token> tokens;
    public List<Item> items = new ArrayList<>();
    public int idx = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    Item ParseItem() throws Exception {
        try {
            Token cur = tokens.get(idx);
            if (cur.type == TokenType.CONST) {
                return ParseConstItem();
            } else if (cur.type == TokenType.ENUM) {
                return ParseEnumItem();
            } else if (cur.type == TokenType.FN) {
                return ParseFuncItem();
            } else if (cur.type == TokenType.IMPL) {
                return ParseImplItem();
            } else if (cur.type == TokenType.STRUCT) {
                return ParseStructItem();
            } else if (cur.type == TokenType.TRAIT) {
                return ParseTraitItem();
            } else {
                throw new RuntimeException("Unknown item type: " + cur.type);
            }
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    Token currentToken() {
        if(idx < tokens.size()) {
            return tokens.get(idx);
        } else {
            return null;
        }
    }

    int getPriority(String op) {
        return Priorities.getOrDefault(op, 0);
    }

    ArrayExpr getArrayExpr() throws Exception{
        try {
            if(currentToken().type == TokenType.LBRACKET) {
                ++idx;
                List<Expression> items = new ArrayList<>();
                boolean semicolon = false;
                boolean parsing_expr = true;
                while(true) {
                    Token cur = currentToken();
                    if(cur.type == TokenType.RBRACKET) {
                        idx++;
                        break;
                    } else if(cur.type == TokenType.COMMA && !parsing_expr) {
                        parsing_expr = true;
                        idx++;
                    } else if(cur.type == TokenType.SEMICOLON && !parsing_expr) {
                        parsing_expr = true;
                        idx++;
                        semicolon = true;
                    } else if(parsing_expr) {
                        parsing_expr = false;
                        Expression expr = getExpression(0);
                        items.add(expr);
                    } else {
                        throw new Exception("数组表达式出错" + currentToken());
                    }
                }
                if(semicolon) {
                    if(parsing_expr || items.size() != 2) {
                        throw new Exception("数组表达式出错" + currentToken());
                    }
                }
                return new ArrayExpr(items, semicolon);
            } else {
                throw new Exception("数组表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    BlockExpr getBlockExpr() throws Exception {
        try {
            if(currentToken().type != TokenType.LBRACE) {
                throw new Exception("代码块表达式出错" + currentToken());
            } else {
                ++idx;
            }
            List<Statement> statements = new ArrayList<Statement>();
            while(true) {
                if(idx > tokens.size()) {
                    throw new Exception("代码块表达式出错" + currentToken());
                } else if(currentToken().type == TokenType.RBRACE) {
                    ++idx;
                    break;
                } else if(checkStatement()) {
                    Statement stmt = ParseStatement();
                    statements.add(stmt);
                } else {
                    //System.out.println(idx);
                    Expression expr = getExpression(0);
                    //System.out.println(idx);

                    if(currentToken().type != TokenType.RBRACE) {
                        throw new Exception("代码块表达式出错" + currentToken());
                    } else {
                        idx++;
                        return new BlockExpr(statements, expr);
                    }
                }
            }
            return new BlockExpr(statements, null);
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    BreakExpr getBreakExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.BREAK) {
                idx++;
            } else {
                return null;
            }
            if(currentToken().type == TokenType.SEMICOLON) {
                return new BreakExpr(null);
            } else {
                Expression expr = getExpression(0);
                return new BreakExpr(expr);
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    ContinueExpr getContinueExpr() {
        return new ContinueExpr();
    }

    DoubleOpExpr getDoubleOpExpr(Expression lhs, int priority) throws Exception {
        try {
            String op;
            if(currentToken().type == TokenType.AS) {
                op = currentToken().value;
                ++idx;
                Type type = ParseType();
                return new DoubleOpExpr(lhs, null, op, type, null);
            } else if(currentToken().type.isOperator()) {
                op = currentToken().value;
                ++idx;
            } else {
                throw new Exception("二元表达式出错" + currentToken());
            }
            Expression rhs;
            if(getPriority(op) != 1) {
                rhs = getExpression(priority + 1);
            } else {
                rhs = getExpression(priority);
            }
            Statement stmt = new ExprStatement(rhs);
            return new DoubleOpExpr(lhs, rhs, op, null, stmt);
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    Expression getIdentifier() throws Exception {
        try {
            if(idx + 1 < tokens.size()) {
                if(tokens.get(idx + 1).type == TokenType.COLON_COLON) {
                    if(idx + 2 < tokens.size() && tokens.get(idx + 2).type == TokenType.LBRACE) {
                        return getStructExpr();
                    } else {
                        return getPathExpr();
                    }
                } else if(tokens.get(idx + 1).type == TokenType.LBRACE) {
                    return getStructExpr();
                } else {
                    return getIdentifierExpr();
                }
            } else {
                return getIdentifierExpr();
            }
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    Expression getAtom() throws Exception {
        try {
            //System.out.println("xxx");
            Token cur = currentToken();
            if(cur.type == TokenType.RETURN) {
                return getReturnExpr();
            } else if(cur.type == TokenType.BREAK) {
                return getBreakExpr();
            } else if(cur.type == TokenType.CONTINUE) {
                idx++;
                return getContinueExpr();
            } else if(cur.type == TokenType.LOOP) {
                return getLoopExpr();
            } else if(cur.type == TokenType.IF) {
                return getIfExpr();
            } else if(cur.type == TokenType.WHILE) {
                return getWhileExpr();
            } else if(cur.type == TokenType.UNDERSCORE) {
                idx++;
                return new UnderscoreExpr();
            } else if(cur.type == TokenType.IDENTIFIER || cur.type == TokenType.SELF ||
                    cur.type == TokenType.UPPER_SELF) {
                return getIdentifier();
            } else if(cur.type == TokenType.LPAREN) {
                return getGroupExpr();
            } else if(cur.type == TokenType.LBRACKET) {
                return getArrayExpr();
            } else if(cur.type == TokenType.LBRACE) {
                return getBlockExpr();
            } else if(cur.type == TokenType.CHAR || cur.type == TokenType.STRING ||
                        cur.type == TokenType.INTEGER || cur.type == TokenType.RAW_STRING ||
                        cur.type == TokenType.TRUE || cur.type == TokenType.FALSE) {
                return getLiteralExpr();
            } else if(cur.type == TokenType.MINUS || cur.type == TokenType.NOT ||
                    cur.type == TokenType.AND || cur.type == TokenType.MUL) {
                return getSingleOpExpr();
            } else {
                throw new Exception("原子表达式出错" +  currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    Expression getExpression(int priority) throws Exception {
        try {
            Expression atom = getAtom();
            if(atom == null) {
                return null;
            }
            if(atom instanceof WhileExpr) {
                return atom;
            }
            while(idx < tokens.size()) {
                if(currentToken().type == TokenType.LPAREN) {
                    atom = getFunctionExpr(atom);
                    if(atom == null) return null;
                } else if(currentToken().type == TokenType.LBRACKET) {
                    atom = getIndexExpr(atom);
                    if(atom == null) return null;
                } else if(currentToken().type == TokenType.DOT) {
                    if(idx + 2 < tokens.size() && tokens.get(idx + 2).type == TokenType.LPAREN) {
                        atom = getMethodExpr(atom);
                    } else {
                        atom = getFieldExpr(atom);
                    }
                    if(atom == null) return null;
                } else if(currentToken().type.isOperator() || currentToken().type == TokenType.AS) {
                    int pri = getPriority(currentToken().value);
                    if(pri > priority) {
                        atom = getDoubleOpExpr(atom, pri);
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            }
            return atom;
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    FieldExpr getFieldExpr(Expression obj) throws Exception {
        try {
            if (currentToken().value.equals(".")) {
                idx++;
                Token cur = currentToken();
                if(cur.type == TokenType.IDENTIFIER) {
                    idx++;
                    return new FieldExpr(cur.value, obj);
                } else {
                    throw new Exception("字段访问表达式出错" + currentToken());
                }
            } else {
                throw new Exception("字段访问表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    FunctionExpr getFunctionExpr(Expression func) throws Exception {
        try {
            if(currentToken().type == TokenType.LPAREN) {
                ++idx;
                List<Expression> args = new ArrayList<>();
                boolean parsing_expr = true;
                while(true) {
                    Token cur = currentToken();
                    if(cur.type == TokenType.RPAREN) {
                        idx++;
                        break;
                    } else if(cur.type == TokenType.COMMA && !parsing_expr) {
                        parsing_expr = true;
                        idx++;
                    } else if(parsing_expr) {
                        parsing_expr = false;
                        Expression expr = getExpression(0);
                        args.add(expr);
                    } else {
                        throw new Exception("函数表达式出错" + currentToken());
                    }
                }
                return new FunctionExpr(func, args);
            } else {
                throw new Exception("函数表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    GroupExpr getGroupExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.LPAREN) {
                ++idx;
                Expression expr = getExpression(0);
                if(currentToken().type == TokenType.RPAREN) {
                    ++idx;
                    return new GroupExpr(expr);
                } else {
                    throw new Exception("组表达式出错" + currentToken());
                }
            } else {
                throw new Exception("组表达式出错" + currentToken());
            }

        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    IdentifierExpr getIdentifierExpr() throws Exception {
        try {
            Token cur = currentToken();
            String name;
            if(cur.type == TokenType.IDENTIFIER || cur.value.equals("self") || cur.value.equals("Self")) {
                ++idx;
                name = cur.value;
                return new IdentifierExpr(name);
            } else {
                throw new Exception("标识符表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    IfExpr getIfExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.IF) {
                idx++;
                if(currentToken().type == TokenType.LPAREN) {
                    idx++;
                    Expression expr = getExpression(0);
                    if(currentToken().type == TokenType.RPAREN) {
                        idx++;
                        if(expr instanceof StructExpr) {
                            throw new Exception("If表达式出错" + currentToken());
                        } else {
                            BlockExpr body1 = getBlockExpr();
                            if(currentToken().type == TokenType.ELSE) {
                                idx++;
                                Expression body2 = getExpression(0);
                                if(body2 instanceof IfExpr || body2 instanceof BlockExpr) {
                                    IfExpr ifexpr = new IfExpr(expr, body1, body2);
                                    ifexpr.selfStatement = new ExprStatement(ifexpr);
                                    return ifexpr;
                                } else {
                                    throw new Exception("If表达式出错" + currentToken());
                                }
                            } else {
                                IfExpr ifexpr = new IfExpr(expr, body1, null);
                                ifexpr.selfStatement = new ExprStatement(ifexpr);
                                return ifexpr;
                            }
                        }
                    } else {
                        throw new Exception("If表达式出错" + currentToken());
                    }
                } else {
                    throw new Exception("If表达式出错" + currentToken());
                }
            } else {
                throw new Exception("If表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    IndexExpr getIndexExpr(Expression arr) throws Exception {
        try {
            if (currentToken().value.equals("[")) {
                idx++;
                Expression expr = getExpression(0);
                if(expr == null || !currentToken().value.equals("]")) {
                    throw new Exception("下标表达式出错" + currentToken());
                } else {
                    idx++;
                }
                return new IndexExpr(arr, expr);
            } else {
                throw new Exception("下标表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    LiteralExpr getLiteralExpr() throws Exception {
        try {
            Token cur = currentToken();
            Object obj;
            if(cur.type == TokenType.STRING || cur.type == TokenType.CHAR ||
                    cur.type == TokenType.INTEGER || cur.type == TokenType.RAW_STRING ||
                    cur.type == TokenType.TRUE || cur.type == TokenType.FALSE) {
                ++idx;
                if(cur.type == TokenType.INTEGER) {
                    String lexeme = cur.value;
                    if(lexeme.endsWith("u32") || lexeme.endsWith("i32")) {
                        lexeme = lexeme.substring(0, lexeme.length() - 3);
                    } else if(lexeme.endsWith("usize") || lexeme.endsWith("isize")) {
                        lexeme = lexeme.substring(0, lexeme.length() - 5);
                    }
                    lexeme = lexeme.replace("_", "");
                    int val;
                    try {
                        if (lexeme.startsWith("0x")) val = Integer.parseInt(lexeme.substring(2), 16);
                        else if (lexeme.startsWith("0b")) val = Integer.parseInt(lexeme.substring(2), 2);
                        else if (lexeme.startsWith("0o")) val = Integer.parseInt(lexeme.substring(2), 8);
                        else if (lexeme.equals("2147483648")) {
                            Long valLng;
                            valLng = Long.parseLong(lexeme);
                            return new LiteralExpr(valLng, TokenType.INTEGER);
                        }
                        else val = Integer.parseInt(lexeme);
                    } catch (NumberFormatException e) {
                        throw new Exception("整数格式错误或太大: " + cur.value);
                    }
                    return new LiteralExpr(val, TokenType.INTEGER);
                }
                else if(cur.type == TokenType.CHAR) obj = cur.value.charAt(0);
                else obj = cur.value;
                return new LiteralExpr(obj, cur.type);
            } else {
                throw new Exception("字面量表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    LoopExpr getLoopExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.LOOP) {
                idx++;
            } else {
                throw new Exception("循环表达式出错" + currentToken());
            }
            BlockExpr expr = getBlockExpr();
            return new LoopExpr(expr);
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    MethodExpr getMethodExpr(Expression obj) throws Exception {
        try {
            if(currentToken().type != TokenType.DOT) {
                throw new Exception("方法表达式出错" + currentToken());
            }
            ++idx;
            String method;
            if(currentToken().type != TokenType.IDENTIFIER && currentToken().type != TokenType.SELF
                && currentToken().type != TokenType.UPPER_SELF) {
                throw new Exception("方法表达式出错" + currentToken());
            }
            method = currentToken().value;
            ++idx;
            if(currentToken().type == TokenType.LPAREN) {
                ++idx;
                List<Expression> args = new ArrayList<>();
                boolean parsing_expr = true;
                while(true) {
                    Token cur = currentToken();
                    if(cur.type == TokenType.RPAREN) {
                        idx++;
                        break;
                    } else if(cur.type == TokenType.COMMA && !parsing_expr) {
                        parsing_expr = true;
                        idx++;
                    } else if(parsing_expr) {
                        parsing_expr = false;
                        Expression expr = getExpression(0);
                        args.add(expr);
                    } else {
                        throw new Exception("方法表达式出错" + currentToken());
                    }
                }
                return new MethodExpr(obj, method, args);
            } else {
                throw new Exception("方法表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    PathExpr getPathExpr() throws Exception {
        String parent, child;
        try {
            if(currentToken().type == TokenType.IDENTIFIER || currentToken().type == TokenType.SELF
                || currentToken().type == TokenType.UPPER_SELF) {
                parent = currentToken().value;
                ++idx;
                if(currentToken().type == TokenType.COLON_COLON) {
                    ++idx;
                    if(currentToken().type == TokenType.IDENTIFIER || currentToken().type == TokenType.SELF
                            || currentToken().type == TokenType.UPPER_SELF) {
                        child = currentToken().value;
                        ++idx;
                        return new PathExpr(parent, child);
                    } else {
                        throw new Exception("路径表达式出错" + currentToken());
                    }
                } else {
                    return new PathExpr(parent, null);
                }
            } else {
                throw new Exception("路径表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    ReturnExpr getReturnExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.RETURN) {
                idx++;
            } else {
                return null;
            }
            if(currentToken().type == TokenType.SEMICOLON) {
                return new ReturnExpr(null);
            } else {
                Expression expr = getExpression(0);
                return new ReturnExpr(expr);
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    SingleOpExpr getSingleOpExpr() throws Exception {
        try {
            String op;
            boolean mut = false;
            if (currentToken().type.isOperator()) {
                op = currentToken().value;
                ++idx;
                if(currentToken().type == TokenType.MUT) {
                    mut = true;
                    ++idx;
                }
                Expression expr = getExpression(11);
                return new SingleOpExpr(op, expr, mut);
            } else {
                throw new Exception("单元表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    StructExpr getStructExpr() throws Exception {
        try {
            String name = "", sub = "";
            Token tk = currentToken();
            if(tk.type == TokenType.IDENTIFIER || tk.type == TokenType.SELF || tk.type == TokenType.UPPER_SELF) {
                name = tk.value;
                idx++;
            } else {
                throw new Exception("结构体表达式出错" + currentToken());
            }
            tk = currentToken();
            if(tk.type == TokenType.COLON_COLON) {
                idx++;
                tk = currentToken();
                if(tk.type == TokenType.IDENTIFIER || tk.type == TokenType.SELF || tk.type == TokenType.UPPER_SELF) {
                    sub = tk.value;
                    idx++;
                } else {
                    throw new Exception("结构体表达式出错" + currentToken());
                }
            }
            if(tk.type != TokenType.LBRACE) {
                throw new Exception("结构体表达式出错" + currentToken());
            }
            idx++;
            boolean comma = false;
            List<StructExprField> fields = new ArrayList<>();
            while(idx < tokens.size()) {
                tk = currentToken();
                if(tk.type == TokenType.RBRACE) {
                    idx++;
                    break;
                } else if(comma && tk.type == TokenType.COMMA) {
                    comma = false;
                    idx++;
                } else if(!comma) {
                    comma = true;
                    if(tk.type == TokenType.IDENTIFIER) {
                        String name_ = tk.value;
                        idx++;
                        if(currentToken().type == TokenType.COLON) {
                            idx++;
                            Expression expr = getExpression(0);
                            fields.add(new StructExprField(name_, expr));
                        } else if(currentToken().type == TokenType.RBRACE) {
                            fields.add(new StructExprField(name_, null));
                        } else {
                            throw new Exception("结构体表达式出错" + currentToken());
                        }
                    } else {
                        throw new Exception("结构体表达式出错" + currentToken());
                    }
                } else {
                    throw new Exception("结构体表达式出错" + currentToken());
                }
            }
            return new StructExpr(name, sub, fields);
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    WhileExpr getWhileExpr() throws Exception {
        try {
            if(currentToken().type == TokenType.WHILE) {
                idx++;
                if(currentToken().type == TokenType.LPAREN) {
                    idx++;
                    Expression expr = getExpression(0);
                    if(currentToken().type == TokenType.RPAREN) {
                        idx++;
                        if(expr instanceof StructExpr) {
                            throw new Exception("While表达式出错" + currentToken());
                        } else {
                            BlockExpr body = getBlockExpr();
                            return new WhileExpr(expr, body);
                        }
                    } else {
                        throw new Exception("While表达式出错" + currentToken());
                    }
                } else {
                    throw new Exception("While表达式出错" + currentToken());
                }
            } else {
                throw new Exception("While表达式出错" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    boolean checkStatement() throws Exception {
        if(currentToken().type == TokenType.IF || currentToken().type == TokenType.WHILE
            || currentToken().type == TokenType.LOOP || currentToken().type == TokenType.LET) {
            return true;
        }
        int brace = 0, bracket = 0;
        boolean ret = false;
        int i = idx;
        while(i < tokens.size()) {
            Token tk = tokens.get(i);
            if(tk.type == TokenType.LBRACE) {
                brace++;
            } else if(tk.type == TokenType.RBRACE) {
                brace--;
                if(brace == -1) {
                    return false;
                }
            }
            if(tk.type == TokenType.LBRACKET) {
                bracket++;
            } else if(tk.type == TokenType.RBRACKET) {
                bracket--;
            }
            if(tk.type == TokenType.SEMICOLON && bracket == 0) {
                return true;
            }
            i++;
        }
        return ret;
    }

    LetStatement getLetStmt() throws Exception {
        try {
            if(currentToken().type == TokenType.LET) {
                idx++;
            } else {
                throw new Exception("let语句解析错误" + currentToken());
            }
            Pattern pat = ParsePattern();
            Type type = null;
            if(currentToken().type == TokenType.COLON) {
                idx++;
                type = ParseType();
            }
            if(currentToken().type == TokenType.EQ) {
                idx++;
                Expression expr = getExpression(0);
                if(currentToken().type == TokenType.SEMICOLON) {
                    idx++;
                } else {
                    throw new Exception("let语句解析错误" + currentToken());
                }
                return new LetStatement(pat, expr, type);
            } else if(currentToken().type == TokenType.SEMICOLON) {
                idx++;
                return new LetStatement(pat, null, type);
            } else {
                throw new Exception("let语句解析错误" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    ExprStatement getExprStmt() throws Exception {
        try {
            Expression expr = getExpression(0);
            if(idx >= tokens.size()) {
                throw new Exception("表达式语句解析错误" + currentToken());
            }
            if(currentToken().type == TokenType.SEMICOLON) {
                idx++;
            } else if(tokens.get(idx - 1).type != TokenType.RBRACE) {
                throw new Exception("表达式语句解析错误1" + currentToken());
            }
            return new ExprStatement(expr);
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    Statement ParseStatement() throws Exception {
        try {
            Token tk = currentToken();
            if(tk.type == TokenType.LET) {
                return getLetStmt();
            } else if(tk.type == TokenType.FN || tk.type == TokenType.CONST ||
                    tk.type == TokenType.IMPL || tk.type == TokenType.STRUCT ||
                    tk.type == TokenType.ENUM || tk.type == TokenType.TRAIT) {
                return ParseItem();
            } else if(tk.type == TokenType.SEMICOLON) {
                idx++;
                return null;
            } else {
                return getExprStmt();
            }
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    Type ParseType() throws Exception {
        try {
            Token tk = currentToken();
            if(tk.type == TokenType.AND) {
                boolean ismut = false;
                idx++;
                if(currentToken().type == TokenType.MUT) {
                    ismut = true;
                    idx++;
                }
                Type type = ParseType();
                return new ReferenceType(ismut, type);
            } else if(tk.type == TokenType.SELF || tk.type == TokenType.UPPER_SELF || tk.type == TokenType.IDENTIFIER) {
                idx++;
                return new NormalType(tk.value);
            } else if(tk.type == TokenType.LPAREN) {
                idx++;
                if(currentToken().type == TokenType.RPAREN) {
                    idx++;
                    return new UnitType();
                } else {
                    throw new Exception("类型解析出错" + currentToken());
                }
            } else if(tk.type == TokenType.LBRACKET) {
                idx++;
                Type type = ParseType();
                if(currentToken().type == TokenType.SEMICOLON) {
                    idx++;
                    Expression expr = getExpression(0);
                    if(currentToken().type == TokenType.RBRACKET) {
                        idx++;
                        return new ArrayType(type, expr);
                    } else {
                        throw new Exception("类型解析出错" + currentToken());
                    }
                } else {
                    throw new Exception("类型解析出错" + currentToken());
                }
            } else {
                throw new Exception("类型解析出错" + currentToken());
            }
        } catch (Exception e) {
            throw e;
        }
    }

    Pattern ParsePattern() throws Exception {
        try {
            Token tk = currentToken();
            if(tk.type == TokenType.AND || tk.type == TokenType.AND_AND) {
                idx++;
                boolean mut = false;
                if(currentToken().type == TokenType.MUT) {
                    mut = true;
                    idx++;
                }
                Pattern pat = ParsePattern();
                return new ReferencePattern(mut, pat);
            } else if(tk.type == TokenType.SELF || tk.type == TokenType.UPPER_SELF || tk.type == TokenType.IDENTIFIER
                    ||tk.type == TokenType.MUT || tk.type == TokenType.REF) {
                boolean mut = false, ref = false;
                if (tk.type == TokenType.MUT) {
                    mut = true;
                    idx++;
                } else if(tk.type == TokenType.REF) {
                    ref = true;
                    idx++;
                    if(currentToken().type == TokenType.MUT) {
                        mut = true;
                        idx++;
                    }
                }
                String name = currentToken().value;
                //System.out.println(name);
                idx++;
                return new IdentifierPattern(name, ref, mut);
            } else {
                throw new Exception("模式解析错误" + currentToken());
            }
        } catch(Exception e) {
            throw new Exception(e);
        }
    }

    List<Parameter> getParameters() throws Exception {
        try {
            List<Parameter> paras = new ArrayList<>();
            if(currentToken().type == TokenType.LPAREN) {
                idx++;
            } else {
                throw new Exception("参数解析错误" + currentToken());
            }
            boolean comma = true;
            boolean isSelf = false;
            Token tk1 = currentToken();
            Token tk2 = tokens.get(idx + 1);
            Token tk3 = tokens.get(idx + 2);
            if((tk1.type == TokenType.SELF || tk2.type == TokenType.SELF || tk3.type == TokenType.SELF)
                    && tk1.type != TokenType.COLON_COLON && tk2.type != TokenType.COLON_COLON && tk3.type != TokenType.COLON_COLON) {
                isSelf = true;
            }
            while(idx < tokens.size()) {
                Token tk = currentToken();
                if(tk.type == TokenType.RPAREN) {
                    idx++;
                    break;
                } else if(tk.type == TokenType.COMMA) {
                    if(comma) {
                        comma = false;
                        idx++;
                    } else {
                        throw new Exception("参数解析错误" + currentToken());
                    }
                } else {
                    Parameter para = new Parameter(null, null);
                    if(isSelf) {
                        isSelf = false;
                        comma = true;
                        if(tk.type == TokenType.AND) {
                            idx++;
                            para.ref = true;
                            Token tk_ = currentToken();
                            if(tk_.type == TokenType.MUT) {
                                idx++;
                                para.mut = true;
                                if(currentToken().type == TokenType.SELF) {
                                    idx++;
                                    para.self = true;
                                    paras.add(para);
                                } else {
                                    throw new Exception("参数解析错误" + currentToken());
                                }
                            } else if(tk_.type == TokenType.SELF) {
                                idx++;
                                para.self = true;
                                paras.add(para);
                            }
                        } else if(tk.type == TokenType.MUT) {
                            idx++;
                            para.mut = true;
                            Token tk_ = currentToken();
                            if(tk_.type == TokenType.SELF) {
                                idx++;
                                para.self = true;
                                if(currentToken().type == TokenType.COLON) {
                                    idx++;
                                    para.type = ParseType();
                                }
                                paras.add(para);
                            } else {
                                throw new Exception("参数解析错误" + currentToken());
                            }
                        } else if(tk.type == TokenType.SELF) {
                            idx++;
                            para.self = true;
                            if(currentToken().type == TokenType.COLON) {
                                idx++;
                                para.type = ParseType();
                            }
                            paras.add(para);
                        }
                    } else {
                        comma = true;
                        para.pattern = ParsePattern();
                        if(currentToken().type == TokenType.COLON) {
                            idx++;
                            para.type = ParseType();
                            paras.add(para);
                        } else {
                            throw new Exception("参数解析错误" + currentToken());
                        }
                    }
                }
            }
            return paras;
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    FuncItem ParseFuncItem() throws Exception {
        try {
            boolean isconst = false;
            if(currentToken().type == TokenType.FN) {
                idx++;
            } else if(currentToken().type == TokenType.CONST) {
                idx += 2;
                isconst = true;
            } else {
                throw new Exception("函数对象解析错误" + currentToken());
            }
            String name = currentToken().value;
            if(currentToken().type != TokenType.IDENTIFIER) {
                throw new Exception("函数对象解析错误" + currentToken());
            }
            idx++;
            List<Parameter> paras = getParameters();
            Type type = null;
            if(currentToken().type == TokenType.R_ARROW) {
                idx++;
                type = ParseType();
            }
            BlockExpr body = null;
            if(currentToken().type == TokenType.SEMICOLON) {
                idx++;
            } else {
                body = getBlockExpr();
                //boolean flag = body.value != null;
                //System.out.println(flag);
            }
            return new FuncItem(name, paras, isconst, body, type);
        } catch (Exception e) {
            throw e;
        }
    }

    StructItem ParseStructItem() throws Exception {
        try {
            if(currentToken().type == TokenType.STRUCT) {
                idx++;
            } else {
                throw new Exception("结构体对象解析错误" + currentToken());
            }
            String name;
            if(currentToken().type == TokenType.IDENTIFIER) {
                name = currentToken().value;
                idx++;
            } else {
                throw new Exception("结构体对象解析错误" + currentToken());
            }
            if(currentToken().type == TokenType.SEMICOLON) {
                idx++;
                return new StructItem(name, null);
            } else if(currentToken().type == TokenType.LBRACE) {
                idx++;
                boolean comma = false;
                List<Parameter> paras = new ArrayList<>();
                while(idx < tokens.size()) {
                    Token tk = currentToken();
                    if(tk.type == TokenType.RBRACE) {
                        idx++;
                        break;
                    } else if(comma && tk.type == TokenType.COMMA) {
                        comma = false;
                        idx++;
                    } else if(!comma) {
                        comma = true;
                        if(tk.type == TokenType.IDENTIFIER) {
                            String name_ = tk.value;
                            idx++;
                            if(currentToken().type == TokenType.COLON) {
                                idx++;
                                Type type = ParseType();
                                Parameter para = new Parameter(name_, type);
                                paras.add(para);
                            } else {
                                throw new Exception("结构体对象解析错误" + currentToken());
                            }
                        } else {
                            throw new Exception("结构体对象解析错误" + currentToken());
                        }
                    }
                }
                return new StructItem(name, paras);
            } else {
                throw new Exception("结构体对象解析错误" + currentToken());
            }

        } catch (Exception e) {
            throw e;
        }
    }

    EnumItem ParseEnumItem() throws Exception {
        try {
            if(currentToken().type == TokenType.ENUM) {
                idx++;
            } else {
                throw new Exception("枚举对象解析错误" + currentToken());
            }
            String name;
            if(currentToken().type == TokenType.IDENTIFIER) {
                name = currentToken().value;
                idx++;
            } else {
                throw new Exception("枚举对象解析错误" + currentToken());
            }
            if(currentToken().type == TokenType.LBRACE) {
                idx++;
                boolean comma = false;
                List<String> values = new ArrayList<>();
                while(idx < tokens.size()) {
                   Token tk = currentToken();
                   if(tk.type == TokenType.RBRACE) {
                       idx++;
                       break;
                   } else if(tk.type == TokenType.COMMA && comma) {
                       comma = false;
                       idx++;
                   } else if(!comma) {
                       comma = true;
                       if(tk.type == TokenType.IDENTIFIER) {
                           values.add(tk.value);
                           idx++;
                       } else {
                           throw new Exception("枚举对象解析错误" + currentToken());
                       }
                   }
                }
                if(values.isEmpty()) {
                    throw new Exception("枚举对象解析错误" + currentToken());
                } else {
                    return new EnumItem(name, values);
                }
            } else {
                throw new Exception("枚举对象解析错误" + currentToken());
            }
        } catch (Exception e) {
            throw e;
        }
    }

    ConstItem ParseConstItem() throws Exception {
        try {
            if(currentToken().type == TokenType.CONST) {
                idx++;
            } else {
                throw new Exception("常量对象解析错误" + currentToken());
            }
            String name;
            if(currentToken().type == TokenType.IDENTIFIER) {
                name = currentToken().value;
                idx++;
            } else {
                throw new Exception("常量对象解析错误" + currentToken());
            }
            if(currentToken().type == TokenType.COLON) {
                idx++;
            } else {
                throw new Exception("常量对象解析错误" + currentToken());
            }
            Type type = ParseType();
            if(currentToken().type == TokenType.SEMICOLON) {
                idx++;
                return new ConstItem(name, type, null);
            } else if(currentToken().type == TokenType.EQ) {
                idx++;
                Expression expr = getExpression(0);
                if(currentToken().type == TokenType.SEMICOLON) {
                    idx++;
                    return new ConstItem(name, type, expr);
                } else {
                    throw new Exception("常量对象解析错误" + currentToken());
                }
            } else {
                throw new Exception("常量对象解析错误" + currentToken());
            }
        } catch (Exception e) {
            throw e;
        }
    }

    TraitItem ParseTraitItem() throws Exception {
        try {
            if(currentToken().type == TokenType.TRAIT) {
                idx++;
            } else {
                throw new Exception("特性对象解析错误" + currentToken());
            }
            String name;
            if(currentToken().type == TokenType.IDENTIFIER) {
                name = currentToken().value;
                idx++;
            } else {
                throw new Exception("特性对象解析错误" + currentToken());
            }
            if(currentToken().type == TokenType.LBRACE) {
                idx++;
                boolean comma = false;
                List<Item> items = new ArrayList<>();
                while(idx < tokens.size()) {
                    Token tk = currentToken();
                    if(tk.type == TokenType.RBRACE) {
                        idx++;
                        break;
                    }
                    Item item = ParseItem();
                    if(item == null) {
                        throw new Exception("特性对象解析错误" + currentToken());
                    }
                    items.add(item);
                }
                return new TraitItem(name, items);
            } else {
                throw new Exception("特性对象解析错误" + currentToken());
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    ImplItem ParseImplItem() throws Exception {
        try {
            if(currentToken().type == TokenType.IMPL) {
                idx++;
            } else {
                throw new Exception("实现对象解析错误" + currentToken());
            }
            if(tokens.get(idx + 1).type == TokenType.FOR) {
                String name;
                if(currentToken().type == TokenType.IDENTIFIER) {
                    name = currentToken().value;
                    idx += 2;
                } else {
                    throw new Exception("实现对象解析错误" + currentToken());
                }
                Type type = ParseType();
                if(currentToken().type == TokenType.LBRACE) {
                    idx++;
                    List<Item> items = new ArrayList<>();
                    while(idx < tokens.size()) {
                        Token tk = currentToken();
                        if(tk.type == TokenType.RBRACE) {
                            idx++;
                            break;
                        }
                        Item item = ParseItem();
                        if(item == null) {
                            throw new Exception("实现对象解析错误" + currentToken());
                        }
                        items.add(item);
                    }
                    return new ImplItem(name, type, items);
                } else {
                    throw new Exception("实现对象解析错误" + currentToken());
                }
            } else {
                Type type = ParseType();
                if(type == null) {
                    throw new Exception("实现对象解析错误" + currentToken());
                }
                if(currentToken().type == TokenType.LBRACE) {
                    idx++;
                    List<Item> items = new ArrayList<>();
                    while(idx < tokens.size()) {
                        Token tk = currentToken();
                        if(tk.type == TokenType.RBRACE) {
                            idx++;
                            break;
                        }
                        Item item = ParseItem();
                        if(item == null) {
                            throw new Exception("实现对象解析错误" + currentToken());
                        }
                        items.add(item);
                    }
                    return new ImplItem(null, type, items);
                } else {
                    throw new Exception("实现对象解析错误" + currentToken());
                }
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }

    public void Parse() throws Exception {
        try {
            while (idx < tokens.size()) {
                Item it = ParseItem();
                items.add(it);
            }
        } catch (Exception e) {
            throw new Exception(e);
        }
    }
}
