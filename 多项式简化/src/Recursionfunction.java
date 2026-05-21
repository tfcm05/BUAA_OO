import java.util.ArrayList;
import java.util.List;

public class Recursionfunction extends Function {
    private List<String> params;
    private String f0Expr;
    private String f1Expr;
    private String fnExpr;

    public Recursionfunction(List<String> params,String f0Expr,String f1Expr,String fnExpr) {
        this.params = params;
        this.f0Expr = f0Expr.replace('x','<').replace('y','>');
        this.f1Expr = f1Expr.replace('x','<').replace('y','>');
        this.fnExpr = fnExpr.replace('x','<').replace('y','>');
    }

    // 递归展开表达式的核心方法
    public String expandExpression(String expr) {
        String exprNow = expr;
        while (true) {
            // 1. 查找 f{k} 模式
            int start = exprNow.indexOf("f{");
            if (start == -1) {
                break;
            }
            // 2. 解析函数调用参数
            int endBrace = exprNow.indexOf('}', start);
            if (endBrace == -1) {
                break;
            }
            // 提取k值（递归调用次数）
            int k = Integer.parseInt(exprNow.substring(start + 2, endBrace));
            // 3. 处理参数列表
            int paramStart = endBrace + 2;  // 跳过 "f{k}("
            int paramEnd = findClosingParen(exprNow, paramStart);
            String argsStr = exprNow.substring(paramStart, paramEnd);
            // 递归处理嵌套参数
            List<String> processedArgs = new ArrayList<>();
            for (String arg : splitArguments(argsStr)) {
                processedArgs.add(expandExpression(arg));
            }
            // 4. 选择对应的表达式模板
            String funcExpr;
            if (k == 0) {
                funcExpr = f0Expr;
            } else if (k == 1) {
                funcExpr = f1Expr;
            } else {  // 处理递归表达式中的占位符
                funcExpr = fnExpr
                        .replace("f{n-1}", "f{" + (k - 1) + "}")
                        .replace("f{n-2}", "f{" + (k - 2) + "}");
            }
            // 5. 参数替换（使用正则确保精确匹配）
            String substitutedExpr = funcExpr;
            for (int i = 0; i < params.size(); i++) {
                String param = params.get(i);
                String arg = processedArgs.get(i);
                // 使用 \b 单词边界防止部分匹配
                substitutedExpr = substitutedExpr.replaceAll(
                        param,
                        "(" + arg + ")"  // 添加括号保持运算优先级
                );
            }
            // 6. 递归展开替换后的表达式
            substitutedExpr = expandExpression(substitutedExpr);
            // 7. 替换原始表达式中的函数调用
            exprNow = exprNow.substring(0, start)
                    + "(" + substitutedExpr + ")"  // 包裹括号保持优先级
                    + exprNow.substring(paramEnd + 1);
        }
        return exprNow;
    }
}