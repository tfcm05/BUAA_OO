import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        List<Ordinaryfunction> ordinaryfunctionList = ordinaryfunctionList(scanner);

        Recursionfunction recursionfunction = recursionfunction(scanner);

        String input = scanner.nextLine();
        input = input.replaceAll(" ", "").replaceAll("\t", "");

        if (recursionfunction != null) {
            input = recursionfunction.expandExpression(input);
        }
        if (!ordinaryfunctionList.isEmpty()) {
            input = expandOrdinaryFunctions(input,ordinaryfunctionList);
        }

        Lexer lexer = new Lexer(input);
        Parser parser = new Parser(lexer);
        try {
            Polynomial poly = parser.parseExpression();
            poly = poly.simplify();
            String result = poly.toString();
            System.out.println(result.isEmpty() ? "0" : result);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public static Recursionfunction recursionfunction(Scanner scanner) {
        int n = scanner.nextInt();
        scanner.nextLine();
        for (int i = 0; i < n; i++) {
            String f0Expr = null;
            String f1Expr = null;
            String fnExpr = null;
            List<String> params = new ArrayList<>();
            for (int j = 0; j < 3; j++) {
                String temp = scanner.nextLine();
                temp = temp.replaceAll(" ", "").replaceAll("\t", "");

                if (params.isEmpty()) {
                    int now = 5;
                    while (temp.charAt(now) != ')') {
                        if (temp.charAt(now) == 'x') {
                            params.add(String.valueOf('<'));
                        } else if (temp.charAt(now) == 'y') {
                            params.add(String.valueOf('>'));
                        }
                        now++;
                    }
                }

                int start = temp.indexOf('=') + 1;
                switch (temp.charAt(2)) {
                    case '0':
                        f0Expr = temp.substring(start);
                        break;
                    case '1':
                        f1Expr = temp.substring(start);
                        break;
                    case 'n':
                        fnExpr = temp.substring(start);
                        break;
                    default:
                        throw new RuntimeException("Unexpected String: " + temp);
                }
            }
            return new Recursionfunction(params, f0Expr, f1Expr, fnExpr);
        }
        return null;
    }

    public static List<Ordinaryfunction> ordinaryfunctionList(Scanner scanner) {
        int n = scanner.nextInt();
        scanner.nextLine();
        List<Ordinaryfunction> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String line = scanner.nextLine().replaceAll(" ", "").replaceAll("\t","");
            int eqPos = line.indexOf('=');
            String left = line.substring(0, eqPos);
            String expr = line.substring(eqPos + 1);

            // 解析函数名和参数
            int parenStart = left.indexOf('(');
            int parenEnd = left.indexOf(')');
            String name = left.substring(0, parenStart);

            String[] params = left.substring(parenStart + 1, parenEnd).split(",");
            List<String> paramList = new ArrayList<>();
            for (String p : params) {
                if (!p.isEmpty()) {
                    paramList.add(p);
                }
            }

            list.add(new Ordinaryfunction(name, paramList, expr));
        }
        return list;
    }

    public static String expandOrdinaryFunctions(String expr, List<Ordinaryfunction> functions) {
        String exprNow = expr;
        boolean changed;
        do {
            changed = false;
            int startG = exprNow.indexOf("g(");
            int startH = exprNow.indexOf("h(");
            int start = -1;
            String funcName;
            // 查找最近的函数调用
            if (startG != -1 && (startH == -1 || startG < startH)) {
                start = startG;
                funcName = "g";
            } else if (startH != -1) {
                start = startH;
                funcName = "h";
            } else {
                break;
            }
            // 获取函数定义
            Ordinaryfunction func = functions.stream()
                .filter(f -> f.getName().equals(funcName))
                .findFirst().orElse(null);
            if (func == null) {
                return exprNow;
            }
            // 解析参数
            int paramStart = start + funcName.length() + 1;
            int paramEnd = new Function().findClosingParen(exprNow, paramStart);
            if (paramEnd == -1) {
                return exprNow;
            }

            String argsStr = exprNow.substring(paramStart, paramEnd);
            List<String> args = new Function().splitArguments(argsStr);
            // 递归展开参数中的函数调用
            List<String> processedArgs = new ArrayList<>();
            for (String arg : args) {
                processedArgs.add(expandOrdinaryFunctions(arg, functions));
            }
            // 参数替换到函数表达式
            String substitutedExpr = func.getExpr();
            for (int i = 0; i < func.getParams().size(); i++) {
                String param = func.getParams().get(i).equals("x") ? "<" : ">";
                substitutedExpr = substitutedExpr.replace(param, "(" + processedArgs.get(i) + ")");
            }
            // 递归展开替换后的表达式中的嵌套调用
            substitutedExpr = expandOrdinaryFunctions(substitutedExpr, functions);
            // 替换原表达式中的函数调用
            exprNow = exprNow.substring(0, start) +
                "(" + substitutedExpr + ")" + exprNow.substring(paramEnd + 1);
            changed = true;
        } while (changed);

        return exprNow;
    }
}