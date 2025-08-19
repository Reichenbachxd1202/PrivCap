public class EpochInit_Time_Universe {
    static Pairing pairing;
    static Field<Element> G0, G1, GT, Zp;

    static class TreeNode {
        String code;
        TreeNode left, right;

        TreeNode(String code) {
            this.code = code;
        }
    }

    static List<String> nodeCodes = new ArrayList<>();

    public static TreeNode buildTree(String code, int depth, int maxDepth) {
        TreeNode node = new TreeNode(code);
        if (depth < maxDepth) {
            node.left = buildTree(code + "0", depth + 1, maxDepth);
            node.right = buildTree(code + "1", depth + 1, maxDepth);
        }
        if (depth == maxDepth) nodeCodes.add(code);
        return node;
    }

    public static void main(String[] args) {
        pairing = PairingFactory.getPairing("g149.properties");
        G0 = pairing.getG1();
        G1 = pairing.getG2();
        GT = pairing.getGT();
        Zp = pairing.getZr();

        Element g1 = G0.newRandomElement().getImmutable();
        Element g3 = G0.newRandomElement().getImmutable();
        Element g2 = G1.newRandomElement().getImmutable();
        Element alpha = Zp.newRandomElement().getImmutable();

        int depth = 10;

        for (int uni = 10; uni <= 100; uni = uni + 10) {
            double totalDuration = 0.0;

            for (int num = 0; num < 500; num++) {
                nodeCodes.clear();

                long startTime = System.nanoTime();

                TreeNode root = buildTree("", 0, depth);
                int T = nodeCodes.size();

                List<Element> thetas = new ArrayList<>();
                for (int j = 0; j <= depth; j++) {
                    thetas.add(G0.newRandomElement().getImmutable());
                }

                Element A = pairing.pairing(g1, g2).powZn(alpha).getImmutable();
                Element B = g1.powZn(alpha).getImmutable();

                long endTime = System.nanoTime();
                totalDuration += (endTime - startTime) / 1_000_000.0;
            }

            double averageDuration = totalDuration / 500.0;

            System.out.printf("Depth: %d, Universe Size: %d\nEpochInit Computation Time: %.3f ms\n", depth, uni, averageDuration);
            System.out.println("-------------------------------------------");
        }
    }
}
