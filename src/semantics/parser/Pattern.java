package parser;

abstract class Pattern{}

class IdentifierPattern extends Pattern{
    public String name;
    public boolean ref;
    public boolean mut;
    public IdentifierPattern(String name, boolean ref, boolean mut) {
        this.name = name;
        this.ref = ref;
        this.mut = mut;
    }
}

class ReferencePattern extends Pattern{
    public String name;
    public boolean mut;
    public Pattern subPattern;
    public ReferencePattern(String name, boolean mut, Pattern subPattern)
    {
        this.name = name;
        this.mut = mut;
        this.subPattern = subPattern;
    }
}