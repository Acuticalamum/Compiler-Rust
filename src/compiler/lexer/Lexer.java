package lexer;

import java.rmi.server.ExportException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

class Rule {
    public final TokenType type;
    public final Pattern pattern;

    private Rule(TokenType type, Pattern pattern) {
        this.type = type;
        this.pattern = pattern;
    }

    public static Rule newRule(TokenType type, String pattern) throws Exception {
        try {
            Pattern regex = Pattern.compile(pattern);
            return new Rule(type, regex);
        } catch (PatternSyntaxException e) {
            throw new Exception("Invalid regex pattern\n");
        }
    }
}

public class Lexer {
    private final String input;
    private Position pos;
    List<Rule> rules = new ArrayList<>();
    Map<String, TokenType> keywords = new HashMap<>();

    private void newRule(TokenType tokenType, String pattern) throws Exception {
        String pat = pattern.startsWith("^") ? pattern : "^" + pattern;
        Rule rule = Rule.newRule(tokenType, pat);
        this.rules.add(rule);
    }

    public Lexer(String input) throws Exception {
        this.input = input;
        this.pos = new Position(1, 1, 0);

        newRule(TokenType.DOT_DOT_DOT, "\\.\\.\\.");
        newRule(TokenType.DOT_DOT_EQ, "\\.=");
        newRule(TokenType.LT_LEQ, "<<=");
        newRule(TokenType.GT_GEQ, ">>=");

        newRule(TokenType.EQ_EQ, "==");
        newRule(TokenType.NEQ, "!=");
        newRule(TokenType.LEQ, "<=");
        newRule(TokenType.GEQ, ">=");
        newRule(TokenType.AND_AND, "&&");
        newRule(TokenType.OR_OR, "\\|\\|");
        newRule(TokenType.R_ARROW, "->");
        newRule(TokenType.FAT_ARROW, "=>");
        newRule(TokenType.PLUS_EQ, "\\+=");
        newRule(TokenType.MINUS_EQ, "-=");
        newRule(TokenType.MUL_EQ, "\\*=");
        newRule(TokenType.DIV_EQ, "/=");
        newRule(TokenType.MOD_EQ, "%=");
        newRule(TokenType.XOR_EQ, "\\^=");
        newRule(TokenType.AND_EQ, "&=");
        newRule(TokenType.OR_EQ, "\\|=");
        newRule(TokenType.DOT_DOT, "\\.\\.");
        newRule(TokenType.COLON_COLON, "::");
        newRule(TokenType.LT_LT, "<<");
        newRule(TokenType.GT_GT, ">>");
        newRule(TokenType.L_ARROW, "<-");

        newRule(TokenType.EQ, "=");
        newRule(TokenType.NOT, "!");
        newRule(TokenType.LT, "<");
        newRule(TokenType.GT, ">");
        newRule(TokenType.PLUS, "\\+");
        newRule(TokenType.MINUS, "-");
        newRule(TokenType.MUL, "\\*");
        newRule(TokenType.DIV, "/");
        newRule(TokenType.PERCENT, "%");
        newRule(TokenType.XOR, "\\^");
        newRule(TokenType.AND, "&");
        newRule(TokenType.OR, "\\|");
        newRule(TokenType.DOT, "\\.");
        newRule(TokenType.AT, "@");
        newRule(TokenType.QUESTION, "\\?");
        newRule(TokenType.UNDERSCORE, "_");

        newRule(TokenType.COMMA, ",");
        newRule(TokenType.SEMICOLON, ";");
        newRule(TokenType.COLON, ":");
        newRule(TokenType.HASH, "#");
        newRule(TokenType.DOLLAR, "\\$");
        newRule(TokenType.LBRACE, "\\{");
        newRule(TokenType.RBRACE, "\\}");
        newRule(TokenType.LBRACKET, "\\[");
        newRule(TokenType.RBRACKET, "\\]");
        newRule(TokenType.LPAREN, "\\(");
        newRule(TokenType.RPAREN, "\\)");

        newRule(TokenType.CHAR, "'(?:\\\\.|[^\\\\'])'");
        newRule(TokenType.IDENTIFIER, "[a-zA-Z][a-zA-Z0-9_]*");
        newRule(TokenType.INTEGER, "((0b[_01]*[01][_01]*)|(0o[_0-7]*[0-7][_0-7]*)|(0x[_0-9a-fA-F]*[0-9a-fA-F][_0-9a-fA-F]*)|([0-9][_0-9]*))(u32|i32|usize|isize)?");
        newRule(TokenType.STRING, "\"(?:\\\\.|[^\\\\\"])*\"");
        newRule(TokenType.RAW_STRING, "r(#?)\"(?s)(.*?)\"(#?)");

        keywords.put("as", TokenType.AS);
        keywords.put("break", TokenType.BREAK);
        keywords.put("const", TokenType.CONST);
        keywords.put("continue", TokenType.CONTINUE);
        keywords.put("crate", TokenType.CRATE);
        keywords.put("else", TokenType.ELSE);
        keywords.put("enum", TokenType.ENUM);
        keywords.put("false", TokenType.FALSE);
        keywords.put("fn", TokenType.FN);
        keywords.put("for", TokenType.FOR);
        keywords.put("if", TokenType.IF);
        keywords.put("impl", TokenType.IMPL);
        keywords.put("in", TokenType.IN);
        keywords.put("loop", TokenType.LOOP);
        keywords.put("let", TokenType.LET);
        keywords.put("match", TokenType.MATCH);
        keywords.put("mod", TokenType.MOD);
        keywords.put("move", TokenType.MOVE);
        keywords.put("mut", TokenType.MUT);
        keywords.put("ref", TokenType.REF);
        keywords.put("return", TokenType.RETURN);
        keywords.put("self", TokenType.SELF);
        keywords.put("Self", TokenType.UPPER_SELF);
        keywords.put("static", TokenType.STATIC);
        keywords.put("struct", TokenType.STRUCT);
        keywords.put("super", TokenType.SUPER);
        keywords.put("trait", TokenType.TRAIT);
        keywords.put("true", TokenType.TRUE);
        keywords.put("type", TokenType.TYPE);
        keywords.put("unsafe", TokenType.UNSAFE);
        keywords.put("use", TokenType.USE);
        keywords.put("where", TokenType.WHERE);
        keywords.put("while", TokenType.WHILE);
        keywords.put("dyn", TokenType.DYN);
        keywords.put("abstract", TokenType.ABSTRACT);
        keywords.put("become", TokenType.BECOME);
        keywords.put("box", TokenType.BOX);
        keywords.put("do", TokenType.DO);
        keywords.put("final", TokenType.FINAL);
        keywords.put("macro", TokenType.MACRO);
        keywords.put("override", TokenType.OVERRIDE);
        keywords.put("priv", TokenType.PRIV);
        keywords.put("typeof", TokenType.TYPEOF);
        keywords.put("unsized", TokenType.UNSIZED);
        keywords.put("virtual", TokenType.VIRTUAL);
        keywords.put("yield", TokenType.YIELD);
        keywords.put("try", TokenType.TRY);
        //keywords.put("i32", TokenType.I32);
        //keywords.put("u32", TokenType.U32);
        //keywords.put("isize", TokenType.ISIZE);
        //keywords.put("usize", TokenType.USIZE);
        //keywords.put("bool", TokenType.BOOL);
        //keywords.put("String", TokenType.STRINGTYPE);
        //keywords.put("str", TokenType.STRTYPE);
        //keywords.put("char",  TokenType.CHARTYPE);
    }

