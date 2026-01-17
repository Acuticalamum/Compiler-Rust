import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import lexer.*;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        StringBuilder program = new StringBuilder();
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine();
            program.append(line).append("\n");
        }
        scanner.close();
        System.out.println("---- 输入的程序内容 ----");
        System.out.println(program.toString());
        String input = program.toString();
        List<Token> tokens = new ArrayList<Token>();
        try {
            Lexer lexer = new Lexer(input);
            tokens = lexer.tokenize();
        } catch (Exception e) {
            System.err.println("词法分析出现错误");
            throw new RuntimeException(e);
        }

    }
}