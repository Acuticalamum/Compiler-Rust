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

