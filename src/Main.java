import lexer.Lexer;
import lexer.Token;
import parser_semantics_ir.Parser;
import parser_semantics_ir.Semantics;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String filePath = "in.txt";
        String input = "";
        boolean flag = true;
        try {
            byte[] bytes = Files.readAllBytes(Paths.get(filePath));
            input = new String(bytes);
            System.out.println("---- 读取文件: " + filePath + " ----");
        } catch (IOException e) {
            System.err.println("读取文件时出错: " + e.getMessage());
            return;
        }
        List<Token> tokens = new ArrayList<>();
        try {
            Lexer lexer = new Lexer(input);
            tokens = lexer.tokenize();
            System.out.println("词法分析完成，生成 Token 数量: " + tokens.size());
            int i = 0;
            for(Token token : tokens) {
                i++;
                System.out.println(i);
                token.write();
            }
            Parser parser = new Parser(tokens);
            parser.Parse();
            System.out.println("语法分析");
            Semantics semantics = new Semantics(parser.items);
            flag = semantics.checkSemantics();
            System.out.println(flag);
        } catch (Exception e) {
            System.err.println(e.getMessage());
            e.printStackTrace();
            System.err.println("语义分析出现错误:");
            flag = false;
            //System.out.println(flag);
        }
    }
}