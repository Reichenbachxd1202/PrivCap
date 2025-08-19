
public class TokUpdt_Access_Control_Layer {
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
    static Field G0;
    static Field G1;
    static Field GT;
    static Field Zp;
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

        int maxDepth = 5;
        TreeNode root = buildTree("", 0, maxDepth);
        int L = 1;
        int R = (1 << (maxDepth - 1)) - 2;

        coverNodes = cover(root, L, R, maxDepth);

        System.out.println("Cover Codes:");

        for (TreeNode n : coverNodes) {
            System.out.println(n.code.replaceFirst("^.", ""));
        }

        theta = new ArrayList<>();
        for (int i = 0; i <= maxDepth; i++) {
            theta.add(G0.newRandomElement().getImmutable());
        }

        int x = 100;
        for (int xp = 10; xp <= x; xp += 10) {
            System.out.printf("\nRunning EnCapsule for xp = %d\n", xp);
            runEnCapsule(x, xp);
        }
    }

    public static void runEnCapsule(int x, int xp) throws Exception {
        int y = 50;
        int yp = 50;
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

        Element[][] Mp = new Element[xp][yp];
        for (int i = 0; i < xp; i++)
            for (int j = 0; j < yp; j++)
                Mp[i][j] = Zp.newRandomElement().getImmutable();

        Element[] vec_Sp = new Element[yp];
        vec_Sp[0] = Zp.newRandomElement().getImmutable();
        for (int i = 1; i < yp; i++)
            vec_Sp[i] = Zp.newRandomElement().getImmutable();

        Element[] vec_tdeta = new Element[xp];
        for (int i = 0; i < xp; i++) {
            vec_tdeta[i] = Zp.newZeroElement();
            for (int j = 0; j < yp; j++) {
                vec_tdeta[i].add(Mp[i][j].duplicate().mul(vec_Sp[j]));
            }
            vec_tdeta[i] = vec_tdeta[i].getImmutable();
        }

        Element[] tdchi = new Element[xp];
        byte[][] tdrho = new byte[xp][8];
        Element[] tdmu = new Element[xp];
        for (int i = 0; i < xp; i++) {
            tdchi[i] = Zp.newRandomElement().getImmutable();
            random.nextBytes(tdrho[i]);
            tdmu[i] = Zp.newRandomElement().getImmutable();
        }

        double totalTok1Time = 0.0;
        Element[] tk1 = new Element[xp];
        Element[] tk2 = new Element[xp];
        for (int rep = 0; rep < 500; rep++) {
            long start = System.nanoTime();
            for (int i = 0; i < xp; i++) {
                tk1[i] = g2.powZn(tdchi[i]).getImmutable();
                Element h = hashFromBytesToG1(tdrho[i]);
                Element hInv = h.powZn(tdchi[i].duplicate().negate());
                tk2[i] = g3.powZn(vec_tdeta[i]).mul(hInv).getImmutable();
            }
            long end = System.nanoTime();
            totalTok1Time += (end - start);
        }
        double avgTok1Time = totalTok1Time / 500 / 1_000_000.0;
        System.out.printf("Avg Token1 Generation Time: %.3f ms\n", avgTok1Time);

        double tok1Storage = 0.0;
        for (int i = 0; i < xp; i++) {
            tok1Storage += tk1[i].toBytes().length;
            tok1Storage += tk2[i].toBytes().length;
        }

        System.out.printf("Token1 Storage Overhead: %.3f KBytes\n", tok1Storage / 1024.0);

        double totalTok2Time = 0.0;
        Element[] tk3 = new Element[xp];
        Element[] tk4 = new Element[xp];
        for (int rep = 0; rep < 500; rep++) {
            long start = System.nanoTime();
            for (int i = 0; i < xp; i++) {
                tk3[i] = vec_tdeta[i].duplicate().sub(tdmu[i].duplicate().mul(vec_tdeta[i])).getImmutable();
                Element exp = tdmu[i].duplicate().mul(tdchi[i]).sub(tdchi[i]);
                Element h = hashFromBytesToG1(tdrho[i]);
                tk4[i] = h.powZn(exp).getImmutable();
            }
            long end = System.nanoTime();
            totalTok2Time += (end - start);
        }
        double avgTok2Time = totalTok2Time / 500 / 1_000_000.0;
        System.out.printf("Avg Token2 Generation Time: %.3f ms\n", avgTok2Time);
        double tok2Storage = 0.0;
        for (int i = 0; i < xp; i++) {
            tok2Storage += tk3[i].toBytes().length;
            tok2Storage += tk4[i].toBytes().length;
            tok2Storage += tdmu[i].toBytes().length;
        }

        System.out.printf("Token2 Storage Overhead: %.3f KBytes\n", tok2Storage / 1024.0);


        double totalTok3Time = 0.0;
        Element[] tk5 = new Element[xp];
        Element[] tk6 = new Element[xp];
        Element[] tk7 = new Element[xp];
        for (int rep = 0; rep < 500; rep++) {
            long start = System.nanoTime();
            for (int i = 0; i < xp; i++) {
                tk5[i] = tdchi[i].duplicate().sub(tdmu[i].duplicate().mul(tdchi[i])).getImmutable();
                tk6[i] = vec_tdeta[i].duplicate().sub(tdmu[i].duplicate().mul(vec_tdeta[i])).getImmutable();
                Element exp = tdmu[i].duplicate().mul(tdchi[i]).sub(tdchi[i]);
                Element h = hashFromBytesToG1(tdrho[i]);
                tk7[i] = h.powZn(exp).getImmutable();
            }
            long end = System.nanoTime();
            totalTok3Time += (end - start);
        }
        double avgTok3Time = totalTok3Time / 500 / 1_000_000.0;
        System.out.printf("Avg Token3 Generation Time: %.3f ms\n", avgTok3Time);

        double tok3Storage = 0.0;
        for (int i = 0; i < xp; i++) {
            tok3Storage += tk5[i].toBytes().length;
            tok3Storage += tk6[i].toBytes().length;
            tok3Storage += tk7[i].toBytes().length;
            tok3Storage += tdmu[i].toBytes().length;
        }

        System.out.printf("Token3 Storage Overhead: %.3f KBytes\n", tok3Storage / 1024.0);

    }

    public static Element hashFromBytesToG1(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(bytes);
        return G0.newElement().setFromHash(hash, 0, hash.length).getImmutable();
    }
}

