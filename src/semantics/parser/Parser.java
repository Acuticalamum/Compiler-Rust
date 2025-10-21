package parser;
import lexer.*;
import java.util.*;

public class Parser {
    public final List<Token> tokens;
    public int idx = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    Item ParseItem() {
        try {
            Token cur = tokens.get(idx);
            if (cur.type == TokenType.CONST) {
                return null;
            } else if (cur.type == TokenType.ENUM) {
                return null;
            } else if (cur.type == TokenType.FN) {
                return null;
            } else if (cur.type == TokenType.IMPL) {
                return null;
            } else if (cur.type == TokenType.STRUCT) {
                return null;
            } else if (cur.type == TokenType.TRAIT) {
                return null;
            } else {
                throw new RuntimeException("Unknown item type: " + cur.type);
            }
        } catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

}
