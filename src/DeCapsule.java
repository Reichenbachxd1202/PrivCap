public class DeCapsule {
    public static void main(String[] args) {
        Pairing pairing = PairingFactory.getPairing("d159.properties");

        Field<Element> G0 = pairing.getG1();
        Field<Element> G1 = pairing.getG2();
        Field<Element> GT = pairing.getGT();
        Field<Element> Zp = pairing.getZr();

        Element C0 = GT.newRandomElement().getImmutable();
        Element TC1 = GT.newRandomElement().getImmutable();
        Element TC2 = GT.newRandomElement().getImmutable();
        Element beta = Zp.newRandomElement().getImmutable();

        int iterations = 3000;

        for (int attr = 10; attr <= 100; attr = attr + 10) {
            double totalTime_pow = 0;
            double totalTime_mul = 0;
            Element TC2pr = null;
            Element M = null;

            for (int i = 0; i < iterations; i++) {
                double start = System.nanoTime();
                TC2pr = TC2.powZn(beta).getImmutable();
                double end = System.nanoTime();
                totalTime_pow += (end - start);
            }

            for (int i = 0; i < iterations; i++) {
                double start = System.nanoTime();
                M = C0.duplicate()
                        .mul(TC1)
                        .mul(TC2pr)
                        .getImmutable();
                double end = System.nanoTime();
                totalTime_mul += (end - start);
            }

            double avgTime = (totalTime_pow + totalTime_mul) / iterations / 1_000_000.0;
            int totalBytes = M.toBytes().length;

            System.out.printf("[attr = %d] DeCapsule Time: %.3f ms, Storage of M: %d Bytes\n",
                    attr, avgTime, totalBytes);
        }
    }
}
