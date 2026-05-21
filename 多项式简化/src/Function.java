import java.util.ArrayList;
import java.util.List;

public class Function {

    public String replaceExpr(String expr) {
        return expr.replace('x','<').replace('y','>');
    }

    // 分割带嵌套括号的参数列表（核心方法）
    public List<String> splitArguments(String s) {
        List<String> args = new ArrayList<>();
        int depth = 0;        // 括号嵌套层数计数器
        StringBuilder current = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '(') {
                depth++;
            }
            else if (c == ')') {
                depth--;
            }

            // 遇到逗号且不在嵌套中时分割参数
            if (depth == 0 && c == ',') {
                args.add(current.toString().trim());
                current.setLength(0);  // 重置字符串构造器
            } else {
                current.append(c);
            }
        }
        // 添加最后一个参数
        if (current.length() > 0) {
            args.add(current.toString().trim());
        }
        return args;
    }

    // 查找匹配的闭合括号位置（辅助方法）
    public int findClosingParen(String s, int start) {
        int depth = 0;
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') {
                depth++;
            }
            else if (c == ')') {
                depth--;
                if (depth == -1) {
                    return i;  // 找到匹配的闭合位置
                }
            }
            //System.out.println(c);
        }
        return -1;  // 未找到闭合括号
    }
}