    void preprocess() {
        while(this.pos.index < this.input.length()) {
            char ch = this.input.charAt(this.pos.index);
            if(Character.isWhitespace(ch)) {
                this.next();
                continue;
            }
            if(ch == '/') {
                if(this.pos.index + 1 < this.input.length()) {
                    char nextCh = this.input.charAt(this.pos.index + 1);
                    if(nextCh == '/') {
                        skipSingleLineComment();
                        continue;
                    } else if (nextCh == '*') {
                        skipMultiLineComment();
                        continue;
                    }
                }
            }
            break;
        }
    }

    void skipSingleLineComment() {
        this.next(); this.next();
        while (this.pos.index < this.input.length() && this.input.charAt(this.pos.index) != '\n') {
            this.next();
        }
    }

    void skipMultiLineComment() {
        this.next();
        this.next();
        int depth = 1;
        while (this.pos.index < this.input.length() && depth > 0) {
            char ch1 = this.input.charAt(this.pos.index);
            char ch2 = (this.pos.index + 1 < this.input.length())
                    ? this.input.charAt(this.pos.index + 1)
                    : '\0';
            if(ch1 == '/' && ch2 == '*') {
                depth++;
                this.next();
                this.next();
            } else if(ch1 == '*' && ch2 == '/') {
                depth--;
                this.next();
                this.next();
            } else {
                this.next();
            }
        }
    }

    void skipLexeme(String lexeme) {
        for(int i = 0; i < lexeme.length(); i++) {
            this.next();
        }
    }

    void next() {
        if(this.pos.index < this.input.length()) {
            char ch = this.input.charAt(this.pos.index);
            if(ch == '\n') {
                this.pos.line++;
                this.pos.col = 1;
            } else {
                this.pos.col++;
            }
            this.pos.index++;
        }
    }

    public Token getNextToken() throws Exception {
        String remainingInput = this.input.substring(this.pos.index);

        Rule bestMatchRule = null;
        String bestMatchLexeme = null;

        for(Rule rule : this.rules) {
            Matcher matcher = rule.pattern.matcher(remainingInput);
            if (matcher.find()) {
                bestMatchRule = rule;
                bestMatchLexeme = matcher.group(0);
                break;
            }
        }

        if(bestMatchRule != null) {
            TokenType type = bestMatchRule.type;
            String lexeme = bestMatchLexeme;
            Position position = this.pos;
            this.skipLexeme(lexeme);

            if(type == TokenType.IDENTIFIER) {
                if(this.keywords.containsKey(lexeme)) {
                    type = this.keywords.get(lexeme);
                }
            }

            return new Token(type, lexeme, position);
        }
        throw new Exception("No matching token found");
    }

    public List<Token> tokenize() throws Exception {
        List<Token> tokens = new ArrayList<Token>();
        int cnt = 1;
        while(this.pos.index < this.input.length()) {
            this.preprocess();
            if(this.pos.index < this.input.length()) {
                Token tk = getNextToken();
                tk.id = cnt;
                tokens.add(tk);
                cnt++;
            }
        }
        return tokens;
    }
}