import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Term {
    private BigInteger coeff;  //系数
    private int varExp;  //x的指数
    private List<Factor> factors;

    public Term(BigInteger coeff,int varExp,List<Factor> factors) {
        this.coeff = coeff;
        this.varExp = varExp;
        if (factors != null) {
            this.factors = factors;
        } else {
            this.factors = new ArrayList<Factor>();
        }
    }

    //判断是否为同类项（用于合并）
    public boolean isSameType(Term other) {
        return varExp == other.varExp &&
        new HashSet<>(factors).equals(new HashSet<>(other.factors));
    }

    //深拷贝
    public Term copy() {
        return new Term(coeff,varExp,new ArrayList<>(factors));
    }

    //获取
    public BigInteger getCoeff() {
        return coeff;
    }

    public int getVarExp() {
        return varExp;
    }

    public List<Factor> getFactors() {
        return factors;
    }

    //系数加法
    public void addCoeff(BigInteger newCoeff) {
        this.coeff = this.coeff.add(newCoeff);
    }

    //乘法
    public Term multiply(Term other) {
        // 合并系数
        BigInteger newCoeff = this.coeff.multiply(other.coeff);

        // 合并x指数
        int newXExp = this.varExp + other.varExp;

        // 合并三角函数
        List<Factor> newFactors = new ArrayList<>();
        newFactors.addAll(this.factors);
        newFactors.addAll(other.factors);
        Term newTerm = new Term(newCoeff, newXExp, newFactors);
        newTerm = newTerm.mergeFactors();

        return newTerm;
    }

    public Term mergeFactors() {
        // 合并因子列表（合并相同类型和参数的因子）
        List<Factor> mergedFactors = new ArrayList<>();

        class Temp {
            private Factor.Type type;
            private Polynomial argument;

            public Temp(Factor.Type type,Polynomial argument) {
                this.type = type;
                this.argument = argument;
            }

            public Factor.Type getType() {
                return type;
            }

            public Polynomial getArgument() {
                return argument;
            }

            @Override
            public boolean equals(Object o) {
                if (this == o) {
                    return true;
                }
                if (o == null || getClass() != o.getClass()) {
                    return false;
                }
                Temp temp = (Temp) o;
                return type == temp.type &&
                        Objects.equals(argument, temp.argument);
            }

            @Override
            public int hashCode() {
                return Objects.hash(type, argument);
            }
        }

        // 创建临时映射表：用于合并相同因子
        Map<Temp, Integer> tempMap = new HashMap<>();
        for (Factor f : this.factors) {
            Temp temp = new Temp(f.getType(),f.getArgument());
            if (f.getExponent() != 0) {
                tempMap.merge(temp, f.getExponent(), Integer::sum);
            }
        }
        // 将映射表转换为因子列表
        for (Map.Entry<Temp, Integer> entry : tempMap.entrySet()) {
            Temp original = entry.getKey();
            mergedFactors.add(new Factor(
                original.getType(),
                original.getArgument(),
                entry.getValue()  // 合并后的指数
            ));
        }

        return new Term(coeff,varExp,mergedFactors);
    }

    //化简相乘三角函数
    public Term simplifyTrigFactorsMul() {
        Factor[] temp;
        while ((temp = isApplyDoubleAngleAble()) != null) {
            Factor f1;
            f1 = temp[0];
            Factor f2;
            f2 = temp[1];
            coeff = coeff.divide(BigInteger.valueOf(2));
            factors.add(applyDoubleAngle(f1.getArgument()));
            f1.setExponent(f1.getExponent() - 1);
            f2.setExponent(f2.getExponent() - 1);
            if (f1.getExponent() == 0) {
                factors.remove(f1);
            }
            if (f2.getExponent() == 0) {
                factors.remove(f2);
            }
        }
        return this;
    }

    private boolean isSinCosPairMul(Factor f1, Factor f2) {
        // 验证是否为 sin/cos 对且参数相同
        return ((f1.getType() == Factor.Type.SIN && f2.getType() == Factor.Type.COS) ||
                (f1.getType() == Factor.Type.COS && f2.getType() == Factor.Type.SIN)) &&
                f1.getArgument().equals(f2.getArgument()) &&
                f1.getExponent() >= 1 && f2.getExponent() >= 1;
    }

    //判断能否应用倍角公式
    public Factor[] isApplyDoubleAngleAble() {
        // 遍历所有三角因子对
        for (int i = 0; i < factors.size(); i++) {
            Factor f1 = factors.get(i);
            for (int j = i + 1; j < factors.size(); j++) {
                Factor f2 = factors.get(j);
                if (isSinCosPairMul(f1,f2) &&
                    this.coeff.mod(BigInteger.valueOf(2)).equals(BigInteger.ZERO)) {
                    return new Factor[]{f1,f2};
                }
            }
        }
        return null;
    }

    //应用倍角公式
    private Factor applyDoubleAngle(Polynomial arg) {

        Polynomial doubledArg = arg;
        Term termTemp = new Term(BigInteger.valueOf(2), 0, null);
        Polynomial polyTemp = new Polynomial();
        polyTemp.addTerm(termTemp);

        doubledArg = doubledArg.multiply(polyTemp);

        return new Factor(Factor.Type.SIN,doubledArg,1);
    }

    //尝试合并两项
    public Term combineTrigTerms(Term other) {
        List<List<Factor>> temp;
        if ((temp = isApplySquareSumAble(other)) != null) {
            List<Factor> sharedFactors = temp.get(0);
            List<Factor> diffThis = temp.get(1);
            List<Factor> diffOther = temp.get(2);
            // 判断是否为 sin^2 和 cos^2 的组合
            Factor factorThis = diffThis.isEmpty() ? null : diffThis.get(0);
            Factor factorOther = diffOther.isEmpty() ? null : diffOther.get(0);
            boolean isSinCosPairAdd = isSinCosPairAdd(factorThis, factorOther);
            boolean isNumTriPairAdd = isNumTriPairAdd(factorThis,factorOther);

            if (isSinCosPairAdd) {
                if (this.coeff.equals(other.coeff)) {
                    return new Term(coeff, varExp, sharedFactors);
                } else if (this.coeff.equals(other.coeff.multiply(BigInteger.valueOf(-1)))) {
                    Term tempTerm = new Term(BigInteger.valueOf(2),0,null);
                    Polynomial tempPoly = new Polynomial();
                    tempPoly.addTerm(tempTerm);
                    tempPoly = tempPoly.multiply(factorThis.getArgument());
                    Factor factorNew = new Factor(Factor.Type.COS,tempPoly,1);
                    if (factorThis.getType() == Factor.Type.COS) {
                        sharedFactors.add(factorNew);
                        return new Term(this.coeff, varExp, sharedFactors);
                    } else {
                        sharedFactors.add(factorNew);
                        return new Term(other.coeff, varExp, sharedFactors);
                    }
                }
            }
            if (isNumTriPairAdd) {
                if (this.coeff.equals(other.coeff.multiply(BigInteger.valueOf(-1)))) {
                    if (factorThis == null) {
                        Factor factorNew;
                        if (factorOther.getType() == Factor.Type.SIN) {
                            factorNew = new Factor(Factor.Type.COS,factorOther.getArgument(),2);
                        } else {
                            factorNew = new Factor(Factor.Type.SIN,factorOther.getArgument(),2);
                        }
                        sharedFactors.add(factorNew);
                        return new Term(this.coeff,varExp,sharedFactors);
                    } else {
                        Factor factorNew;
                        if (factorThis.getType() == Factor.Type.SIN) {
                            factorNew = new Factor(Factor.Type.COS,factorThis.getArgument(),2);
                        } else {
                            factorNew = new Factor(Factor.Type.SIN,factorThis.getArgument(),2);
                        }
                        sharedFactors.add(factorNew);
                        return new Term(other.coeff,varExp,sharedFactors);
                    }
                }
            }
        }
        return null;
    }

    //判断能否使用平方和等式
    public List<List<Factor>> isApplySquareSumAble(Term other) {
        List<Factor> sharedFactors = new ArrayList<>();// 提取公共因子后的差异项
        List<Factor> diffThis = factorsCopy(this.factors);
        List<Factor> diffOther = factorsCopy(other.factors);
        //System.out.println("1 "+this.getFactors().getFirst().getExponent());
        // 提取公共因子
        for (Factor f1 : diffThis) {
            for (Factor f2 : diffOther) {
                if (isBaseSame(f1, f2)) {
                    int minExp = Math.min(f1.getExponent(), f2.getExponent());
                    sharedFactors.add(new Factor(f1.getType(), f1.getArgument(), minExp));
                    f1.setExponent(f1.getExponent() - minExp);
                    f2.setExponent(f2.getExponent() - minExp);
                    break;
                }
            }
        }
        diffThis = clear(diffThis);
        diffOther = clear(diffOther);

        if (diffThis.size() > 1 || diffOther.size() > 1) { // 判断差异项是否符合条件（最多各剩一个因子）
            return null;
        }

        List<List<Factor>> result = new ArrayList<>();
        result.add(sharedFactors);
        result.add(diffThis);
        result.add(diffOther);
        return result;
    }

    //判断是否为sin^2与cos^2的形式
    public boolean isSinCosPairAdd(Factor factor1,Factor factor2) {
        if (factor1 == null || factor2 == null) {
            return false;
        }
        return ((factor1.getType() == Factor.Type.SIN && factor2.getType() == Factor.Type.COS) ||
                (factor1.getType() == Factor.Type.COS && factor2.getType() == Factor.Type.SIN)) &&
                factor1.getArgument().equals(factor2.getArgument()) &&
                factor1.getExponent() == 2 && factor2.getExponent() == 2;
    }

    //判断是否为1-sin^2/cos^2的形式
    public boolean isNumTriPairAdd(Factor factor1,Factor factor2) {
        if (factor1 == null && factor2 != null) {
            return factor2.getExponent() == 2;
        } else if (factor1 != null && factor2 == null) {
            return factor1.getExponent() == 2;
        } else {
            return false;
        }
    }

    //判断基是否相同
    public boolean isBaseSame(Factor factor1,Factor factor2) {
        return factor1.getType() == factor2.getType() &&
                factor1.getArgument().equals(factor2.getArgument()) &&
                factor1.getExponent() != 0 && factor2.getExponent() != 0;
    }

    //去除指数为0的项
    public List<Factor> clear(List<Factor> temp) {
        List<Factor> result = new ArrayList<>();
        for (Factor factor : temp) {
            if (factor.getExponent() != 0) {
                result.add(factor);
            }
        }
        return result;
    }

    //factors的深拷贝
    public List<Factor> factorsCopy(List<Factor> temp) {
        List<Factor> result = new ArrayList<>();
        for (Factor factor : temp) {
            result.add(factor.copy());
        }
        return result;
    }

    public Polynomial derivative() {
        Polynomial result = new Polynomial();

        // 对x部分求导
        if (varExp > 0) {
            BigInteger newCoeff = coeff.multiply(BigInteger.valueOf(varExp));
            int newVarExp = varExp - 1;
            List<Factor> copiedFactors = factorsCopy(factors);
            Term varDerivTerm = new Term(newCoeff, newVarExp, copiedFactors);
            result.addTerm(varDerivTerm);
        }

        // 对factors部分求导
        for (int i = 0; i < factors.size(); i++) {
            Factor factor = factors.get(i);
            List<Factor> otherFactors = new ArrayList<>();
            for (int j = 0; j < factors.size(); j++) {
                if (j != i) {
                    Factor original = factors.get(j);
                    otherFactors.add(new Factor(original.getType(),
                        original.getArgument(), original.getExponent()));
                }
            }

            Polynomial factorDeriv = factor.derivative();
            Term baseTerm = new Term(coeff, varExp, otherFactors);
            Polynomial termPoly = new Polynomial();
            termPoly.addTerm(baseTerm);
            termPoly = termPoly.multiply(factorDeriv);
            result = result.add(termPoly);
        }

        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Term term = (Term) o;
        return varExp == term.varExp &&
                Objects.equals(coeff, term.coeff) &&
                Objects.equals(factors, term.factors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(coeff, varExp, factors);
    }
}
