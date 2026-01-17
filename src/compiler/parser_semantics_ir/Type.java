package parser_semantics_ir;

public abstract class Type{}

class NormalType extends Type{
    public String type;
    public NormalType(String type){
        this.type = type;
    }
}

class UnitType extends Type{

}

class ReferenceType extends Type{
    public boolean mut;
    public Type type;
    public ReferenceType(boolean mut, Type type) {
        this.mut = mut;
        this.type = type;
    }
}

class ArrayType extends Type{
    public Type type;
    public Expression arrayNum;
    public ArrayType(Type type, Expression arrayNum) {
        this.type = type;
        this.arrayNum = arrayNum;
    }
}