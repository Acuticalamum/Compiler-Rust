package parser;

import java.util.*;

abstract class Item extends Statement{}

class FuncItem extends Item {
    public String name;
    public boolean const_;
    public Expression body;
    public Type returnType;
    public FuncItem(String name, boolean const_, Expression body, Type returnType) {
        this.name = name;
        this.const_ = const_;
        this.body = body;
        this.returnType = returnType;
    }
}

class StructItem extends Item {

}

class ImplItem extends Item {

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

}