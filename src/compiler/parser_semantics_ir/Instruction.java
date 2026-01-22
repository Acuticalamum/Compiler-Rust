package parser_semantics_ir;
import java.util.*;

public abstract class Instruction {
    void print(java.io.PrintStream out) {

    }
}

enum Operator {
    ADD,
    SUB,
    MUL,
    SDIV,
    SREM,
    UDIV,
    UREM,
    AND,
    OR,
    XOR,
    SHL,
    ASHR
};

enum Condition {
    EQ,
    NEQ,
    SLT,
    SGT,
    SGE,
    SLE,
    ULT,
    UGT,
    UGE,
    ULE
};


class BinaryInstr extends Instruction {
    public String res;
    public String type;
    public String lhs;
    public Operator op;
    public String rhs;
    BinaryInstr(String res, Operator op, String type, String lhs, String rhs) {
        this.res = res;
        this.type = type;
        this.lhs = lhs;
        this.op = op;
        this.rhs = rhs;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = %s %s %s, %s\n", res, op, type, lhs, rhs);
    }
}

class BranchInstr extends Instruction {
    public boolean isCond;
    public String cond;
    public String label1;
    public String label2;
    BranchInstr(boolean isCond, String cond, String label1, String label2) {
        this.isCond = isCond;
        this.cond = cond;
        this.label1 = label1;
        this.label2 = label2;
    }
    void print(java.io.PrintStream out) {
        if(isCond) {
            out.printf("br i1 %s, label %%%s, label %%%s\n", cond, label1, label2);
        } else{
            out.printf("br label %%%s\n", label1);
        }
    }
}

class ReturnInstr extends Instruction {
    public String type;
    public String value;
    public boolean isVoid;
    ReturnInstr(String type, String value, boolean isVoid) {
        this.type = type;
        this.value = value;
        this.isVoid = isVoid;
    }
    void print(java.io.PrintStream out) {
        if (isVoid) {
            out.println("ret void");
        } else{
            out.printf("ret %s %s\n", type, value);
        }
    }
}

class AllocateInstr extends Instruction {
    public String name;
    public String type;
    AllocateInstr(String name, String type) {
        this.name = name;
        this.type = type;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = alloca %s\n", name, type);
    }
}

class LoadInstr extends Instruction {
    public String dest;
    public String type;
    public String src;
    LoadInstr(String dest, String type, String src) {
        this.dest = dest;
        this.type = type;
        this.src = src;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = load %s, ptr %s\n", dest, type, src);
    }
}

class StoreInstr extends Instruction {
    public String value;
    public String type;
    public String dest;
    StoreInstr(String value, String type, String dest) {
        this.value = value;
        this.type = type;
        this.dest = dest;
    }
    void print(java.io.PrintStream out) {
        out.printf("store %s %s, ptr %s\n", type, value, dest);
    }
}

class GEPInstr extends Instruction {
    public String res;
    public String type;
    public String ptr;
    public Integer size;
    public List<String> types;
    public List<String> indices;

    GEPInstr(String res, String type, String ptr, Integer size, List<String> types, List<String> indices) {
        this.res = res;
        this.type = type;
        this.ptr = ptr;
        this.size = size;
        this.types = types;
        this.indices = indices;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = getelementptr %s, ptr %s", res, type, ptr);
        for(int i = 0; i < size; i++) {
            out.printf(", %s %s", types.get(i), indices.get(i));
        }
        out.print("\n");
    }
}

class IcmpInstr extends Instruction {
    public String res;
    public Condition cond;
    public String type;
    public String lhs;
    public String rhs;
    IcmpInstr(String res, Condition cond, String type, String lhs, String rhs) {
        this.res = res;
        this.cond = cond;
        this.type = type;
        this.lhs = lhs;
        this.rhs = rhs;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = icmp %s %s %s, %s\n", res, cond, type, lhs, rhs);
    }
}

class CallInstr extends Instruction {
    public String res;
    public String type;
    public String name;
    public List<String> types;
    public List<String> values;
    public Integer size;
    CallInstr(String res, String type, String name, List<String> types, List<String> values, Integer size) {
        this.res = res;
        this.type = type;
        this.name = name;
        this.types = types;
        this.values = values;
        this.size = size;
    }
    void print(java.io.PrintStream out) {
        if(res == null) {
            out.printf("call %s %s(", type, name);
        } else{
            out.printf("%s = call %s %s(", res, type, name);
        }
        for(int i = 0; i < size - 1; i++) {
            out.printf("%s %s, ", types.get(i), values.get(i));
        }
        if(size != 0) {
            out.printf("%s %s)\n", types.get(size - 1), values.get(size - 1));
        } else{
            out.print(")\n");
        }
    }
}

class PhiInstr extends Instruction {
    public String res;
    public String type;
    public List<String> values;
    public List<String> labels;
    public Integer size;
    PhiInstr(String res, String type, List<String> values, List<String> labels, Integer size) {
        this.res = res;
        this.type = type;
        this.values = values;
        this.labels = labels;
        this.size = size;
    }
    void print(java.io.PrintStream out) {
        out.printf("%s = phi %s ", res, type);
        for (int i = 0; i < size; i++) {
            out.printf("[ %s, %s ]", values.get(i), labels.get(i));
            if (i != size - 1) {
                out.print(", ");
            }
        }
        out.print("\n");
    }
}

class SelectInstr extends Instruction {
    public String res;
    public String cond;
    public String type1;
    public String type2;
    public String value1;
    public String value2;
    public SelectInstr(String res, String cond, String type1, String type2, String value1, String value2) {
        this.res = res;
        this.cond = cond;
        this.type1 = type1;
        this.type2 = type2;
        this.value1 = value1;
        this.value2 = value2;
    }
    public void print(java.io.PrintStream out) {
        out.printf("%s = select i1 %s, %s %s, %s %s\n", res, cond, type1, value1, type2, value2);
    }
}

class StructType extends Instruction {
    public String type;
    public List<String> fields;
    public StructType(String type, List<String> fields) {
        this.type = type;
        this.fields = fields;
    }
    public void print(java.io.PrintStream out) {
        out.printf("%s = type { %s }\n", type, String.join(", ", fields));
    }
}

class Label extends Instruction {
    public String name;
    public Label(String name) {
        this.name = name;
    }
    public void print(java.io.PrintStream out) {
        out.println(name + ":\n");
    }
}

class Header extends Instruction {
    public String name;
    public String returnType;
    public List<String> types;
    public List<String> names;
    public boolean isDeclare = false;
    public Header(String name, String returnType, List<String> types, List<String> names) {
        this.name = name;
        this.returnType = returnType;
        this.types = types;
        this.names = names;
    }
    public void print(java.io.PrintStream out) {
        if(isDeclare) {
            String params = String.join(", ", types);
            out.printf("declare %s %s(%s)\n\n", returnType, name, params);
        } else {
            out.print("define ");
            String type = returnType == null ? "void" : returnType;
            out.print(type + " " + name + "(");
            for(int i = 0; i < types.size(); i++) {
                out.print(types.get(i) + " " + names.get(i));
                if(i != types.size() - 1) {
                    out.print(", ");
                }
            }
            out.println(") {");
        }
    }
}

class ConstantInstr extends Instruction {
    public String name;
    public String type;
    public String value;
    public ConstantInstr(String name, String type, String value) {
        this.name = name;
        this.type = type;
        this.value = value;
    }
    public void print(java.io.PrintStream out) {
        out.printf("%s = constant %s %s\n", name, type, value);
    }
}


