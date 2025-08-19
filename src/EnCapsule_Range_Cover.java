public class EnCapsule_Range_Cover {
    static class TreeNode {
        String code;
        TreeNode left;
        TreeNode right;

        TreeNode(String code) {
            this.code = code;
        }
    }

    public static TreeNode buildTree(String code, int depth, int maxDepth) {
        TreeNode node = new TreeNode(code);
        if (depth < maxDepth) {
            node.left = buildTree(code + "0", depth + 1, maxDepth);
            node.right = buildTree(code + "1", depth + 1, maxDepth);
        }
        return node;
    }

    public static List<TreeNode> cover(TreeNode root, int L, int R, int maxDepth) {
        int offset = 1 << maxDepth;       // leaf offset for heap indexing
        int x = L + offset;
        int y = R + offset;
        List<Integer> heapIndices = new ArrayList<>();

        while (x < y) {
            if (x % 2 == 1) {
                heapIndices.add(x);
                x++;
            }
            x /= 2;

            if (y % 2 == 0) {
                heapIndices.add(y);
                y--;
            }
            y /= 2;
        }
        if (x == y) heapIndices.add(x);

        List<String> codes = new ArrayList<>();
        for (int idx : heapIndices) {
            codes.add(heapIndexToCode(idx));
        }
        Collections.sort(codes);

        List<TreeNode> result = new ArrayList<>();
        for (String c : codes) {
            result.add(findNode(root, c));
        }
        return result;
    }

    private static String heapIndexToCode(int idx) {
        StringBuilder sb = new StringBuilder();
        while (idx > 1) {
            sb.append((idx % 2 == 0) ? '0' : '1');
            idx /= 2;
        }
        return sb.reverse().toString();
    }

    private static TreeNode findNode(TreeNode root, String code) {
        TreeNode cur = root;
        for (char b : code.toCharArray()) {
            if (cur == null) return null;
            cur = (b == '0') ? cur.left : cur.right;
        }
        return cur;
    }

    public static void main(String[] args) {
        for (int maxDepth = 4; maxDepth <= 15; maxDepth++) {
            int L = 3, R = (1 << (maxDepth - 1)) - 2;
            TreeNode root = buildTree("", 0, maxDepth);

            long startTime = System.nanoTime();
            List<TreeNode> coverNodes = cover(root, L, R, maxDepth);
            long endTime = System.nanoTime();
            double duration = (endTime - startTime) / 1_000_000_000.0;
            System.out.printf("\n----------------------------------------------------\n");
            System.out.printf("Cover Set for Temporal Policy [%d,%d] at Depth %d:%n", L, R, maxDepth);
            System.out.printf("Range Cover Computation Time: %.3f s%n", duration);
            for (TreeNode n : coverNodes) {
                System.out.println(n.code.replaceFirst("^.", ""));
            }
        }
    }
}
