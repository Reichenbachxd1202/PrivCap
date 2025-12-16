public class EnCapsule {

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

    static Pairing pairing;
    static Field<Element> G0, G1, GT, Zp;
    static Element g1, g2, g3;
    static List<Element> theta;
    static List<TreeNode> coverNodes;

    public static void main(String[] args) throws Exception {

        pairing = PairingFactory.getPairing("d159.properties");
        G0 = pairing.getG1();
        G1 = pairing.getG2();
        GT = pairing.getGT();
        Zp = pairing.getZr();

        g1 = G0.newRandomElement().getImmutable();
        g2 = G1.newRandomElement().getImmutable();
        g3 = G0.newRandomElement().getImmutable();

        int ITER = 15;

        for (int maxDepth = 3; maxDepth <= 15; maxDepth++) {
            TreeNode root = buildTree("", 0, maxDepth);
            int L = 1;
            int R = (1 << (maxDepth - 1)) - 2;

            System.out.printf("\n==== maxDepth = %d, L = %d, R = %d ====\n", maxDepth, L, R);
            coverNodes = cover(root, L, R, maxDepth);

            /*System.out.println("Cover Codes:");
            for (TreeNode n : coverNodes) {
                if (n.code.length() > maxDepth) continue;
                System.out.println(n.code.replaceFirst("^.", ""));
            }*/

            theta = new ArrayList<>();
            for (int i = 0; i <= maxDepth; i++) {
                theta.add(G0.newRandomElement().getImmutable());
            }

            for (int x = 10; x <= 100; x += 10) {

                System.out.printf("\nRunning EnCapsule for x = %d at depth %d\n", x, maxDepth);

                double totalTime = 0;
                double totalC0 = 0, totalC1 = 0, totalC2 = 0, totalC3 = 0, totalC4 = 0, totalOverall = 0;

                for (int iter = 0; iter < ITER; iter++) {

                    double[] res = runEnCapsule(x);

                    totalTime += res[0];
                    totalC0 += res[1];
                    totalC1 += res[2];
                    totalC2 += res[3];
                    totalC3 += res[4];
                    totalC4 += res[5];
                    totalOverall += res[6];
                }

                System.out.printf("Average Computation Time: %.3f ms\n", totalTime / ITER);
                /*System.out.printf("Average C0 Storage: %.3f KB\n", totalC0 / ITER);
                System.out.printf("Average C1 Storage: %.3f KB\n", totalC1 / ITER);
                System.out.printf("Average C2 Storage: %.3f KB\n", totalC2 / ITER);
                System.out.printf("Average C3 Storage: %.3f KB\n", totalC3 / ITER);
                System.out.printf("Average C4 Storage: %.3f KB\n", totalC4 / ITER);*/
                System.out.printf("Average Total Storage: %.3f KB\n", totalOverall / ITER);

                System.out.println("-------------------------------------------------");
            }
        }
    }


    public static double[] runEnCapsule(int x) throws Exception {
        int y = 50;
        Random random = new SecureRandom();

        Element Msg = GT.newRandomElement().getImmutable();
        Element alpha = Zp.newRandomElement().getImmutable();
        Element A = pairing.pairing(g1, g2).powZn(alpha).getImmutable();

        Element[][] M = new Element[x][y];
        for (int i = 0; i < x; i++)
            for (int j = 0; j < y; j++)
                M[i][j] = Zp.newRandomElement().getImmutable();

        Element nu = Zp.newRandomElement().getImmutable();
        Element[] vec_S = new Element[y];
        vec_S[0] = nu;
        for (int i = 1; i < y; i++)
            vec_S[i] = Zp.newRandomElement().getImmutable();

        Element[] vec_eta = new Element[x];
        for (int i = 0; i < x; i++) {
            vec_eta[i] = Zp.newZeroElement();
            for (int j = 0; j < y; j++)
                vec_eta[i].add(M[i][j].duplicate().mul(vec_S[j]));
            vec_eta[i] = vec_eta[i].getImmutable();
        }

        Element[] chi = new Element[x];
        for (int i = 0; i < x; i++)
            chi[i] = Zp.newRandomElement().getImmutable();

        byte[][] rho = new byte[x][8];
        random.nextBytes(rho[0]);
        for (int i = 0; i < x; i++)
            random.nextBytes(rho[i]);

        Element[] C2 = new Element[x];
        Element[] C3 = new Element[x];
        List<Element> C4 = new ArrayList<>();

        long startTime = System.nanoTime();

        Element C0 = Msg.mul(A.powZn(nu)).getImmutable();
        Element C1 = g2.powZn(nu).getImmutable();

        for (int i = 0; i < x; i++) {
            C2[i] = g2.powZn(chi[i]).getImmutable();
            Element h = hashFromBytesToG1(rho[i]);
            C3[i] = g3.powZn(vec_eta[i]).mul(h.powZn(chi[i].duplicate().negate())).getImmutable();
        }

        Element CTheta = (g1.mul(theta.get(0))).powZn(nu).getImmutable();

        for (TreeNode n : coverNodes) {
            String tau = n.code.replaceFirst("^.", "");

            Element ct = CTheta.duplicate();
            for (int t = 0; t < tau.length(); t++) {
                if (tau.charAt(t) == '1') {
                    ct = ct.mul((theta.get(t + 1)).powZn(nu));
                }
            }
            C4.add(ct.getImmutable());
        }

        long endTime = System.nanoTime();
        double duration = (endTime - startTime) / 1_000_000.0;

        double c0Size = C0.toBytes().length / 1024.0;
        double c1Size = C1.toBytes().length / 1024.0;

        double c2Size = 0;
        for (int i = 0; i < x; i++)
            c2Size += C2[i].toBytes().length;
        c2Size /= 1024.0;

        double c3Size = 0;
        for (int i = 0; i < x; i++)
            c3Size += C3[i].toBytes().length;
        c3Size /= 1024.0;

        double c4Size = 0;
        for (Element e : C4)
            c4Size += e.toBytes().length;
        c4Size /= 1024.0;

        double totalKB = c0Size + c1Size + c2Size + c3Size + c4Size;

        return new double[]{
                duration,   // 0 computation time
                c0Size,     // 1
                c1Size,     // 2
                c2Size,     // 3
                c3Size,     // 4
                c4Size,     // 5
                totalKB     // 6
        };
    }

    public static Element hashFromBytesToG1(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(bytes);
        return G0.newElement().setFromHash(hash, 0, hash.length).getImmutable();
    }
}
