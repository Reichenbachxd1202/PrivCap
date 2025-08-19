public class EnCapsule {
    // ===== TreeNode and Range Cover Methods =====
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

        for (int maxDepth = 3; maxDepth <= 15; maxDepth++) {
            TreeNode root = buildTree("", 0, maxDepth);
            int L = 1;
            int R = (1 << (maxDepth - 1)) - 2;

            System.out.printf("\n==== maxDepth = %d, L = %d, R = %d ====\n", maxDepth, L, R);
            coverNodes = cover(root, L, R, maxDepth);

            System.out.println("Cover Codes:");
            for (TreeNode n : coverNodes) {
                System.out.println(n.code.replaceFirst("^.", ""));
            }

            theta = new ArrayList<>();
            for (int i = 0; i <= maxDepth; i++) {
                theta.add(G0.newRandomElement().getImmutable());
            }

            for (int x = 10; x <= 100; x += 10) {
                System.out.printf("\nRunning EnCapsule for x = %d at depth %d\n", x, maxDepth);
                runEnCapsule(x);
            }
        }
    }

    public static void runEnCapsule(int x) throws Exception {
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
        for (int i = 0; i < x; i++)
            random.nextBytes(rho[i]);

        Element[] C2 = new Element[x];
        Element[] C3 = new Element[x];
        List<Element> C4 = new ArrayList<>();

        long startTime = System.nanoTime();

        Element C0 = Msg.duplicate().mul(A.powZn(nu)).getImmutable();
        Element C1 = g2.powZn(nu).getImmutable();

        for (int i = 0; i < x; i++) {
            C2[i] = g2.powZn(chi[i]).getImmutable();
            Element h = hashFromBytesToG1(rho[i]);
            Element hInvChi = h.powZn(chi[i].duplicate().negate()).getImmutable();
            C3[i] = g3.powZn(vec_eta[i]).mul(hInvChi).getImmutable();
        }

        Element CTheta = g1.duplicate().mul(theta.get(0)).powZn(nu).getImmutable();

        for (TreeNode n : coverNodes) {
            String tau = n.code.replaceFirst("^.", "");
            for (int t = 1; t <= tau.length(); t++) {
                Element ct = CTheta.duplicate();
                for (int i = 0; i < t; i++) {
                    if (tau.charAt(i) == '1') {
                        ct.mul(theta.get(i + 1));
                    }
                }
                C4.add(ct.getImmutable());
            }
        }

        long endTime = System.nanoTime();
        double duration = (endTime - startTime) / 1_000_000_000.0;
        System.out.printf("EnCapsule Computation Time: %.3f s%n", duration);

        double totalSize = 0.0;

        double c0Size = C0.toBytes().length;
        System.out.printf("C0 Storage: %.3f KBytes%n", c0Size / 1024.0);
        totalSize += c0Size;

        double c1Size = C1.toBytes().length;
        System.out.printf("C1 Storage: %.3f KBytes%n", c1Size / 1024.0);
        totalSize += c1Size;

        double c2TotalSize = 0.0;
        for (int i = 0; i < x; i++) {
            int c2Size = C2[i].toBytes().length;
            c2TotalSize += c2Size;
        }
        System.out.printf("Total C2 Storage: %.3f KBytes%n", c2TotalSize / 1024.0);
        totalSize += c2TotalSize;

        double c3TotalSize = 0.0;
        for (int i = 0; i < x; i++) {
            int c3Size = C3[i].toBytes().length;
            c3TotalSize += c3Size;
        }
        System.out.printf("Total C3 Storage: %.3f KBytes%n", c3TotalSize / 1024.0);
        totalSize += c3TotalSize;

        double c4TotalSize = 0.0;
        for (int i = 0; i < C4.size(); i++) {
            int c4Size = C4.get(i).toBytes().length;
            c4TotalSize += c4Size;
        }
        System.out.printf("Total C4 Storage: %.3f KBytes%n", c4TotalSize / 1024.0);
        totalSize += c4TotalSize;

        double totalKB = totalSize / 1024.0;
        System.out.printf("Total Storage Overhead: %.3f KB%n", totalKB);
        System.out.printf("-----------------------------------------------");
    }

    public static Element hashFromBytesToG1(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(bytes);
        return G0.newElement().setFromHash(hash, 0, hash.length).getImmutable();
    }
}