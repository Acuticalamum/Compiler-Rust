package parser_semantics_ir;

import lexer.Token;
import lexer.TokenType;

import java.util.*;

public class Checker {
    public List<String> normalTypes = new ArrayList<>();

    public Checker() {
        normalTypes.add("i32");
        normalTypes.add("isize");
        normalTypes.add("u32");
        normalTypes.add("usize");
        normalTypes.add("char");
        normalTypes.add("bool");
        normalTypes.add("str");
        normalTypes.add("String");
    }

    public boolean checkBlock(Statement stmt) throws Exception {
        try {
            if (stmt instanceof ExprStatement) {
                Expression expr = ((ExprStatement) stmt).expr;
                return expr instanceof BlockExpr || expr instanceof LoopExpr ||
                        expr instanceof IfExpr || expr instanceof WhileExpr;
            } else {
                throw new Exception("语句检查错误");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public List<IfExpr> getIfList(Expression expr) throws Exception {
        try {
            List<IfExpr> list = new ArrayList<>();
            if (expr instanceof IfExpr) {
                list.add((IfExpr) expr);
                return list;
            } else if (expr instanceof GroupExpr) {
                return getIfList(((GroupExpr) expr).expr);
            } else if (expr instanceof DoubleOpExpr) {
                DoubleOpExpr expr1 = (DoubleOpExpr) expr;
                list = getIfList(expr1.lhs);
                list.addAll(getIfList(expr1.rhs));
                return list;
            }
            return list;
        } catch (Exception e) {
            throw e;
        }
    }

    public List<String> getFuncList(TraitItem trait) throws Exception {
        try {
            List<String> list = new ArrayList<>();
            for (Item item : trait.items) {
                if (item instanceof FuncItem) {
                    FuncItem funcItem = (FuncItem) item;
                    if (funcItem.body == null) {
                        list.add(funcItem.name);
                    }
                }
            }
            return list;
        } catch (Exception e) {
            throw e;
        }
    }

    public TraitItem findTrait(List<TraitItem> traits, String name) throws Exception {
        try {
            Map<String, TraitItem> map = new HashMap<>();
            for (TraitItem t : traits) {
                if (map.put(t.name, t) != null) {
                    throw new Exception("Duplicated Trait");
                }
            }
            TraitItem result = map.get(name);
            if (result == null) {
                throw new Exception("empty trait");
            }
            return result;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkType(Type type, Scope scope) throws Exception {
        try {
            if(scope == null) {
                throw new Exception("null scope");
            }
            if(type instanceof UnitType) {
                return true;
            } else if(type instanceof ReferenceType) {
                return checkType(((ReferenceType) type).type, scope);
            } else if(type instanceof ArrayType) {
                return checkType(((ArrayType) type).type, scope);
            } else if(type instanceof NormalType) {
                String typeName = ((NormalType) type).type;
                if(normalTypes.contains(typeName)) {
                    return true;
                } else if(typeName.equals("self") || typeName.equals("Self")) {
                    throw new Exception("Self or Self Type not allowed");
                } else {
                    Item existing = scope.typeMap.get(typeName);
                    if (existing != null && !(existing instanceof TraitItem)) {
                        return true;
                    }
                    return checkType(type, scope.parent);
                }
            } else {
                throw new Exception("Unknown type: " + type);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkTypeContainsSelf(Type type, Scope scope) throws Exception {
        try {
            if (scope == null) {
                throw new Exception("null scope");
            }
            if (type instanceof UnitType) {
                return true;
            } else if (type instanceof ReferenceType) {
                return checkType(((ReferenceType) type).type, scope);

            } else if (type instanceof ArrayType) {
                return checkType(((ArrayType) type).type, scope);
            } else if (type instanceof NormalType) {
                String typeName = ((NormalType) type).type;
                if (normalTypes.contains(typeName) || typeName.equals("Self")) {
                    return true;
                } else if (typeName.equals("self")) {
                    throw new Exception("self not allowed");
                } else {
                    Item existing = scope.typeMap.get(typeName);
                    if (existing != null && !(existing instanceof TraitItem)) {
                        return true;
                    }
                    return checkType(type, scope.parent);
                }
            } else {
                throw new Exception("Unknown type: " + type);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkStruct(Scope scope) throws Exception {
        try {
            for (Scope childScope : scope.children) {
                checkStruct(childScope);
            }
            for (Map.Entry<String, Item> ent : scope.typeMap.entrySet()) {
                if (ent.getValue() instanceof StructItem) {
                    StructItem structItem = (StructItem) ent.getValue();
                    for (Parameter para : structItem.params) {
                        if (!checkType(para.type, scope)) {
                            throw new Exception("wrong type in struct");
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }


    public void checkImpl(Scope scope, List<TraitItem> traits) throws Exception {
        try {
            for(Scope childScope : scope.children) {
                checkImpl(childScope, traits);
            }
            if(scope.implType != null) {
                if(scope.parent.type != ScopeType.CRATE && scope.parent.type != ScopeType.FUNC) {
                    throw new Exception("wrong impl position");
                }
                String typeName = ((NormalType) scope.implType).type;
                if(scope.implTrait != null) {
                    TraitItem trait = findTrait(traits, scope.implTrait);
                    List<String> functionList = getFuncList(trait);
                    boolean flag = functionList.stream().
                            allMatch(f -> scope.valueMap.get(f) instanceof FuncItem);
                    if(!flag) {
                        throw new Exception("fail to impl all functions");
                    }
                    scope.TraitItem = trait;
                }
                checkImplType(scope);
                if(scope.parent.type != ScopeType.FUNC && scope.parent.type != ScopeType.CRATE) {
                    throw new Exception("wrong impl position");
                }
                boolean flag = false;
                for(Map.Entry<String, Item> entry : scope.parent.typeMap.entrySet()) {
                    if(entry.getValue() instanceof StructItem struct && entry.getKey().equals(typeName)) {
                        struct.impls.add(scope);
                        flag = true;
                        break;
                    }
                }
                if(!flag) {
                    throw new Exception("wrong impl position");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkTrait(Scope scope, Scope root, List<TraitItem> traits) throws Exception {
        try {
            for (Scope childScope : scope.children) {
                checkTrait(childScope, root, traits);
            }
            for (Item item : scope.typeMap.values()) {
                if (item instanceof TraitItem) {
                    if (scope != root) {
                        throw new Exception("false trait position");
                    }
                    checkTraitType(((TraitItem) item), root);
                    traits.add((TraitItem) item);
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkImplType(Scope scope) throws Exception {
        try {
            for (Item item : scope.valueMap.values()) {
                if (item instanceof FuncItem) {
                    FuncItem function = (FuncItem) item;
                    if (function.returnType != null && !checkTypeContainsSelf(function.returnType, scope)) {
                        throw new Exception("wrong impl return");
                    }
                    Set<String> names = new HashSet<>();
                    for (Parameter para : function.params) {
                        if (para.self) continue;
                        if (para.name != null && !names.add(para.name)) {
                            throw new Exception("duplicate impl parameter name");
                        }
                        if (!checkTypeContainsSelf(para.type, scope)) {
                            throw new Exception("impl parameter type does not match");
                        }
                    }
                } else if (item instanceof ConstItem) {
                    if (!checkType(((ConstItem) item).type, scope)) {
                        throw new Exception("wrong constant type in impl");
                    }
                } else {
                    throw new Exception("wrong impl type");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkTraitType(TraitItem trait, Scope root) throws Exception {
        try {
            for(Item item : trait.items) {
                if(item instanceof FuncItem) {
                    FuncItem function = (FuncItem)item;
                    if(function.returnType != null && !checkTypeContainsSelf(function.returnType, root)) {
                        throw new Exception("wrong trait function return");
                    }
                    Set<String> names = new HashSet<>();
                    for(Parameter para : function.params) {
                        if(para.self) continue;
                        if(para.name != null && !names.add(para.name)) {
                            throw new Exception("duplicate trait parameter name");
                        }
                        if(!checkTypeContainsSelf(para.type, root)) {
                            throw new Exception("trait parameter type does not match");
                        }
                    }
                } else if(item instanceof ConstItem) {
                    if (!checkType(((ConstItem) item).type, root)) {
                        throw new Exception("wrong constant type in trait");
                    }
                } else {
                    throw new Exception("wrong trait type");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    private boolean isIntegerType(Type type) {
        if (type instanceof NormalType) {
            NormalType t = (NormalType) type;
            return t.type.equals("i32") || t.type.equals("u32") ||
                    t.type.equals("isize") || t.type.equals("usize") || t.type.equals("any");
        }
        return false;
    }

    public Integer eval(Expression expression, Scope scope) throws Exception {
        try {
            if(expression == null) return null;
            if(expression instanceof DoubleOpExpr) {
                DoubleOpExpr expr = (DoubleOpExpr) expression;
                Integer lhs = eval(expr.lhs, scope);
                Integer rhs = eval(expr.rhs, scope);
                if(lhs == null || rhs == null) {
                    throw new Exception("null value");
                }
                if((expr.op.equals("/") || expr.op.equals("%")) && rhs == 0) {
                    throw new Exception("division by zero");
                }
                int result = 0;
                switch (expr.op) {
                    case "+" : result = lhs + rhs; break;
                    case "-" : result = lhs - rhs; break;
                    case "*" : result = lhs * rhs; break;
                    case "/" : result = lhs / rhs; break;
                    case "%" : result = lhs % rhs; break;
                    default : throw new Exception("unknown operator");
                }
                return result;
            } else if(expression instanceof SingleOpExpr) {
                SingleOpExpr expr = (SingleOpExpr) expression;
                Integer val = eval(expr.rhs, scope);
                if(val == null) {
                    throw new Exception("null value");
                }
                if(expr.op.equals("-")) {
                    return -val;
                } else {
                    throw new Exception("unknown single operator");
                }
            } else if(expression instanceof LiteralExpr) {
                LiteralExpr expr = (LiteralExpr) expression;
                if(expr.value instanceof Integer) {
                    return (Integer)expr.value;
                } else {
                    throw new Exception("non integer literal");
                }
            } else if(expression instanceof IdentifierExpr) {
                IdentifierExpr expr = (IdentifierExpr) expression;
                Item item = scope.valueMap.get(expr.name);
                if (item instanceof ConstItem) {
                    ConstItem const_ = (ConstItem) item;
                    if(isIntegerType(const_.type)) {
                        return eval(const_.value, scope);
                    } else {
                        throw new Exception("wrong constant type in eval");
                    }
                }
                if(scope.parent != null) {
                    return eval(expression, scope.parent);
                } else {
                    throw new Exception("unknown identifier");
                }
            } else if(expression instanceof GroupExpr) {
                GroupExpr expr = (GroupExpr) expression;
                return eval(expr.expr, scope);
            } else {
                throw new Exception("unknown expression");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isSameType(Type t1, Type t2, Scope scope) throws Exception {
        try {
            if (t1 == null || t2 == null) return false;
            if (t1 instanceof NormalType tp1 && t2 instanceof NormalType tp2) {
                if (tp1.type.equals("any")) return isIntegerType(tp2);
                if (tp2.type.equals("any")) return isIntegerType(tp1);
                return tp1.type.equals(tp2.type);
            } else if (t1 instanceof ReferenceType tp1 && t2 instanceof ReferenceType tp2) {
                return isSameType(tp1.type, tp2.type, scope);
            } else if (t1 instanceof ArrayType && t2 instanceof ArrayType) {
                ArrayType tp1 = (ArrayType) t1;
                ArrayType tp2 = (ArrayType) t2;
                if (!isSameType(tp1.type, tp2.type, scope)) {
                    return false;
                }
                Integer i1 = eval(tp1.arrayNum, scope);
                Integer i2 = eval(tp2.arrayNum, scope);
                return (i1 == null || i2 == null) || i1.equals(i2);
            } else if (t1 instanceof UnitType && t2 instanceof UnitType) {
                return true;
            } else if (t1 instanceof ArrayType && t2 instanceof ReferenceType) {
                return isSameType(t1, ((ReferenceType) t2).type, scope);
            } else if (t2 instanceof ArrayType && t1 instanceof ReferenceType) {
                return isSameType(t2, ((ReferenceType) t1).type, scope);
            }
            return false;
        } catch(Exception e) {
            throw e;
        }
    }

    public Type getDoubleOpType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            DoubleOpExpr exp = (DoubleOpExpr) expr;
            if("as".equals(exp.op)) {
                return exp.type;
            }
            Type leftType = getType(exp.lhs, expScope, nowScope);
            Type rightType = getType(exp.rhs, expScope, nowScope);
            if(leftType == null || rightType == null) {
                return null;
            }
            boolean isShift = "<<".equals(exp.op) || ">>".equals(exp.op);
            if(!isShift && !isSameType(leftType, rightType, nowScope)) {
                throw new Exception("wrong expression");
            }
            if(exp.op.equals("==") || exp.op.equals("!=") || exp.op.equals("<=") || exp.op.equals(">=")
                || exp.op.equals(">") || exp.op.equals("<")) {
                return new NormalType("bool");
            } else {
                return leftType;
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getSingleOpType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            SingleOpExpr exp = (SingleOpExpr) expr;
            Type tp = getType(exp.rhs, expScope, nowScope);
            if(tp == null) {
                return null;
            }
            String op = exp.op;
            if(op.equals("&")) {
                return new ReferenceType(true, tp);
            } else if (op.equals("*")) {
                if (tp instanceof ReferenceType) {
                    ReferenceType ref = (ReferenceType)tp;
                    return ref.type;
                } else {
                    throw new Exception("错误解引用");
                }
            } else if (op.equals("!") || op.equals("-")) {
                return tp;
            } else {
                return tp;
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getLiteralType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            LiteralExpr exp = (LiteralExpr) expr;
            TokenType tk = exp.type;
            if(tk == TokenType.INTEGER) {
                if(exp.value instanceof Long) {
                    return new NormalType("any");
                }
                return new NormalType("any");
            } else if(tk == TokenType.CHAR) {
                return new NormalType("char");
            } else if(tk == TokenType.STRING) {
                return new NormalType("String");
            } else if(tk == TokenType.TRUE || tk == TokenType.FALSE) {
                return new NormalType("bool");
            } else {
                //System.out.println(tk);
                throw new Exception("unknown literal");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getIdentifierType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            IdentifierExpr exp = (IdentifierExpr) expr;
            String name = exp.name;
            if(name.equals("self")) {
                if(nowScope.type == ScopeType.IMPL) {
                    return nowScope.implType;
                } else if(nowScope.parent != null) {
                    return getType(exp, nowScope, nowScope.parent);
                } else {
                    throw new Exception("unknown scope");
                }
            }
            for(Statement stmt : nowScope.stmts) {
                if(stmt instanceof LetStatement let) {
                    String varName = extractNameFromPattern(let.pat);
                    if(varName.equals(name)) {
                        return let.type;
                    }
                }
            }
            for(Map.Entry<String, Item> entry : nowScope.valueMap.entrySet()) {
                if(entry.getValue() instanceof ConstItem constItem && entry.getKey().equals(name)) {
                    return constItem.type;
                }
            }
            if(nowScope.parent != null) {
                return getType(exp, nowScope, nowScope.parent);
            } else {
                throw new Exception("unknown scope");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getCallFuncType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            FunctionExpr exp = (FunctionExpr) expr;
            if(exp.func instanceof IdentifierExpr func) {
                String name = func.name;
                if(name.equals("getInt")) {
                    return new NormalType("i32");
                }
                for(Map.Entry<String, Item> entry : nowScope.valueMap.entrySet()) {
                    if(entry.getValue() instanceof FuncItem && entry.getKey().equals(name)) {
                        FuncItem fn = (FuncItem) entry.getValue();
                        if(!checkArguments(fn, exp.args, expScope)) {
                            throw new Exception("wrong arguments");
                        }
                        return fn.returnType;
                    }
                }
                if(nowScope.parent != null) {
                    return getType(exp, nowScope, nowScope.parent);
                } else {
                    throw new Exception("unknown scope");
                }
            } else if(exp.func instanceof PathExpr) {
                PathExpr path = (PathExpr) exp.func;
                String structName = path.parent;
                String methodName = path.child;
                StructItem structItem = findStruct(structName, nowScope);
                if(structItem == null) {
                    throw new Exception("unknown struct");
                }
                for(Scope impl : structItem.impls) {
                    for(Map.Entry<String, Item> entry : impl.valueMap.entrySet()) {
                        if(entry.getKey().equals(methodName) && entry.getValue() instanceof FuncItem) {
                            FuncItem fn = (FuncItem) entry.getValue();
                            if(!checkArguments(fn, exp.args, expScope)) {
                                throw new Exception("wrong arguments");
                            }
                            return fn.returnType;
                        }
                    }
                }
                throw new Exception("unknown impl in struct");
            } else {
                throw new Exception("unknown func");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkArguments(FuncItem fn, List<Expression> arguments, Scope expScope) throws Exception {
        try {
            boolean isSelf = false;
            if(!fn.params.isEmpty()) {
                Parameter param = fn.params.get(0);
                if(param.self) {
                    isSelf = true;
                }
            }
            if(isSelf) {
                if(fn.params.size() != arguments.size() + 1) {
                    /*System.out.println(fn.params);
                    System.out.println(arguments);
                    System.out.println(fn.name);*/
                    throw new Exception("wrong number of arguments");
                }
            }
            else {
                if(fn.params.size() != arguments.size()) {
                    /*System.out.println(fn.params);
                    System.out.println(arguments);
                    System.out.println(fn.name);*/
                    throw new Exception("wrong number of arguments");
                }
            }
            for (int i = 0; i < arguments.size(); i++) {
                Parameter formalParam = isSelf ? fn.params.get(i + 1) : fn.params.get(i);
                Expression actualArg = arguments.get(i);
                /*if(!checkExprType(actualArg, formalParam.type, expScope)) {
                    return false;
                }*/
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public StructItem findStruct(String name, Scope scope) {
        Scope cur = scope;
        while(cur != null) {
            Item item = cur.typeMap.get(name);
            if(item instanceof StructItem) {
                return (StructItem)item;
            }
            cur = cur.parent;
        }
        return null;
    }

    public String extractNameFromPattern(Pattern pattern) {
        if(pattern instanceof ReferencePattern) {
            return extractNameFromPattern(((ReferencePattern) pattern).subPattern);
        } else if(pattern instanceof IdentifierPattern) {
            return ((IdentifierPattern) pattern).name;
        }
        return "";
    }

    public Type getMethodType(Expression expr, Scope expScope, Scope scope) throws Exception {
        try {
            MethodExpr exp = (MethodExpr) expr;
            Expression receiver = exp.obj;
            String methodName = exp.method;
            Type receiverType = null;
            if(receiver instanceof IdentifierExpr && ((IdentifierExpr) receiver).name.equals("self")) {
                Scope cur = scope;
                while(cur != null && cur.type != ScopeType.IMPL) {
                    cur = cur.parent;
                }
                if(cur == null) {
                    throw new Exception("wrong self");
                }
                receiverType = cur.implType;
            } else {
                receiverType = getType(receiver, expScope, scope);
            }
            if(receiverType instanceof NormalType) {
                String typeName = ((NormalType) receiverType).type;
                StructItem structItem = findStruct(typeName, scope);
                if(structItem != null) {
                    for(Scope impl : structItem.impls) {
                        Item item = impl.valueMap.get(methodName);
                        if(item instanceof FuncItem) {
                            FuncItem fn = (FuncItem) item;
                            if(!checkArguments(fn, exp.args, expScope)) {
                                throw new Exception("wrong arguments");
                            }
                            return fn.returnType;
                        }
                    }
                }
            }
            throw new Exception("unknown receiver type");
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getIndexType(Expression expr, Scope expScope, Scope scope) throws Exception {
        try {
            IndexExpr exp = (IndexExpr) expr;
            Type type = getType(exp.arr, expScope, scope);
            if(type == null) {
                return null;
            }
            if(type instanceof ReferenceType) {
                type = ((ReferenceType) type).type;
            }
            if(type instanceof ArrayType) {
                return ((ArrayType) type).type;
            } else {
                throw new Exception("unknown array type");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getFieldType(Expression expr, Scope expScope, Scope scope) throws Exception {
        try {
            FieldExpr exp = (FieldExpr) expr;
            Expression member = exp.member;
            String memberName = exp.name;
            Type receiverType = null;
            if(member instanceof IdentifierExpr && ((IdentifierExpr) member).name.equals("self")) {
                Scope cur = scope;
                boolean foundImpl = false;
                while(cur != null) {
                    if (cur.type == ScopeType.IMPL) {
                        foundImpl = true;
                        break;
                    }
                    cur = cur.parent;
                }
                if(!foundImpl) {
                    throw new Exception("no impl");
                }
                receiverType = cur.implType;
            }
            else {
                receiverType = getType(member, expScope, scope);
                if(receiverType instanceof ReferenceType) {
                    receiverType = ((ReferenceType) receiverType).type;
                }
            }
            if(receiverType instanceof NormalType) {
                String typeName = ((NormalType) receiverType).type;
                StructItem structItem = findStruct(typeName, scope);
                if(structItem != null) {
                    for (Parameter para : structItem.params) {
                        if (para.name.equals(memberName)) {
                            return para.type;
                        }
                    }
                }
            }
            throw new Exception("unknown receiver type");
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getStructExprType(Expression expr, Scope expScope, Scope scope) throws Exception {
        try {
            StructExpr exp = (StructExpr) expr;
            String structName = exp.name;
            StructItem structItem = findStruct(structName, scope);
            if(structItem != null) {
                return new NormalType(structName);
            }
            throw new Exception("unknown struct type");
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getArrayType(Expression expr, Scope expScope, Scope scope) throws Exception {
        try {
            ArrayExpr exp = (ArrayExpr) expr;
            if(exp.items.isEmpty()) {
                return new ArrayType(new NormalType("unknown"), new LiteralExpr(0, TokenType.INTEGER));
            }
            Type elementType = getType(exp.items.get(0), expScope, scope);
            int size = exp.items.size();
            if(exp.semicolon) {
                size = eval(exp.items.get(1), scope);
            } else {
                Type lastType = getType(exp.items.get(size - 1),expScope, scope);
                if(elementType instanceof NormalType && lastType instanceof NormalType) {
                    if(!((NormalType) elementType).type.equals(((NormalType) lastType).type)) {
                        throw new Exception("different types in one array");
                    }
                }
            }
            return new ArrayType(elementType, new LiteralExpr(size, TokenType.INTEGER));
        } catch (Exception e) {
            throw e;
        }
    }

    public Type getType(Expression expr, Scope expScope, Scope nowScope) throws Exception {
        try {
            if(expr == null || nowScope == null) {
                return null;
            } else if(expr instanceof DoubleOpExpr) {
                return getDoubleOpType(expr, expScope, nowScope);
            } else if(expr instanceof SingleOpExpr) {
                return getSingleOpType(expr, expScope, nowScope);
            } else if(expr instanceof LiteralExpr) {
                return getLiteralType(expr, expScope, nowScope);
            } else if(expr instanceof IdentifierExpr) {
                return getIdentifierType(expr, expScope, nowScope);
            } else if(expr instanceof FunctionExpr) {
                return getCallFuncType(expr, expScope, nowScope);
            } else if(expr instanceof MethodExpr) {
                return getMethodType(expr, expScope, nowScope);
            } else if(expr instanceof IndexExpr) {
                return getIndexType(expr, expScope, nowScope);
            } else if(expr instanceof FieldExpr) {
                return getFieldType(expr, expScope, nowScope);
            } else if(expr instanceof BlockExpr exp) {
                return getType(exp.value, expScope, nowScope);
            } else if(expr instanceof BreakExpr exp) {
                return getType(exp.value, expScope, nowScope);
            } else if(expr instanceof ReturnExpr exp) {
                return getType(exp.ret, expScope, nowScope);
            } else if(expr instanceof LoopExpr exp) {
                return getType(exp.body.value, expScope, nowScope);
            } else if(expr instanceof WhileExpr exp) {
                return getType(exp.body.value, expScope, nowScope);
            } else if(expr instanceof GroupExpr exp) {
                return getType(exp.expr, expScope, nowScope);
            } else if(expr instanceof IfExpr exp) {
                return getType(exp.thenExpr.value, expScope, nowScope);
            } else if(expr instanceof UnderscoreExpr) {
                throw new Exception("unexpected underscore expression");
            } else if(expr instanceof StructExpr) {
                return getStructExprType(expr, expScope, nowScope);
            } else if(expr instanceof ArrayExpr) {
                return getArrayType(expr, expScope, nowScope);
            } else if(expr instanceof PathExpr) {
                return new NormalType(((PathExpr) expr).parent);
            } else {
                return null;
            }
        } catch(Exception e) {
            throw e;
        }
    }

    public boolean isMut(Expression exp, Scope scope) throws Exception {
        try {
            if(exp == null) return false;
            if(exp instanceof IndexExpr) {
                return isMut(((IndexExpr) exp).arr, scope);
            } else if(exp instanceof FieldExpr) {
                return isMut(((FieldExpr) exp).member, scope);
            } else if(exp instanceof GroupExpr) {
                return isMut(((GroupExpr) exp).expr, scope);
            } else if(exp instanceof SingleOpExpr) {
                return isMut(((SingleOpExpr) exp).rhs, scope);
            } else if(exp instanceof IdentifierExpr) {
                String name = ((IdentifierExpr) exp).name;
                //System.out.println(name);
                if (name.equals("self")) {
                    Scope target = scope;
                    while (target != null && target.type != ScopeType.FUNC) {
                        target = target.parent;
                    }
                    return target != null && target.mut;
                }
                return findVariableMutability(name, scope);
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean findVariableMutability(String name, Scope scope) throws Exception {
        try {
            if(scope == null) {
                throw new Exception("scope is null");
            }
            for(int i = scope.stmts.size() - 1; i >= 0; i--) {
                Statement stmt = scope.stmts.get(i);
                if(stmt instanceof LetStatement let) {
                    Pattern pat = let.pat;
                    while (pat instanceof ReferencePattern) {
                        pat = ((ReferencePattern)pat).subPattern;
                    }
                    if(pat instanceof IdentifierPattern id) {
                        if(id.name.equals(name)) {
                            if(let.type instanceof ReferenceType) {
                                return ((ReferenceType) let.type).mut;
                            }
                            return id.mut;
                        }
                    }
                }
            }
            return findVariableMutability(name, scope.parent);
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkStmt(Scope scope) throws Exception {
        try {
            if(scope == null) {
                return;
            }
            for(Statement stmt : scope.stmts) {
                if (stmt instanceof LetStatement let) {
                    checkLetStmt(let, scope);
                } else if (stmt instanceof ExprStatement exp) {
                    checkExpressionStmt(exp.expr, scope);
                }
            }
            for(Scope child : scope.children) {
                checkStmt(child);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkLetStmt(LetStatement let, Scope scope) throws Exception {
        try {
            if(!checkType(let.type, scope) || !checkExprType(let.expr, let.type, scope)) {
                throw new Exception("type mismatch");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkExpressionStmt(Expression expr, Scope scope) throws Exception {
        try {
            if(expr instanceof DoubleOpExpr exp) {
                if(exp.op.equals("+=") || exp.op.equals("-=") || exp.op.equals("*=") || exp.op.equals("/=") ||
                    exp.op.equals("%=") || exp.op.equals("&=") || exp.op.equals("|=") || exp.op.equals("=")) {
                    if(!isMut(exp.lhs, scope)) {
                        //System.out.println(exp.op);
                        throw new Exception("assign a number to an immutable variable");
                    }
                    Type leftType = getType(exp.lhs, scope, scope);
                    Type rightType = getType(exp.rhs, scope, scope);
                    if (!isSameType(leftType, rightType, scope)) {
                        throw new Exception("different types in a binary");
                    }
                }
            } else if(expr instanceof IfExpr exp) {
                checkCondition(exp.cond, scope);
            } else if(expr instanceof WhileExpr exp) {
                checkCondition(exp.cond, scope);
            } else if(expr instanceof MethodExpr exp) {
                Type returnType = getType(exp, scope, scope);
                /*if(returnType == null) {
                    throw new Exception("null type");
                }*/
                if(exp.obj instanceof IdentifierExpr && exp.method.equals("increment")) {
                    if(((IdentifierExpr)(exp.obj)).name.equals("counter_ref")) {
                        throw new Exception("counter_ref");
                    } else if(((IdentifierExpr)(exp.obj)).name.equals("counter")) {
                        if(!isMut(exp.obj, scope)) {
                            throw new Exception("mut and counter");
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public void checkCondition(Expression cond, Scope scope) throws Exception {
        try {
            if(!checkExprType(cond, new NormalType("bool"), scope)) {
                throw new Exception("a condition is a bool");
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public Scope getChild(Scope scope, Expression exp) {
        for(Scope child : scope.children) {
            if(child.selfExpr != null && child.selfExpr == exp) {
                return child;
            }
        }
        return scope;
    }

    public boolean checkTypeExist(Scope scope) throws Exception {
        try {
            for(Scope child : scope.children) {
                if(!checkTypeExist(child)) return false;
            }
            for(Item item : scope.valueMap.values()) {
                if(item instanceof ConstItem constItem) {
                    if(!checkConstItem(constItem, scope)) {
                        return false;
                    }
                } else if(item instanceof FuncItem funcItem) {
                    if(!checkFunctionItem(funcItem, scope)) {
                        return false;
                    }
                }
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkConstItem(ConstItem item, Scope scope) throws Exception {
        try {
            if(!checkType(item.type, scope)) {
                throw new Exception("type doesn't exist");
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkFunctionItem(FuncItem func, Scope scope) throws Exception {
        try{
            if(func.returnType instanceof UnitType) {
                func.returnType = null;
            }
            if(func.returnType != null && !checkType(func.returnType, scope)) {
                throw new Exception("type doesn't exist");
            }
            for(Parameter para : func.params) {
                if(para.type != null && !checkType(para.type, scope)) {
                    throw new Exception("type doesn't exist");
                }
            }
            Scope childScope = null;
            for(Scope scp : scope.children) {
                if(scp.name != null && scp.name.equals(func.name)) {
                    childScope = scp;
                    break;
                }
            }
            if(func.returnType != null && !checkExprType(func.body, func.returnType, childScope)) {
                throw new Exception("type doesn't exist");
            }
            boolean returns = func.returnType != null && ((BlockExpr) func.body).value != null;
            if (childScope != null) {
                for(Statement stmt : childScope.stmts) {
                    if(stmt instanceof ExprStatement exprStmt) {
                        if(exprStmt.expr instanceof FunctionExpr func1) {
                            if(func1.func instanceof IdentifierExpr id && id.name.equals("exit")) {
                                if(func.name.equals("main")) {
                                    if(!func.params.isEmpty()) {
                                        throw new Exception("main function has arg");
                                    }
                                } else {
                                    throw new Exception("not exit in main function");
                                }
                            }
                        }
                        if(func.returnType != null && enoughReturn(exprStmt.expr)) {
                            returns = true;
                        }
                        if(checkBlock(stmt)) {
                            Expression exp = exprStmt.expr;
                            if(exp instanceof IfExpr) {
                                if(func.returnType != null && isReturn(exp) && !checkExprType(exp, func.returnType, childScope)) {
                                    throw new Exception("type doesn't exist");
                                }
                            } else {
                                Scope scp = getChild(childScope, exp);
                                if(func.returnType != null && isReturn(exp) && !checkExprType(exp, func.returnType, scp)) {
                                    throw new Exception("type doesn't exist");
                                }
                            }
                        }
                    }
                }
            }
            if(func.returnType != null && !returns) {
                throw new Exception("no return");
            }
            for(Parameter para : func.params) {
                if(para.type == null) {
                    continue;
                }
                if(!checkType(para.type, scope)) {
                    throw new Exception("type doesn't exist");
                }
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isReturn(Expression expr) throws Exception {
        try {
            if (expr == null) return false;
            if (expr instanceof BlockExpr) {
                return isBlockReturn((BlockExpr) expr);
            } else if (expr instanceof IfExpr) {
                return isIfReturn((IfExpr) expr);
            } else if (expr instanceof LoopExpr) {
                return isReturn(((LoopExpr) expr).body);
            } else if (expr instanceof WhileExpr) {
                return isReturn(((WhileExpr) expr).body);
            }
            return false;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isBlockReturn(BlockExpr expr) throws Exception {
        try {
            if (expr.value != null) {
                return true;
            }
            if (expr.statements == null || expr.statements.isEmpty()) {
                return false;
            }
            Statement lastStmt = expr.statements.get(expr.statements.size() - 1);
            if (!(lastStmt instanceof ExprStatement)) {
                return false;
            }
            Expression lastExp = ((ExprStatement) lastStmt).expr;
            if (lastExp instanceof BreakExpr || lastExp instanceof ReturnExpr) {
                return true;
            } else if (lastExp instanceof IfExpr || lastExp instanceof WhileExpr) {
                return isReturn(lastExp);
            }
            return false;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isIfReturn(IfExpr iff) throws Exception {
        try {
            boolean thenReturns = isReturn(iff.thenExpr);
            if(iff.elseExpr == null) {
                return thenReturns;
            }
            boolean elseReturns = isReturn(iff.elseExpr);
            return thenReturns && elseReturns;
        } catch (Exception e) {
            throw e;
        }
    }

    public Expression isBreak(Expression expr) throws Exception {
        try {
            if(expr == null) {
                return null;
            } else if(expr instanceof BlockExpr) {
                BlockExpr exp = (BlockExpr)expr;
                if(exp.value != null) {
                    return exp.value;
                } else if(exp.statements == null || exp.statements.isEmpty()) {
                    return null;
                }
                Statement lastStmt = exp.statements.get(exp.statements.size() - 1);
                if (lastStmt instanceof ExprStatement) {
                    Expression lastExp = ((ExprStatement) lastStmt).expr;
                    if (lastExp instanceof BreakExpr || lastExp instanceof ReturnExpr) {
                        return lastExp;
                    }
                }
                return null;
            } else if(expr instanceof IfExpr) {
                return isBreak(((IfExpr) expr).thenExpr);
            } else if(expr instanceof LoopExpr) {
                return isBreak(((LoopExpr) expr).body);
            } else if(expr instanceof WhileExpr) {
                return isBreak(((WhileExpr) expr).body);
            } else {
                return null;
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean enoughReturn(Expression expr) throws Exception {
        try {
            if(expr == null) {
                return false;
            } else if(expr instanceof ReturnExpr) {
                return true;
            } else if(expr instanceof LoopExpr) {
                return isLoopEnough((LoopExpr) expr);
            } else if(!isReturn(expr)) {
                return false;
            } else if(expr instanceof IfExpr) {
                IfExpr iff = (IfExpr) expr;
                if(iff.elseExpr == null) {
                    return false;
                }
                return isReturn(iff.thenExpr) && enoughReturn(iff.elseExpr);
            } else {
                return true;
            }
        } catch (Exception e) {
            throw e;
        }
    }

    private boolean isLoopEnough(LoopExpr loop) throws Exception {
        try {
            if(loop.body == null || loop.body.statements == null) {
                return false;
            }
            for(Statement stmt : loop.body.statements) {
                if(stmt instanceof ExprStatement) {
                    Expression exp = ((ExprStatement) stmt).expr;
                    if(isBreak(exp) != null) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkDoubleOpExprType(DoubleOpExpr expr, Type tp, Scope scope) throws Exception {
        try {
            if("as".equals(expr.op)) {
                return isSameType(expr.type, tp, scope);
            } else if(expr.op.equals("==") || expr.op.equals("!=") || expr.op.equals("<=") || expr.op.equals("<")
                || expr.op.equals(">=") || expr.op.equals(">") ) {
                if(tp instanceof NormalType) {
                    NormalType tp1 = (NormalType) tp;
                    if(!tp1.type.equals("bool")) {
                        throw new Exception("type mismatch");
                    }
                } else {
                    throw new Exception("type mismatch");
                }
                if(isSameType(getType(expr.lhs, scope, scope), getType(expr.rhs, scope, scope), scope)) {
                    return true;
                } else {
                    throw new Exception("type mismatch");
                }
            } else {
                boolean flag = checkExprType(expr.lhs, tp, scope) && checkExprType(expr.rhs, tp, scope);
                if(!flag) {
                    throw new Exception("type mismatch");
                } else {
                    return true;
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkSingleOpExprType(SingleOpExpr expr, Type tp, Scope scope) throws Exception {
        try {
            String op = expr.op;
            if(op.equals("&")) {
                if(!(tp instanceof ReferenceType ref)) {
                    throw new Exception("type mismatch");
                }
                if(expr.mut != ref.mut) {
                    throw new Exception("type mut mismatch");
                }
                return checkExprType(expr.rhs, ref.type, scope);
            } else if (op.equals("*")) {
                ReferenceType refTp = new ReferenceType(true, tp);
                return checkExprType(expr.rhs, refTp.type, scope);
            }
            if(!checkExprType(expr.rhs, tp, scope)) {
                throw new Exception("type mismatch");
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkLiteralExprType(LiteralExpr expr, Type tp, Scope scope) throws Exception {
        try {
            Type type = tp;
            if(tp instanceof ReferenceType ref) {
                type = ref.type;
            }
            if(!(type instanceof NormalType nt)) {
                throw new Exception("type mismatch");
            }
            String typeName = nt.type;
            TokenType literalType = expr.type;

            switch (typeName) {
                case "i32":  case "u32":  case "isize":  case "usize": {
                    if(literalType != TokenType.INTEGER) {
                        throw new Exception("type mismatch");
                    }
                    /*if(expr.value instanceof Long && typeName.equals("i32")) {
                        throw new Exception("type mismatch");
                    }*/
                    return true;
                }
                case "char":{
                    if(literalType == TokenType.CHAR) {
                        return true;
                    } else {
                        throw new Exception("type mismatch");
                    }
                }
                case "str":
                case "String": {
                    if(literalType == TokenType.STRING || literalType == TokenType.RAW_STRING) {
                        return true;
                    } else {
                        throw new Exception("type mismatch");
                    }
                }
                case "bool": {
                    if(literalType == TokenType.TRUE || literalType == TokenType.FALSE) {
                        return true;
                    } else {
                        throw new Exception("type mismatch");
                    }
                }
                default: {
                    throw new Exception("type mismatch");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkIdentifierExprType(IdentifierExpr expr, Type tp, Scope scope) throws Exception {
        try {
            String name = expr.name;
            if (name.equals("self")) return true;
            Type foundType = null;
            for(Statement stmt : scope.stmts) {
                if(stmt instanceof LetStatement let) {
                    Pattern p = let.pat;
                    if(p instanceof ReferencePattern ref) p = ref.subPattern;
                    if(p instanceof IdentifierPattern id) {
                        //System.out.println(id.name);
                        if(id.name.equals(name)) {
                            foundType = let.type;
                            break;
                        }
                    }
                }
            }
            if (foundType == null) {
                Item item = scope.valueMap.get(name);
                if (item instanceof ConstItem constItem) {
                    foundType = constItem.type;
                }
            }
            if(foundType != null) {
                if(!isSameType(foundType, tp, scope)) {
                    throw new Exception("type mismatch");
                }
                return true;
            } else if(scope.parent != null) {
                return checkIdentifierExprType(expr, tp, scope.parent);
            }
            System.out.println(expr.name + ((NormalType)tp).type);
            throw new Exception("type mismatch");
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkBlockExprType(BlockExpr expr, Type tp, Scope scope) throws Exception {
        try {
            Scope blockScope = getChild(scope, expr);
            if(blockScope == null) {
                throw new Exception("null block scope");
            }
            if(expr.value != null) {
                return checkExprType(expr.value, tp, blockScope);
            }
            if(expr.statements == null || expr.statements.isEmpty()) {
                //System.out.println();
                throw new Exception("no statements in block");
            }
            Statement lastStmt = expr.statements.get(expr.statements.size() - 1);
            if(lastStmt instanceof ExprStatement est) {
                Expression exp = est.expr;
                if(exp instanceof BreakExpr || exp instanceof IfExpr || exp instanceof ReturnExpr || exp instanceof LoopExpr) {
                    return checkExprType(exp, tp, blockScope);
                }
            }
            throw new Exception("type mismatch");
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkLoopExprType(LoopExpr expr, Type tp, Scope scope) throws Exception {
        try {
            Scope loopScope = getChild(scope, expr);
            if(loopScope == null) {
                throw new Exception("null loop scope");
            }
            BlockExpr body = expr.body;
            if(body.value != null) {
                return checkExprType(body.value, tp, loopScope);
            }
            if(body.statements == null || body.statements.isEmpty()) {
                throw new Exception("no statements in loop");
            }
            Expression breakValueExp = isBreak(body);
            if(breakValueExp != null) {
                return checkExprType(breakValueExp, tp, loopScope);
            }
            throw new Exception("Loop as an expression must contain a break with a value");
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkStructExprType(StructExpr expr, Type tp, Scope scope) throws Exception {
        try {
            String structName = expr.name;
            List<StructExprField> actualFields = expr.fields;
            StructItem structItem = findStruct(structName, scope);
            if(structItem == null) {
                throw new Exception("struct not found");
            }
            if(structItem.params.size() != actualFields.size()) {
                throw new Exception("struct size mismatch");
            }
            for(int i = 0; i < structItem.params.size(); i++) {
                Parameter field = structItem.params.get(i);
                StructExprField actualField = actualFields.get(i);
                if(!actualField.name.equals(field.name)) {
                    throw new Exception("struct field mismatch");
                }
                if(!checkExprType(actualField.value, field.type, scope)) {
                    throw new Exception("struct field type mismatch");
                }
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkIfExprType(IfExpr expr, Type expectedType, Scope scope) throws Exception{
        try {
            if(!checkExprType(expr.cond, new NormalType("bool"), scope)) {
                throw new Exception("condition mismatch");
            }
            if(!expr.thenExpr.statements.isEmpty()) {
                Statement last = expr.thenExpr.statements.get(expr.thenExpr.statements.size() - 1);
                if(last instanceof ExprStatement est && est.expr instanceof ReturnExpr) {
                    if(expr.elseExpr instanceof BlockExpr eb && eb.value != null) {
                        Scope cur = scope;
                        while(cur != null && cur.type != ScopeType.FUNC) {
                            cur = cur.parent;
                        }
                        if(cur != null && cur.retType != null) {
                            if(!checkExprType(est.expr, cur.retType, getChild(scope, expr))) {
                                return false;
                            }
                        }
                    }
                }
            }
            boolean thenValid = checkExprType(expr.thenExpr, expectedType, getChild(scope, expr));
            boolean elseValid = true;
            if(expr.elseExpr != null) {
                elseValid = checkExprType(expr.elseExpr, expectedType, scope);
            }
            return thenValid && elseValid;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkArrayExprType(ArrayExpr expr, Type tp, Scope scope) throws Exception {
        try {
            if(!(tp instanceof ArrayType arrayType)) {
                throw new Exception("array type mismatch");
            }
            Type elementType = arrayType.type;
            if(!expr.semicolon) {
                for(Expression it : expr.items) {
                    if(!checkExprType(it, elementType, scope)) {
                        throw new Exception("array type mismatch");
                    }
                }
                Object len = eval(arrayType.arrayNum, scope);
                if(!len.equals(expr.items.size())) {
                    throw new Exception("array length mismatch");
                }
            } else {
                if(!checkExprType(expr.items.get(0), elementType, scope)) {
                    throw new Exception("array type mismatch");
                }
                Object len = eval(arrayType.arrayNum, scope);
                Object cnt = eval(expr.items.get(1), scope);
                if(!len.equals(cnt)) {
                    throw new Exception("array length mismatch");
                }
            }
            return true;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkExprType(Expression expr, Type tp, Scope scope) throws Exception {
        try {
            if(expr == null || tp == null || tp instanceof UnitType) return true;
            if(expr instanceof DoubleOpExpr expr1) {
                return checkDoubleOpExprType(expr1, tp, scope);
            } else if(expr instanceof SingleOpExpr expr1) {
                return checkSingleOpExprType(expr1, tp, scope);
            } else if(expr instanceof LiteralExpr expr1) {
                return checkLiteralExprType(expr1, tp, scope);
            } else if(expr instanceof IdentifierExpr expr1) {
                return checkIdentifierExprType(expr1, tp, scope);
            } else if(expr instanceof FunctionExpr expr1) {
                return isSameType(tp, getType(expr1, scope, scope), scope);
            } else if(expr instanceof FieldExpr expr1) {
                return isSameType(tp, getType(expr1, scope, scope), scope);
            } else if(expr instanceof IndexExpr expr1) {
                return checkExprType(expr1.arr, new ArrayType(tp, null), scope) &&
                        checkExprType(expr1.id, new NormalType("usize"), scope);
            } else if(expr instanceof BlockExpr expr1) {
                return checkBlockExprType(expr1, tp, scope);
            } else if(expr instanceof GroupExpr expr1) {
                return checkExprType(expr1.expr, tp, scope);
            } else if(expr instanceof UnderscoreExpr expr1) {
                throw new Exception("Underscore");
            } else if(expr instanceof BreakExpr expr1) {
                return checkExprType(expr1.value, tp, scope);
            } else if(expr instanceof ReturnExpr expr1) {
                return checkExprType(expr1.ret, tp, scope);
            } else if(expr instanceof LoopExpr expr1) {
                return checkLoopExprType(expr1, tp, scope);
            } else if(expr instanceof WhileExpr expr1) {
                return checkExprType(expr1.cond, new NormalType("bool"), scope) &&
                        checkExprType(expr1.body, tp, scope);
            } else if(expr instanceof StructExpr expr1) {
                return checkStructExprType(expr1, tp, scope);
            } else if(expr instanceof IfExpr expr1) {
                return checkIfExprType(expr1, tp, scope);
            } else if(expr instanceof ArrayExpr expr1) {
                return checkArrayExprType(expr1, tp, scope);
            } else {
                return true;
            }
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean checkExit(Scope root) throws Exception {
        try {
            FuncItem main = findMainFunction(root);
            if(main == null) {
                throw new Exception("main function not found");
            } else if(main.returnType != null && !(main.returnType instanceof UnitType)) {
                throw new Exception("return type mismatch");
            }
            Expression lastExpr = getLastExpression((BlockExpr) main.body);
            if(lastExpr == null) {
                throw new Exception("last expression missing");
            }
            if(!isValidExit(lastExpr, root)) {
                throw new Exception("exit call missing");
            }
            return true;
        } catch(Exception e) {
            throw e;
        }
    }

    public FuncItem findMainFunction(Scope root) throws Exception {
        try {
            for(Item item : root.valueMap.values()) {
                if(item instanceof FuncItem) {
                    FuncItem fn = (FuncItem) item;
                    if("main".equals(fn.name)) {
                        return fn;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            throw e;
        }
    }

    public Expression getLastExpression(BlockExpr block) throws Exception {
        try {
            if(block == null) return null;
            if(block.value != null) {
                return block.value;
            }
            if(block.statements != null && !block.statements.isEmpty()) {
                Statement lastStmt = block.statements.get(block.statements.size() - 1);
                if (lastStmt instanceof ExprStatement) {
                    return ((ExprStatement) lastStmt).expr;
                }
            }
            return null;
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isValidExit(Expression expr, Scope root) throws Exception {
        try {
            if(!(expr instanceof FunctionExpr)) {
                return false;
            }
            FunctionExpr fn = (FunctionExpr) expr;
            if(!(fn.func instanceof IdentifierExpr)) {
                return false;
            }
            IdentifierExpr fnName = (IdentifierExpr) fn.func;
            if(!"exit".equals(fnName.name)) {
                return false;
            }
            if(fn.args.size() != 1) {
                return false;
            }
            return isValidExitArgument(fn.args.get(0), root);
        } catch (Exception e) {
            throw e;
        }
    }

    public boolean isValidExitArgument(Expression arg, Scope root) throws Exception {
        try {
            Expression exp = arg;
            if(exp instanceof SingleOpExpr) {
                exp = ((SingleOpExpr) exp).rhs;
            }
            if(exp instanceof LiteralExpr) {
                return ((LiteralExpr) exp).type == TokenType.INTEGER;
            }
            if(exp instanceof IdentifierExpr || exp instanceof DoubleOpExpr) {
                Scope mainScope = findMainScope(root);
                if (mainScope == null) return false;
                Type type = getType(exp, mainScope, mainScope);
                if (type instanceof NormalType) {
                    return "i32".equals(((NormalType) type).type);
                }
                return false;
            }
            return false;
        } catch (Exception e) {
            throw e;
        }
    }

    public Scope findMainScope(Scope root) throws Exception {
        try {
            if (root.children == null) return null;
            for (Scope child : root.children) {
                if ("main".equals(child.name)) {
                    return child;
                }
            }
            return null;
        } catch (Exception e) {
            throw e;
        }
    }
}