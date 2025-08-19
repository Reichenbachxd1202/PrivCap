public class EpochKGen {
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

        SecureRandom random = new SecureRandom();

        for (int d = 3; d <= 20; d++) {
            System.out.println("====== Depth d = " + d + " ======");

            double totalFtkTime = 0.0;
            double totalCtkTime = 0.0;
            double totalLokTime = 0.0;

            double totalFtkSize = 0.0;
            double totalCtkSize = 0.0;
            double totalLokSize = 0.0;

            for (int num = 0; num < 500; num++) {
                List<Element> theta = new ArrayList<>();
                for (int i = 0; i <= d; i++) {
                    theta.add(G0.newRandomElement().getImmutable());
                }

                Element alpha = Zp.newRandomElement().getImmutable();
                Element beta = Zp.newRandomElement().getImmutable();
                Element gamma = Zp.newRandomElement().getImmutable();

                int[] bitString = new int[d + 1];
                for (int i = 1; i <= d; i++) {
                    bitString[i] = random.nextBoolean() ? 1 : 0;
                }

                long startFtk = System.nanoTime();

                Element alphaDivBeta = alpha.duplicate().div(beta).getImmutable();
                Element gammaDivBeta = gamma.duplicate().div(beta).getImmutable();

                Element fk0 = g1.powZn(alphaDivBeta).getImmutable();
                List<Element> fk1List = new ArrayList<>();
                for (int i = 1; i <= d; i++) {
                    Element prod = theta.get(0).duplicate();
                    for (int k = 1; k <= i; k++) {
                        if (bitString[k] == 1) {
                            prod = prod.mul(theta.get(k));
                        }
                    }
                    Element fk1 = fk0.mul(prod).getImmutable();
                    fk1List.add(fk1);
                }
                Element fk2 = g2.powZn(gammaDivBeta).getImmutable();
                Element fk3 = g1.powZn(gamma).getImmutable();

                long endFtk = System.nanoTime();
                totalFtkTime += (endFtk - startFtk) / 1_000_000.0;

                long startCtk = System.nanoTime();

                List<Element> ck1List = new ArrayList<>();
                for (int i = 1; i <= d; i++) {
                    Element prod = theta.get(0).duplicate();
                    for (int k = 1; k <= i; k++) {
                        if (bitString[k] == 1) {
                            prod = prod.mul(theta.get(k));
                        }
                    }
                    Element ck1 = prod.powZn(gamma).getImmutable();
                    ck1List.add(ck1);
                }
                Element ck2 = g2.powZn(gamma).getImmutable();

                long endCtk = System.nanoTime();
                totalCtkTime += (endCtk - startCtk) / 1_000_000.0;

                long startLok = System.nanoTime();
                Element Lok = beta.duplicate().getImmutable();
                long endLok = System.nanoTime();
                totalLokTime += (endLok - startLok) / 1_000_000.0;

                double sizeFtk = 0.0;
                for (Element fk1 : fk1List) {
                    sizeFtk += fk1.toBytes().length;
                }
                sizeFtk += fk2.toBytes().length;
                sizeFtk += fk3.toBytes().length;

                double sizeCtk = 0.0;
                for (Element ck1 : ck1List) {
                    sizeCtk += ck1.toBytes().length;
                }
                sizeCtk += ck2.toBytes().length;

                double sizeLok = Lok.toBytes().length;

                totalFtkSize += sizeFtk;
                totalCtkSize += sizeCtk;
                totalLokSize += sizeLok;
            }

            double avgFtkTime = totalFtkTime / 500.0;
            double avgCtkTime = totalCtkTime / 500.0;
            double avgLokTime = totalLokTime / 500.0;
            double avgTotalTime = avgFtkTime + avgCtkTime + avgLokTime;

            double avgFtkSize = totalFtkSize / 500.0;
            double avgCtkSize = totalCtkSize / 500.0;
            double avgLokSize = totalLokSize / 500.0;
            double avgTotalSize = (avgFtkSize + avgCtkSize + avgLokSize) / 1024.0;

            System.out.printf("Average Ftk Time: %.5f ms\n", avgFtkTime);
            System.out.printf("Average Ctk Time: %.5f ms\n", avgCtkTime);
            System.out.printf("Average Lok Time: %.5f ms\n", avgLokTime);
            System.out.printf("Total Time: %.5f ms\n", avgTotalTime);

            System.out.printf("Average Ftk Size: %.5f Bytes\n", avgFtkSize);
            System.out.printf("Average Ctk Size: %.5f Bytes\n", avgCtkSize);
            System.out.printf("Average Lok Size: %.5f Bytes\n", avgLokSize);
            System.out.printf("Total Storage: %.5f KB\n", avgTotalSize);
            System.out.println("---------------------------------------------");
        }
    }
}
