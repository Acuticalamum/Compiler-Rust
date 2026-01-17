package parser_semantics_ir;

import java.util.*;

public abstract class Item extends Statement{}

class Parameter {
    public boolean ref;
    public boolean self;
    public boolean mut;
    public boolean pub;
    public String name;
    public Pattern pattern;
    public Type type;
    public Parameter(String name, Type type) {
        this.name = name;
        this.type = type;
    }
}

class FuncItem extends Item {
    public String name;
    public List<Parameter> params;
    public boolean isconst;
    public Expression body;
    public Type returnType;
    public FuncItem(String name, List<Parameter> params, boolean const_, Expression body, Type returnType) {
        this.name = name;
        this.params = params;
        this.isconst = const_;
        this.body = body;
        this.returnType = returnType;
    }
}

class StructItem extends Item {
    public String name;
    public List<Parameter> params;
    public List<Scope> impls;
    public StructItem(String name, List<Parameter> params) {
        this.name = name;
        this.params = params;
        this.impls = new ArrayList<>();
    }
}

class ImplItem extends Item {
    public String name;
    public Type type;
    public List<Item> items;
    ImplItem(String name, Type type, List<Item> items) {
        this.name = name;
        this.type = type;
        this.items = items;
    }
}

class ConstItem extends Item {
    public String name;
    public Type type;
    public Expression value;
    public ConstItem(String name, Type type, Expression value) {
        this.name = name;
        this.type = type;
        this.value = value;
    }
}

class EnumItem extends Item {
    public String name;
    public List<String> values;
    EnumItem(String name, List<String> values) {
        this.name = name;
        this.values = values;
    }
}

class TraitItem extends Item {
    public String name;
    public List<Item> items;
    TraitItem(String name, List<Item> items) {
        this.name = name;
        this.items = items;
    }
}