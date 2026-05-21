import java.util.HashMap;
import java.util.Map;

public class UnionFind {
    private final Map<Integer, Integer> parent = new HashMap<>();
    private final Map<Integer, Integer> rank = new HashMap<>();

    public void addPerson(int id) {
        parent.put(id, id);
        rank.put(id, 1);
    }

    public Map<Integer, Integer> getParent() {
        return parent;
    }

    public Map<Integer, Integer> getRank() {
        return rank;
    }

    public int find(int id) {
        // 迭代实现路径压缩
        int root = id;
        while (parent.get(root) != root) {
            root = parent.get(root); // 先找到根节点
        }
        // 第二次遍历，压缩路径
        int temp = id;
        while (temp != root) {
            int next = parent.get(temp);
            parent.put(temp, root);
            temp = next;
        }
        return root;
    }

    public void union(int id1, int id2) {
        int root1 = find(id1);
        int root2 = find(id2);
        if (root1 != root2) {
            // 按秩合并
            if (rank.get(root1) > rank.get(root2)) {
                parent.put(root2, root1);
            } else if (rank.get(root1) < rank.get(root2)) {
                parent.put(root1, root2);
            } else {
                parent.put(root1, root2);
                rank.put(root2, rank.get(root2) + 1);
            }
        }
    }

    public boolean isConnect(int id1, int id2) {
        return find(id1) == find(id2);
    }
}