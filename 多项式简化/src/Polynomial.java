import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

public class Polynomial {
    private List<Term> terms = new ArrayList<>();

    //添加并合并同类项
    public void addTerm(Term newTerm) {
        Iterator<Term> iterator = terms.iterator();
        while (iterator.hasNext()) {
            Term term = iterator.next();
            if (term.isSameType(newTerm)) {
                term.addCoeff(newTerm.getCoeff());
                if (term.getCoeff().equals(BigInteger.ZERO)) {
                    iterator.remove();
                }
                return;
            }
        }
        terms.add(newTerm);
    }

    public Polynomial add(Polynomial other) {
        Polynomial result = new Polynomial();
        for (Term term : this.terms) {
            result.addTerm(term.copy());
        }
        for (Term term : other.terms) {
            result.addTerm(term.copy());
        }
        return result;
    }

    public Polynomial multiply(Polynomial other) {
        Polynomial result = new Polynomial();
        for (Term term1 : this.terms) {
            for (Term term2 : other.terms) {
                Term product = term1.multiply(term2);
                result.addTerm(product);
            }
        }
        return result;
    }

    public Polynomial pow(int exponent) {
        int expTemp = exponent;
        if (expTemp == 0) {
            Term term = new Term(BigInteger.ONE,0,null);
            Polynomial poly = new Polynomial();
            poly.addTerm(term);
            return poly;
        }
        Term term = new Term(BigInteger.ONE,0,null);
        Polynomial result = new Polynomial();
        result.addTerm(term);
        Polynomial base = this;
        while (expTemp > 0) {
            if ((expTemp & 1) != 0) {
                result = result.multiply(base);
            }
            base = base.multiply(base);
            expTemp >>= 1;
        }
        return result;
    }

    public boolean isZero() { //判断参数是否为0
        for (Term term : terms) {
            if (!term.getCoeff().equals(BigInteger.ZERO)) {
                return false;
            }
        }
        return true;
    }

    public Polynomial simplify() {
        Polynomial simplifiedPoly = new Polynomial();
        HashMap<Integer,List<Term>> sortedTerms;
        sortedTerms = classify(this.terms);
        Collection<List<Term>> values = sortedTerms.values();
        List<Term> combinedTerms = new ArrayList<>();
        for (List<Term> value : values) {
            List<Term> temp;
            //System.out.println("1:" +value.getFirst().getFactors().get(0).getExponent());
            while ((temp = isApplySquareSumAble(value)) != null) {
                Term addTerm = temp.get(0);
                Term delTerm1 = temp.get(1);
                Term delTerm2 = temp.get(2);
                value.remove(delTerm1);
                value.remove(delTerm2);
                value.add(addTerm);
            }
            //System.out.println("2:" +value.getFirst().getFactors().get(0).getExponent());
            combinedTerms.addAll(value);
        }
        for (Term term : combinedTerms) {
            Term simplifiedTerm = term.simplifyTrigFactorsMul();
            simplifiedTerm = simplifiedTerm.mergeFactors();
            simplifiedPoly.addTerm(simplifiedTerm);
        }
        return simplifiedPoly;
    }

    public HashMap<Integer,List<Term>> classify(List<Term> terms) {
        HashMap<Integer,List<Term>> result = new HashMap<>();
        for (Term term : terms) {
            int key = term.getVarExp();
            List<Term> temp = result.get(key);
            if (temp == null) {
                temp = new ArrayList<>();
            }
            temp.add(term);
            result.put(key,temp);
        }
        return result;
    }

    public List<Term> isApplySquareSumAble(List<Term> terms) {
        for (int i = 0; i < terms.size(); i++) {
            Term thisTerm = terms.get(i);
            for (int j = i + 1;j < terms.size(); j++) {
                Term otherTerm = terms.get(j);
                Term temp;
                if ((temp = thisTerm.combineTrigTerms(otherTerm)) != null) {
                    List<Term> result = new ArrayList<>();
                    result.add(temp);
                    result.add(thisTerm);
                    result.add(otherTerm);
                    return result;
                }
            }
        }
        return null;
    }

    public boolean needsParenthesis() {
        return this.terms.size() > 1 ||
               ((terms.get(0).getVarExp() > 0 || terms.size() == 1)
               && !terms.get(0).getCoeff().equals(BigInteger.valueOf(1))) ||
               (terms.get(0).getFactors().size() > 1);
    }

    @Override
    public String toString() {
        if (terms.isEmpty()) {
            return "0";
        }

        StringBuilder sb = new StringBuilder();
        boolean first = true;

        for (Term term : terms) {

            if (term.getCoeff().equals(BigInteger.ZERO)) {
                continue;
            }

            // 处理系数符号
            BigInteger coeff = term.getCoeff();
            String sign;
            sign = coeff.compareTo(BigInteger.ZERO) < 0 ? "-" : (first ? "" : "+");
            BigInteger absCoeff = coeff.abs();

            // 构建项字符串
            List<String> parts = new ArrayList<>();

            // 系数部分
            if (!absCoeff.equals(BigInteger.ONE) ||
                (term.getVarExp() == 0 && term.getFactors().isEmpty())) {
                parts.add(absCoeff.toString());
            }

            // x指数部分
            if (term.getVarExp() > 0) {
                parts.add(term.getVarExp() == 1 ? "x" : "x^" + term.getVarExp());
            }

            // 三角函数部分
            for (Factor factor : term.getFactors()) {
                String func = factor.getType() == Factor.Type.SIN ? "sin" : "cos";
                Polynomial argPoly = factor.getArgument();
                String arg = argPoly.needsParenthesis() ?
                    "(" + argPoly.toString() + ")" :
                    argPoly.toString();
                String exp = factor.getExponent() > 1 ? "^" + factor.getExponent() : "";
                parts.add(func + "(" + arg + ")" + exp);
            }

            // 拼接各部分
            String termStr = String.join("*", parts);
            if (termStr.isEmpty()) {
                termStr = "1";
            }

            sb.append(sign).append(termStr);
            first = false;
        }

        return sb.toString();
    }

    public Polynomial derivative() {
        Polynomial result = new Polynomial();
        for (Term term : terms) {
            result = result.add(term.derivative());
        }
        return result.simplify();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Polynomial that = (Polynomial) o;
        return new HashSet<>(this.terms).equals(new HashSet<>(that.terms));
    }

    @Override
    public int hashCode() {
        return new HashSet<>(terms).hashCode();
    }
}
