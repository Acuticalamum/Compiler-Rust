package parser_semantics_ir;

import java.util.*;

enum ScopeType {
    CRATE,
    BLOCK,
    IF,
    WHILE,
    LOOP,
    IMPL,
    FUNC
}

public class Scope {
    public ScopeType type;
    public String name;
    public List<Scope> children = new ArrayList<>();
    public Scope parent;
    public HashMap<String, Item> typeMap = new HashMap<>();
    public HashMap<String, Item> valueMap = new HashMap<>();
    public Type retType; //函数返回值
    public Expression retValue;
    public Expression selfExpr = null;
    public boolean ref;
    public boolean mut;
    public boolean self;  //函数的自身成员参数
    public String implTrait;
    public Type implType;
    public Item TraitItem;   //impl方法
    public int id;
    public List<Statement> stmts = new ArrayList<>();

    public Scope(ScopeType type, String name, Scope parent, int id) {
        if(parent != null) {
            parent.children.add(this);
        }
        this.type = type;
        this.name = name;
        this.parent = parent;
        this.id = id;
    }
}

