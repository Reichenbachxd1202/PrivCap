public class TokUpdt_Time_Specific_Layer {
    static Pairing pairing;
    static Field<Element> G0, G1, GT, Zp;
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
        int offset = 1 << maxDepth;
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

        pairing = PairingFactory.getPairing("d159.properties");
        G0 = pairing.getG1();
        G1 = pairing.getG2();
        GT = pairing.getGT();
        Zp = pairing.getZr();

        Element g1 = G0.newRandomElement().getImmutable();
        Element nu = Zp.newRandomElement().getImmutable();



        for (int maxDepth = 5; maxDepth <= 15; maxDepth++) {

            List<Element> thetas = new ArrayList<>();
            for (int j = 0; j <= maxDepth; j++) {
                thetas.add(G0.newRandomElement().getImmutable());
            }

            // int L1 = 1, R1 = (int) Math.pow(2, maxDepth - 1) - 2;
            // int L2 = 3, R2 = (int) Math.pow(2, maxDepth - 2) - 2;

            // int L1 = 3, R1 = (int) Math.pow(2, maxDepth - 2) - 2;
            // int L2 = (int) Math.pow(2, maxDepth - 2), R2 = (int) Math.pow(2, maxDepth - 1) - 2;

            int L1 = (int) Math.pow(2, maxDepth - 2), R1 = (int) Math.pow(2, maxDepth - 1) - 2;
            int L2 = 1, R2 = (int) Math.pow(2, maxDepth - 1) - 2;

            TreeNode root = buildTree("", 0, maxDepth);

            long startTime1 = System.nanoTime();
            List<TreeNode> coverNodes1 = cover(root, L1, R1, maxDepth);
            long endTime1 = System.nanoTime();
            double duration1 = (endTime1 - startTime1) / 1_000_000.0;
            System.out.printf("\n----------------------------------------------------\n");
            System.out.printf("Cover Set for [L1, R1] Temporal Policy [%d,%d] at Depth %d:%n", L1, R1, maxDepth);
            for (TreeNode n : coverNodes1) {
                System.out.println(n.code.replaceFirst("^.", ""));
            }

            long startTime2 = System.nanoTime();
            List<TreeNode> coverNodes2 = cover(root, L2, R2, maxDepth);
            long endTime2 = System.nanoTime();
            double duration2 = (endTime2 - startTime2) / 1_000_000.0;
            System.out.printf("Cover Set for [L2, R2] Temporal Policy [%d,%d] at Depth %d:%n", L2, R2, maxDepth);
            for (TreeNode n : coverNodes2) {
                System.out.println(n.code.replaceFirst("^.", ""));
            }


            List<String> type3L2Codes = new ArrayList<>();
            List<String> type1L2Codes = new ArrayList<>();
            List<String> type2L2Codes = new ArrayList<>(coverNodes2.size());


            double tk1Storage = 0.0;
            double tk2Storage = 0.0;

            long startTime3 = System.nanoTime();

            for (TreeNode n2 : coverNodes2) {
                type2L2Codes.add(n2.code.replaceFirst("^.", ""));
            }

            for (TreeNode n1 : coverNodes1) {
                String code1 = n1.code.replaceFirst("^.", "");
                for (TreeNode n2 : coverNodes2) {
                    String code2 = n2.code.replaceFirst("^.", "");
                    if (code1.equals(code2)) { // Type 3
                        System.out.println("Type 3:");
                        System.out.println("L1-R1 CoverNode: " + code1);
                        System.out.println("L2-R2 CoverNode: " + code2);
                        if (!type3L2Codes.contains(code2)) type3L2Codes.add(code2);
                    } else if (code2.startsWith(code1)) { // Type 1
                        System.out.println("Type 1:");
                        System.out.println("L1-R1 CoverNode: " + code1);
                        System.out.println("L2-R2 CoverNode: " + code2);
                        if (!type1L2Codes.contains(code2)) type1L2Codes.add(code2);


                        String suffix = code2.substring(code1.length());
                        Element prod = G0.newOneElement();

                        long startTime4 = System.nanoTime();
                        for (int pos = 0; pos < suffix.length(); pos++) {
                            int bit = (suffix.charAt(pos) == '1') ? 1 : 0;
                            int idx = code1.length() + pos + 1;
                            prod = prod.mul(thetas.get(idx).powZn(Zp.newElement(bit)));
                        }
                        Element tk1 = prod.powZn(nu).getImmutable();
                        long endTime4 = System.nanoTime();
                        double duration4 = (endTime4 - startTime4) / 1_000_000.0;
                        System.out.printf("TokUpdt Type 1: %.3f s%n", duration4 / 1000.0);


                        int size = tk1.toBytes().length;
                        tk1Storage += size;
                        System.out.println("tk1 (Type1) = " + tk1);
                        System.out.println("tk1 storage = " + size + " Bytes");
                    }
                }
            }

            System.out.println("Type 2 [L2,R2] Codes and tk2:");
            for (String code2 : type2L2Codes) {
                if (!type3L2Codes.contains(code2) && !type1L2Codes.contains(code2)) {
                    System.out.println("Code2 = " + code2);

                    long startTime5 = System.nanoTime();
                    Element prod = g1.duplicate().mul(thetas.get(0));
                    for (int pos = 0; pos < code2.length(); pos++) {
                        int bit = (code2.charAt(pos) == '1') ? 1 : 0;
                        prod = prod.mul(thetas.get(pos + 1).powZn(Zp.newElement(bit)));
                    }
                    Element tk2 = prod.powZn(nu).getImmutable();
                    long endTime5 = System.nanoTime();
                    double duration5 = (endTime5 - startTime5) / 1_000_000.0;
                    System.out.printf("TokUpdt Type 2: %.3f s%n", duration5 / 1000.0);


                    int size = tk2.toBytes().length;
                    tk2Storage += size;
                    System.out.println("tk2 (Type2) = " + tk2);
                    System.out.println("tk2 storage = " + size + " Bytes");
                }
            }

            long endTime3 = System.nanoTime();
            double duration3 = (endTime3 - startTime3) / 1_000_000.0;
            System.out.printf("TokUpdt Time Specific Layer: %.3f s%n", (duration1 + duration2 + duration3) / 1000.0);
            System.out.printf("Total tk1 storage: %.3f KBytes%n", tk1Storage / 1024.0);
            System.out.printf("Total tk2 storage: %.3f KBytes%n", tk2Storage / 1024.0);
        }
    }
}
