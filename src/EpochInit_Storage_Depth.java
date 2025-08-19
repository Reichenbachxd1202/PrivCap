public class EpochInit_Storage_Depth {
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

    public static Element hashFromStringToG0(String str) {
        return G0.newElement().setFromHash(str.getBytes(), 0, str.length()).getImmutable();
    }

    public static Element hashFromBytesToG0(byte[] bytes) {
        return G0.newElement().setFromHash(bytes, 0, bytes.length).getImmutable();
    }

    public static void main(String[] args) {
        pairing = PairingFactory.getPairing("d159.properties");
        G0 = pairing.getG1();
        G1 = pairing.getG2();
        GT = pairing.getGT();
        Zp = pairing.getZr();



        for (int depth = 3; depth <= 15; depth++) {
            nodeCodes.clear();

            Element g1 = G0.newRandomElement().getImmutable();
            Element g3 = G0.newRandomElement().getImmutable();
            Element g2 = G1.newRandomElement().getImmutable();
            Element alpha = Zp.newRandomElement().getImmutable();

            List<Element> thetas = new ArrayList<>();


            TreeNode root = buildTree("", 0, depth);
            int T = nodeCodes.size();

            for (int j = 0; j <= depth; j++) {
                thetas.add(G0.newRandomElement().getImmutable());
            }

            Element A = pairing.pairing(g1, g2).powZn(alpha).getImmutable();
            Element B = g1.powZn(alpha).getImmutable();



            double treeStorage = 0.0;
            for (String codeStr : nodeCodes) {
                treeStorage += codeStr.length();
            }

            double thetaStorage = 0.0;
            for (Element theta : thetas) {
                thetaStorage += theta.toBytes().length;
            }

            double epkStorage = g1.toBytes().length + g2.toBytes().length + g3.toBytes().length + pairing.pairing(g1, g2).powZn(alpha).toBytes().length + treeStorage + thetaStorage;
            double eskStorage = g1.powZn(alpha).toBytes().length;

            System.out.printf("Depth: %d\nepk Storage: %2f KBytes\nesk Storage: %2f KBytes\n",
                    depth, epkStorage / 1024.0, eskStorage / 1024.0);

            System.out.printf("-------------------------------------------\n");
        }
    }
}
