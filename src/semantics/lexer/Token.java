package lexer;

public class Token {
    public TokenType type = TokenType.EMPTY;
    public String value;
    public Token(TokenType type, String value) {
        this.type = type;
        this.value = value;
    }
    public void write() {
        System.out.print("type: " + type.getLiteral() + " value: " + value + "\n");
    }
}
