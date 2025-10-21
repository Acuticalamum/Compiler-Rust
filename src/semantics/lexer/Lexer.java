package lexer;

public class Lexer {
    private final String input;
    public Lexer(String input) {
        this.input = input;
    }
    public String preprocess() {
        return input;
    }
    public Token nextToken() {
        return new Token(TokenType.AS, "AS");
    }
}