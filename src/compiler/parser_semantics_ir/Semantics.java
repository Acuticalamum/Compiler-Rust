package parser_semantics_ir;

import java.util.*;

public class Semantics {
    public final List<Item> items;
    public Scope root;
    public int cnt;
    public List<String> normalTypes = new ArrayList<>();
    public List<TraitItem> traits = new ArrayList<>();
    public Checker checker = new Checker();
    public Semantics(List<Item> items) {
        this.items = items;
        root = new Scope(ScopeType.CRATE, "", null, 0);
        cnt = 1;
        normalTypes.add("i32");
        normalTypes.add("isize");
        normalTypes.add("u32");
        normalTypes.add("usize");
        normalTypes.add("char");
        normalTypes.add("bool");
        normalTypes.add("str");
        normalTypes.add("String");
    }

    void putFuncItem(Statement stmt, Scope scope) throws Exception {
        try {
            FuncItem function = (FuncItem) stmt;
            scope.valueMap.put(function.name, function);
            scan(function, scope);
        } catch (Exception e) {
            throw e;
        }
    }

    void putTraitItem(Statement stmt, Scope scope) throws Exception {
        try {
            TraitItem trait_ = (TraitItem) stmt;
            scope.typeMap.put(trait_.name, trait_);
        } catch (Exception e) {
            throw e;
        }
    }

    void putImplItem(Statement stmt, Scope scope) throws Exception {
        try {
            ImplItem impl = (ImplItem) stmt;
            scan(impl, scope);
        } catch (Exception e) {
            throw e;
        }
    }

    void putConstItem(Statement stmt, Scope scope) throws Exception {
        try {
            ConstItem const_ = (ConstItem) stmt;
            scope.valueMap.put(const_.name, const_);
        } catch(Exception e) {
            throw e;
        }
    }

    void putEnumItem(Statement stmt, Scope scope) throws Exception {
        try {
            EnumItem enum_ = (EnumItem) stmt;
            scope.typeMap.put(enum_.name, enum_);
        } catch (Exception e) {
            throw e;
        }
    }

    void putStructItem(Statement stmt, Scope scope) throws Exception {
        try {
            StructItem struct = (StructItem) stmt;
            scope.typeMap.put(struct.name, struct);
        } catch (Exception e) {
            throw e;
        }
    }

