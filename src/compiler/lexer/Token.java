package lexer;

class Position {
    public int line;
    public int col;
    public int index;
    public Position(int line, int col, int index) {
        this.line = line;
        this.col = col;
        this.index = index;
    }
}

public class Token {
    public TokenType type = TokenType.EMPTY;
    public String value;
    public Position pos;
    public int id;
    public Token() {
        this.type = TokenType.EMPTY;
        this.value = "";
        this.pos = new Position(0, 0, 0);
    }
    public Token(TokenType type, String value, Position pos) {
        this.type = type;
        this.value = value;
        this.pos = pos;
    }
    public void write() {
        System.out.print("type: " + type.getLiteral() + " value: " + value + "\n");
    }

    @Override
    public String toString() {
        return String.format("Token(%s, '%s', cnt %d)", type, value, id);
    }
}