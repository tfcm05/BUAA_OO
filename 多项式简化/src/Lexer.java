import java.math.BigInteger;

public class Lexer {
    private final String input;
    private int pos = 0;

    public Lexer(String input) {
        this.input = input.replaceAll("[ \t]", "");
    }

    public Token nextToken() {
        if (pos >= input.length()) {
            return new Token(Token.Type.END);
        }
        char c = input.charAt(pos);
        if (Character.isDigit(c) || c == '+' || c == '-') { // 处理数字（包括可能以+/-开头的数字）
            boolean isNegative = false;
            int start = pos;
            if (c == '+' || c == '-') { // 检查是否为一元运算符
                boolean isUnary = (pos == 0) ||
                    (input.charAt(pos - 1) == '(' ||
                    input.charAt(pos - 1) == '+' ||
                    input.charAt(pos - 1) == '-' ||
                    input.charAt(pos - 1) == '*' ||
                    input.charAt(pos - 1) == '^');
                if (!isUnary) { // 作为二元运算符处理
                    pos++;
                    return new Token(c == '+' ? Token.Type.PLUS : Token.Type.MINUS);
                }
                isNegative = (c == '-');
                pos++;
                if (pos >= input.length() || !Character.isDigit(input.charAt(pos))) {
                    return new Token(isNegative ? Token.Type.MINUS : Token.Type.PLUS);
                }
            }
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            String numStr = input.substring(start, pos);
            BigInteger value = new BigInteger(numStr);
            return new Token(Token.Type.NUMBER, value);
        }
        if (Character.isLetter(c)) { //处理字母
            int start = pos;
            while (pos < input.length() && Character.isLetter(input.charAt(pos))) {
                pos++;
            }
            String word = input.substring(start, pos);
            switch (word) {
                case "sin": return new Token(Token.Type.SIN);
                case "cos": return new Token(Token.Type.COS);
                case "x": return new Token(Token.Type.X);
                case "dx": return new Token(Token.Type.DER);
                default: throw new RuntimeException("Unknown keyword: " + word);
            }
        }
        switch (c) { // 处理其他字符
            case '*': pos++;
                return new Token(Token.Type.MULTIPLY);
            case '^': pos++;
                return new Token(Token.Type.POWER);
            case '(': pos++;
                return new Token(Token.Type.LEFT_PAREN);
            case ')': pos++;
                return new Token(Token.Type.RIGHT_PAREN);
            default: throw new RuntimeException("Unexpected character: " + c);
        }
    }
}