    void putExprStatement(FuncItem func, Statement stmt, Scope scope) throws Exception {
        try {
            if(checker.checkBlock(stmt)) {
                scope.stmts.add(stmt);
                scan(stmt, scope);
            } else {
                Expression expr = ((ExprStatement)stmt).expr;
                if(expr instanceof BreakExpr || expr instanceof ContinueExpr) {
                    boolean loop = false;
                    Scope cur = scope;
                    while(cur != null) {
                        if(cur.type == ScopeType.LOOP || cur.type == ScopeType.WHILE) {
                            loop = true;
                            break;
                        } else {
                            cur = cur.parent;
                        }
                    }
                    if(!loop) {
                        throw new Exception("Loop Error");
                    }
                } else if(expr instanceof FunctionExpr) {
                    FunctionExpr function = (FunctionExpr) expr;
                    String name_ = ((IdentifierExpr)(function.func)).name;
                    if(name_.equals("exit") && (func == null || !func.name.equals("main"))) {
                        throw new Exception("Exit Error");
                    }
                    for(Expression arg : function.args) {
                        if(arg instanceof IfExpr) {
                            scan(((IfExpr)arg).selfStatement, scope);
                        }
                    }
                } else if(expr instanceof DoubleOpExpr) {
                    List<IfExpr> list = checker.getIfList(expr);
                    for(IfExpr ifexpr : list) {
                        scan(ifexpr.selfStatement, scope);
                    }
                }
                scope.stmts.add(stmt);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void putLetStatement(Statement stmt, Scope scope) throws Exception {
        try {
            LetStatement let = (LetStatement) stmt;
            if(checker.checkBlock(let.selfStatement)) {
                scan(let.selfStatement, scope);
            } else {
                Expression expr = let.expr;
                if(expr instanceof DoubleOpExpr) {
                    List<IfExpr> list = checker.getIfList(expr);
                    for(IfExpr ifexpr : list) {
                        scan(ifexpr.selfStatement, scope);
                    }
                }
            }
            scope.stmts.add(stmt);
        } catch (Exception e) {
            throw e;
        }
    }

    void scanFuncItem(FuncItem func, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.FUNC;
            BlockExpr block = (BlockExpr) func.body;
            List<Statement> stmts = block.statements;
            scope.retType = func.returnType;
            scope.retValue = block.value;
            scope.name = func.name;
            if (!func.params.isEmpty()) {
                Parameter para = func.params.get(0);
                if(para.self) {
                    scope.self = true;
                    scope.mut = para.mut;
                    scope.ref = para.ref;
                }
                for(Parameter para_ : func.params) {
                    if(para_.self) continue;
                    LetStatement st = new LetStatement(para_.pattern, null, para_.type);
                    //System.out.println(((IdentifierPattern)para_.pattern).name);
                    scope.stmts.add(st);
                }
            }
            for(Statement stmt : stmts) {
                if(stmt instanceof StructItem) {
                    putStructItem(stmt, scope);
                } else if(stmt instanceof FuncItem) {
                    putFuncItem(stmt, scope);
                } else if(stmt instanceof EnumItem) {
                    putEnumItem(stmt, scope);
                } else if(stmt instanceof ImplItem) {
                    putImplItem(stmt, scope);
                } else if(stmt instanceof TraitItem) {
                    putTraitItem(stmt, scope);
                } else if(stmt instanceof ConstItem) {
                    putConstItem(stmt, scope);
                } else if(stmt instanceof ExprStatement) {
                    putExprStatement(func, stmt, scope);
                } else if(stmt instanceof LetStatement) {
                    putLetStatement(stmt, scope);
                }
            }
            if(block.value instanceof IfExpr) {
                scan(((IfExpr) block.value).selfStatement, scope);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scanImplItem(ImplItem impl, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.IMPL;
            List<Item> items = impl.items;
            scope.implType = impl.type;
            scope.implTrait = impl.name;
            for (Item item : items) {
                if (item instanceof ConstItem) {
                    putConstItem(item, scope);
                } else if (item instanceof FuncItem) {
                    putFuncItem(item, scope);
                } else {
                    throw new Exception("Unknown Item");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scanLoopExpr(LoopExpr loop, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.LOOP;
            scope.retValue = loop.body.value;
            List<Statement> stmts = loop.body.statements;
            for(Statement stmt : stmts) {
                if(stmt instanceof FuncItem) {
                    putFuncItem(stmt, scope);
                } else if(stmt instanceof StructItem) {
                    putStructItem(stmt, scope);
                } else if(stmt instanceof EnumItem) {
                    putEnumItem(stmt, scope);
                } else if(stmt instanceof ConstItem) {
                    putConstItem(stmt, scope);
                } else if(stmt instanceof ExprStatement) {
                    putExprStatement(null, stmt, scope);
                } else if(stmt instanceof LetStatement) {
                    putLetStatement(stmt, scope);
                } else {
                    throw new Exception("Unknown Statement");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scanWhileExpr(WhileExpr whileExpr, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.WHILE;
            scope.retValue = whileExpr.body.value;
            List<Statement> stmts = whileExpr.body.statements;
            List<IfExpr> list = checker.getIfList(whileExpr.cond);
            if(!list.isEmpty()) {
                for(IfExpr ifExpr : list) {
                    scan(ifExpr.selfStatement, scope);
                }
            }
            for(Statement stmt : stmts) {
                if(stmt instanceof FuncItem) {
                    putFuncItem(stmt, scope);
                } else if(stmt instanceof StructItem) {
                    putStructItem(stmt, scope);
                } else if(stmt instanceof EnumItem) {
                    putEnumItem(stmt, scope);
                } else if(stmt instanceof ConstItem) {
                    putConstItem(stmt, scope);
                } else if(stmt instanceof ExprStatement) {
                    putExprStatement(null, stmt, scope);
                } else if(stmt instanceof LetStatement) {
                    putLetStatement(stmt, scope);
                } else {
                    throw new Exception("Unknown Statement");
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scanBlockExpr(BlockExpr block, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.BLOCK;
            scope.retValue = block.value;
            List<Statement> stmts = block.statements;
            for (Statement stmt : stmts) {
                if(stmt instanceof FuncItem) {
                    putFuncItem(stmt, scope);
                } else if(stmt instanceof StructItem) {
                    putStructItem(stmt, scope);
                } else if(stmt instanceof EnumItem) {
                    putEnumItem(stmt, scope);
                } else if(stmt instanceof ConstItem) {
                    putConstItem(stmt, scope);
                } else if(stmt instanceof ExprStatement) {
                    putExprStatement(null, stmt, scope);
                } else if(stmt instanceof LetStatement) {
                    putLetStatement(stmt, scope);
                } else {
                    throw new Exception("Unknown Statement");
                }
            }
            if(block.value instanceof IfExpr) {
                scan(((IfExpr) block.value).selfStatement, scope);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scanIfExpr(IfExpr ifExpr, Scope scope, Scope parent) throws Exception {
        try {
            scope.type = ScopeType.IF;
            ifExpr.selfStatement.scope = scope;
            scope.retValue = ifExpr.thenExpr.value;
            List<Statement> stmts = ifExpr.thenExpr.statements;
            List<IfExpr> list = checker.getIfList(ifExpr.cond);
            if(!list.isEmpty()) {
                for(IfExpr ifExpr_ : list) {
                    scan(ifExpr_.selfStatement, scope);
                }
            }
            for(Statement stmt : stmts) {
                if(stmt instanceof FuncItem) {
                    putFuncItem(stmt, scope);
                } else if(stmt instanceof StructItem) {
                    putStructItem(stmt, scope);
                } else if(stmt instanceof EnumItem) {
                    putEnumItem(stmt, scope);
                } else if(stmt instanceof ConstItem) {
                    putConstItem(stmt, scope);
                } else if(stmt instanceof ExprStatement) {
                    putExprStatement(null, stmt, scope);
                } else if(stmt instanceof LetStatement) {
                    putLetStatement(stmt, scope);
                } else {
                    throw new Exception("Unknown Statement");
                }
            }
            if(ifExpr.thenExpr.value instanceof IfExpr) {
                scan(((IfExpr) ifExpr.thenExpr.value).selfStatement, scope);
            }
            if(ifExpr.elseExpr instanceof IfExpr || ifExpr.elseExpr instanceof BlockExpr) {
                scan(ifExpr.elseStatement, scope);
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void scan(Statement stmt, Scope parent) throws Exception {
        try {
            Scope scope = new Scope(null, null, parent, cnt++);
            stmt.scope = scope;
            if(stmt instanceof FuncItem func) {
                scanFuncItem(func, scope, parent);
            } else if(stmt instanceof ImplItem impl) {
                scanImplItem(impl, scope, parent);
            } else if(stmt instanceof ExprStatement && checker.checkBlock(stmt)) {
                Expression expr = ((ExprStatement)stmt).expr;
                scope.selfExpr = expr;
                if(expr instanceof LoopExpr loop) {
                    scanLoopExpr(loop, scope, parent);
                } else if(expr instanceof WhileExpr whileExpr) {
                    scanWhileExpr(whileExpr, scope, parent);
                } else if(expr instanceof BlockExpr block) {
                    scanBlockExpr(block, scope, parent);
                } else if(expr instanceof IfExpr ifExpr) {
                    scanIfExpr(ifExpr, scope, parent);
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    void build() throws Exception {
        try {
            for(Item item : items) {
                if(item instanceof FuncItem) {
                    FuncItem func = (FuncItem) item;
                    Item existing = root.valueMap.get(func.name);
                    if(existing instanceof FuncItem) {
                        throw new Exception("Duplicate Function Name");
                    }
                    putFuncItem(item, root);
                } else if(item instanceof ImplItem) {
                    putImplItem(item, root);
                } else if(item instanceof ConstItem) {
                    putConstItem(item, root);
                } else if(item instanceof TraitItem) {
                    traits.add((TraitItem) item);
                    putTraitItem(item, root);
                } else if(item instanceof StructItem) {
                    putStructItem(item, root);
                } else if(item instanceof EnumItem) {
                    putEnumItem(item, root);
                }
            }
        } catch(Exception e) {
            throw e;
        }
    }

    public boolean checkSemantics() throws Exception {
        try {
            build();
            boolean result = true;
            checker.checkImpl(root, traits);
            checker.checkStmt(root);
            if(!checker.checkExit(root)) {
                result = false;
            }
            if(!checker.checkTypeExist(root)) {
                result = false;
            }
            checker.checkStruct(root);
            checker.checkTrait(root, root, traits);
            return result;
        } catch (Exception e) {
            throw e;
        }
    }
}
