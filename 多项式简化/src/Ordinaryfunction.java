import java.util.List;

public class Ordinaryfunction extends Function {
    private String name;      // 函数名
    private List<String> params; // 形参列表
    private String expr;      // 函数表达式

    public Ordinaryfunction(String name, List<String> params, String expr) {
        this.name = name;
        this.params = params;
        this.expr = replaceExpr(expr);
    }

    public String getName() { return name; }

    public List<String> getParams() { return params; }

    public String getExpr() { return expr; }
}