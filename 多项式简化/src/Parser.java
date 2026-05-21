import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

public class Parser {
    private Lexer lexer;
    private Token token;

    public Parser(Lexer lexer) {
        this.lexer = lexer;
        this.token = lexer.nextToken();
    }

    private void eat(Token.Type type) {
        if (token.getType() == type) {
            token = lexer.nextToken();
        } else {
            throw new RuntimeException("Unexpected token: " + token.getType());
        }
    }

    public Polynomial parseExpression() {
        Polynomial result = new Polynomial();
        int sign = 1;
        if (token.getType() == Token.Type.PLUS || token.getType() == Token.Type.MINUS) {
            sign = token.getType() == Token.Type.MINUS ? -1 : 1;
            eat(token.getType());
        }
        Polynomial termPoly = parseTerm(sign);
        result = result.add(termPoly);
        while (token.getType() == Token.Type.PLUS || token.getType() == Token.Type.MINUS) {
            int opSign = token.getType() == Token.Type.MINUS ? -1 : 1;
            eat(token.getType());
            termPoly = parseTerm(opSign);
            result = result.add(termPoly);
        }
        return result;
    }

    private Polynomial parseTerm(int outerSign) {
        int innerSign = 1;
        if (token.getType() == Token.Type.PLUS || token.getType() == Token.Type.MINUS) {
            innerSign = token.getType() == Token.Type.MINUS ? -1 : 1;
            eat(token.getType());
        }
        int totalSign = outerSign * innerSign;
        Polynomial poly = parseFactor();
        while (token.getType() == Token.Type.MULTIPLY) {
            eat(Token.Type.MULTIPLY);
            Polynomial nextFactor = parseFactor();
            poly = poly.multiply(nextFactor);
        }

        Term term = new Term(BigInteger.valueOf(totalSign),0,null);
        Polynomial signPoly = new Polynomial();
        signPoly.addTerm(term);

        return poly.multiply(signPoly);
    }

    private Polynomial parseFactor() {
        //避免出现三个及以上+-号导致的错误
        BigInteger sign = BigInteger.valueOf(1);
        while (token.getType() == Token.Type.PLUS || token.getType() == Token.Type.MINUS) {
            if (token.getType() == Token.Type.PLUS) {
                eat(Token.Type.PLUS);
            } else if (token.getType() == Token.Type.MINUS) {
                sign = sign.multiply(BigInteger.valueOf(-1));
                eat(Token.Type.MINUS);
            }
        }
        Term tempTerm = new Term(sign,0,null);
        Polynomial polyTemp = new Polynomial();
        polyTemp.addTerm(tempTerm);

        Polynomial result;

        if (token.getType() == Token.Type.NUMBER) {
            BigInteger num = token.getValue();
            eat(Token.Type.NUMBER);

            Term term = new Term(num,0,null);
            Polynomial poly = new Polynomial();
            poly.addTerm(term);

            result = poly;
        } else if (token.getType() == Token.Type.X) {
            eat(Token.Type.X);
            int exponent = 1;
            if (token.getType() == Token.Type.POWER) {
                eat(Token.Type.POWER);
                exponent = parseExponent();
            }

            Term term = new Term(BigInteger.ONE,exponent,null);
            Polynomial poly = new Polynomial();
            poly.addTerm(term);

            result = poly;
        } else if (token.getType() == Token.Type.LEFT_PAREN) {
            eat(Token.Type.LEFT_PAREN);
            Polynomial exprPoly = parseExpression();
            eat(Token.Type.RIGHT_PAREN);
            int exponent = 1;
            if (token.getType() == Token.Type.POWER) {
                eat(Token.Type.POWER);
                exponent = parseExponent();
            }
            result = exprPoly.pow(exponent);
        } else if (token.getType() == Token.Type.SIN || token.getType() == Token.Type.COS) {
            result = parseTrigFunction();
        } else if (token.getType() == Token.Type.DER) {
            result = parseDerivative();
        } else {
            throw new RuntimeException("Unexpected factor: " + token.getType());
        }
        return result.multiply(polyTemp);
    }

    private int parseExponent() {
        if (token.getType() == Token.Type.PLUS) {
            eat(Token.Type.PLUS);
        }
        if (token.getType() == Token.Type.NUMBER) {
            BigInteger num = token.getValue();
            if (num.compareTo(BigInteger.ZERO) < 0) {
                throw new RuntimeException("Exponent cannot be negative");
            }
            int exponent = num.intValueExact();
            eat(Token.Type.NUMBER);
            return exponent;
        } else {
            throw new RuntimeException("Expected number for exponent");
        }
    }

    private Polynomial parseTrigFunction() {
        Token.Type funcType = token.getType();
        eat(funcType);
        eat(Token.Type.LEFT_PAREN);
        Polynomial argument;
        argument = parseExpression();
        eat(Token.Type.RIGHT_PAREN);

        int exponent = 1;
        if (token.getType() == Token.Type.POWER) {
            eat(Token.Type.POWER);
            exponent = parseExponent();
        }

        // 处理指数为 0 的情况
        if (exponent == 0) {
            Term term = new Term(BigInteger.ONE, 0, null);
            Polynomial poly = new Polynomial();
            poly.addTerm(term);
            return poly;
        }

        // 处理参数为 0 的情况
        if (argument.isZero()) {
            BigInteger value;
            if (funcType == Token.Type.SIN) {
                value = BigInteger.ZERO;
            } else { // COS
                value = BigInteger.ONE;
            }
            value = value.pow(exponent); // 应用幂次
            Term term = new Term(value, 0, null);
            Polynomial poly = new Polynomial();
            poly.addTerm(term);
            return poly;
        }

        List<Factor> factors = new ArrayList<>();
        factors.add(new Factor(
            funcType == Token.Type.SIN ? Factor.Type.SIN : Factor.Type.COS,
            argument,
            exponent
        ));

        Term term = new Term(BigInteger.ONE, 0, factors);
        Polynomial poly = new Polynomial();
        poly.addTerm(term);

        return poly;
    }

    private Polynomial parseDerivative() {
        eat(Token.Type.DER);
        eat(Token.Type.LEFT_PAREN);
        Polynomial poly = parseExpression();
        eat(Token.Type.RIGHT_PAREN);
        return poly.derivative();
    }
}