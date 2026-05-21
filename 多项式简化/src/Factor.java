import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Factor {
    public enum Type { SIN,COS }

    private Type type;
    private Polynomial argument;
    private int exponent;

    public Factor(Type type,Polynomial argument,int exponent) {
        this.type = type;
        this.argument = argument;
        this.exponent = exponent;
    }

    //深拷贝
    public Factor copy() {
        return new Factor(type,argument,exponent);
    }

    public Type getType() {
        return type;
    }

    public Polynomial getArgument() {
        return argument;
    }

    public int getExponent() {
        return exponent;
    }

    public void setExponent(int i) {
        this.exponent = i;
    }

    public Polynomial derivative() {
        if (exponent == 0) {
            return new Polynomial();
        }

        Polynomial argDerivative;
        argDerivative = argument.derivative();
        Factor.Type derivativeType;
        BigInteger factorCoeff = BigInteger.ONE;

        if (type == Type.SIN) {
            derivativeType = Type.COS;
        } else {
            derivativeType = Type.SIN;
            factorCoeff = BigInteger.valueOf(-1);
        }

        List<Factor> newFactors = new ArrayList<>();
        int newExponent = exponent - 1;
        if (newExponent > 0) {
            newFactors.add(new Factor(type, argument, newExponent));
        }
        newFactors.add(new Factor(derivativeType, argument, 1));

        BigInteger coeffValue = BigInteger.valueOf(exponent).multiply(factorCoeff);
        Term coeffTerm = new Term(coeffValue, 0, newFactors);
        Polynomial coeffPoly = new Polynomial();
        coeffPoly.addTerm(coeffTerm);

        return coeffPoly.multiply(argDerivative);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Factor factor = (Factor) o;
        return exponent == factor.exponent &&
                type == factor.type &&
                Objects.equals(argument, factor.argument);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, argument, exponent);
    }
}
