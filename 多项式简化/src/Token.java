import java.math.BigInteger;

public class Token {
    public enum Type {
        PLUS, MINUS, MULTIPLY, POWER, LEFT_PAREN, RIGHT_PAREN, X, NUMBER, SIN, COS, DER, END
    }

    private Type type;
    private BigInteger value;

    public Token(Type type) {
        this.type = type;
        this.value = null;
    }

    public Token(Type type, BigInteger value) {
        this.type = type;
        this.value = value;
    }

    public Type getType() {
        return type;
    }

    public BigInteger getValue() {
        return value;
    }
}