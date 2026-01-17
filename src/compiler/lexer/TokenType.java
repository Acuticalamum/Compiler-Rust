package lexer;

public enum TokenType {
    // keywords.
    AS("as"),
    BREAK("break"),
    CONST("const"),
    CONTINUE("continue"),
    CRATE("crate"),
    ELSE("else"),
    ENUM("enum"),
    FALSE("false"),
    FN("fn"),
    FOR("for"),
    IF("if"),
    IMPL("impl"),
    IN("in"),
    LOOP("loop"),
    LET("let"),
    MATCH("match"),
    MOD("mod"),
    MOVE("move"),
    MUT("mut"),
    REF("ref"),
    RETURN("return"),
    SELF("self"),
    UPPER_SELF("Self"),
    STATIC("static"),
    STRUCT("struct"),
    SUPER("super"),
    TRAIT("trait"),
    TRUE("true"),
    TYPE("type"),
    UNSAFE("unsafe"),
    USE("use"),
    WHERE("where"),
    WHILE("while"),
    DYN("dyn"),
    ABSTRACT("abstract"),
    BECOME("become"),
    BOX("box"),
    DO("do"),
    FINAL("final"),
    MACRO("macro"),
    OVERRIDE("override"),
    PRIV("priv"),
    TYPEOF("typeof"),
    UNSIZED("unsized"),
    VIRTUAL("virtual"),
    YIELD("yield"),
    TRY("try"),
    I32("i32"),
    U32("U32"),
    ISIZE("isize"),
    USIZE("usize"),
    BOOL("bool"),
    STRINGTYPE("String"),
    STRTYPE("str"),
    CHARTYPE("char"),



    //operators.
    EQ("="),
    EQ_EQ("=="),
    NOT("!"),
    NEQ("!="),
    LT("<"),
    LEQ("<="),
    GT(">"),
    GEQ(">="),
    AND_AND("&&"),
    OR_OR("||"),
    LT_LT("<<"),
    LT_LEQ("<<="),
    GT_GT(">>"),
    GT_GEQ(">>="),
    PLUS("+"),
    PLUS_EQ("+="),
    MINUS("-"),
    MINUS_EQ("-="),
    MUL("*"),
    MUL_EQ("*="),
    DIV("/"),
    DIV_EQ("/="),
    PERCENT("%"),
    MOD_EQ("%="),
    AND("&"),
    AND_EQ("&="),
    OR("|"),
    OR_EQ("|="),
    XOR("^"),
    XOR_EQ("^="),
    DOT("."),
    DOT_DOT(".."),
    DOT_DOT_DOT("..."),
    DOT_DOT_EQ("..="),
    COLON_COLON("::"),
    L_ARROW("<-"),
    R_ARROW("->"),
    FAT_ARROW("=>"),
    AT("@"),
    QUESTION("?"),
    UNDERSCORE("_"),

    COMMA(","),
    SEMICOLON(";"),
    COLON(":"),
    HASH("#"),
    DOLLAR("$"),
    LBRACE("{"),
    RBRACE("}"),
    LBRACKET("["),
    RBRACKET("]"),
    LPAREN("("),
    RPAREN(")"),

    //Identifier and literals.
    IDENTIFIER(""),
    INTEGER(""),
    FLOAT(""),
    CHAR(""),
    STRING(""),
    RAW_STRING(""),

    EMPTY("");

    private final String literal;

    TokenType(String literal) {
        this.literal = literal;
    }

    public String getLiteral() {
        return literal;
    }

    public boolean isKeyword() {
        return this.ordinal() <= TRY.ordinal();
    }

    public boolean isOperator() {
        return this.ordinal() >= EQ.ordinal() && this.ordinal() <= QUESTION.ordinal();
    }
}