public class AttrKGen {
    static Pairing pairing;
    static Field<Element> G0, G1, GT, Zp;

    public static void main(String[] args) {
        pairing = PairingFactory.getPairing("d159.properties");
        G0 = pairing.getG1();
        G1 = pairing.getG2();
        GT = pairing.getGT();
        Zp = pairing.getZr();

        Element g1 = G0.newRandomElement().getImmutable();
        Element g3 = G0.newRandomElement().getImmutable();
        Element g2 = G1.newRandomElement().getImmutable();

        Element tau = Zp.newRandomElement().getImmutable();
        Element beta = Zp.newRandomElement().getImmutable();
        Element gamma = Zp.newRandomElement().getImmutable();

        SecureRandom random = new SecureRandom();
        Element tauDivBeta = tau.duplicate().div(beta).getImmutable();

        for (int j = 10; j <= 100; j += 10) {
            List<byte[]> omega = new ArrayList<>();
            for (int i = 0; i < j; i++) {
                byte[] wj = new byte[8];
                random.nextBytes(wj);
                omega.add(wj);
            }

            double totalTimeMs = 0.0;
            double totalSizeKB = 0.0;

            for (int num = 1; num <= 500; num++) {
                List<Element> ak1List = new ArrayList<>();
                long startTime = System.nanoTime();

                for (byte[] wj : omega) {
                    Element h = hashFromBytesToG0(wj);
                    Element ak1j = h.powZn(tauDivBeta).getImmutable();
                    ak1List.add(ak1j);
                }

                Element ak2 = g1.powZn(gamma.duplicate().negate()).mul(g3.powZn(tauDivBeta)).getImmutable();
                Element ak3 = g2.powZn(tauDivBeta).getImmutable();

                long endTime = System.nanoTime();
                double durationMs = (endTime - startTime) / 1_000_000.0;
                totalTimeMs += durationMs;

                double roundSizeKB = 0.0;
                for (Element ak1 : ak1List) {
                    roundSizeKB += ak1.toBytes().length / 1024.0;
                }
                roundSizeKB += ak2.toBytes().length / 1024.0;
                roundSizeKB += ak3.toBytes().length / 1024.0;
                totalSizeKB += roundSizeKB;
            }

            double avgTimeMs = totalTimeMs / 500.0;
            double avgSizeKB = totalSizeKB / 500.0;

            System.out.printf("Attribute Number = %d\n", j);
            System.out.printf("Average AttrKGen Computation Time: %.2f ms\n", avgTimeMs);
            System.out.printf("Average Total Size of Atk: %.3f KBytes\n", avgSizeKB);
            System.out.println("-------------------------------------------");
        }
    }
    public static Element hashFromBytesToG0(byte[] bytes) {
        return G0.newElement().setFromHash(bytes, 0, bytes.length).getImmutable();
    }
}
