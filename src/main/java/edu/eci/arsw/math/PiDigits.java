package edu.eci.arsw.math;

///  <summary>
///  An implementation of the Bailey-Borwein-Plouffe formula for calculating hexadecimal
///  digits of pi.
///  https://en.wikipedia.org/wiki/Bailey%E2%80%93Borwein%E2%80%93Plouffe_formula
///  *** Translated from C# code: https://github.com/mmoroney/DigitsOfPi ***
///  </summary>
public class PiDigits {

    private static int DigitsPerSum = 8;
    private static double Epsilon = 1e-17;

    
    /**
     * Returns a range of hexadecimal digits of pi (secuencial, un solo hilo).
     * @param start The starting location of the range.
     * @param count The number of digits to return
     * @return An array containing the hexadecimal digits.
     */
    public static byte[] getDigits(int start, int count) {
        if (start < 0) {
            throw new RuntimeException("Invalid Interval");
        }

        if (count < 0) {
            throw new RuntimeException("Invalid Interval");
        }

        byte[] digits = new byte[count];
        double sum = 0;

        for (int i = 0; i < count; i++) {
            if (i % DigitsPerSum == 0) {
                sum = 4 * sum(1, start)
                        - 2 * sum(4, start)
                        - sum(5, start)
                        - sum(6, start);

                start += DigitsPerSum;
            }

            sum = 16 * (sum - Math.floor(sum));
            digits[i] = (byte) sum;
        }

        return digits;
    }

    /**
     * Returns a range of hexadecimal digits of pi, repartiendo el trabajo
     * entre N hilos. Espera (join) a que todos terminen y combina sus
     * resultados en orden.
     * @param start The starting location of the range.
     * @param count The number of digits to return
     * @param threads Numero de hilos (N) entre los que se paraleliza.
     * @return An array containing the hexadecimal digits.
     */
    public static byte[] getDigits(int start, int count, int threads) {
        if (start < 0 || count < 0) {
            throw new RuntimeException("Invalid Interval");
        }
        if (threads <= 0) {
            throw new IllegalArgumentException("El numero de hilos debe ser mayor que cero");
        }

        CalculateThread[] workers = createWorkers(start, count, threads);
        for (CalculateThread worker : workers) {
            worker.start();
        }
        joinAll(workers);
        return combine(workers, count);
    }

    /**
     * Divide el rango en segmentos contiguos. El tamano de cada segmento es
     * multiplo de DigitsPerSum para que cada hilo evalue la serie BBP en las
     * mismas posiciones que la version secuencial (mismos digitos exactos).
     */
    static CalculateThread[] createWorkers(int start, int count, int threads) {
        int blocks = (count + DigitsPerSum - 1) / DigitsPerSum;
        int activeThreads = Math.max(1, Math.min(threads, blocks));
        CalculateThread[] workers = new CalculateThread[activeThreads];

        int baseBlocks = blocks / activeThreads;
        int extraBlocks = blocks % activeThreads;
        int offset = 0;
        for (int t = 0; t < activeThreads; t++) {
            int myBlocks = baseBlocks + (t < extraBlocks ? 1 : 0);
            int myCount = Math.min(myBlocks * DigitsPerSum, count - offset);
            workers[t] = new CalculateThread(start + offset, myCount);
            offset += myCount;
        }
        return workers;
    }

    static void joinAll(CalculateThread[] workers) {
        for (CalculateThread worker : workers) {
            try {
                worker.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Calculo interrumpido", e);
            }
        }
    }

    static byte[] combine(CalculateThread[] workers, int count) {
        byte[] digits = new byte[count];
        int offset = 0;
        for (CalculateThread worker : workers) {
            System.arraycopy(worker.getDigits(), 0, digits, offset, worker.getCount());
            offset += worker.getCount();
        }
        return digits;
    }

    /// <summary>
    /// Returns the sum of 16^(n - k)/(8 * k + m) from 0 to k.
    /// </summary>
    /// <param name="m"></param>
    /// <param name="n"></param>
    /// <returns></returns>
    private static double sum(int m, int n) {
        double sum = 0;
        int d = m;
        int power = n;

        while (true) {
            double term;

            if (power > 0) {
                term = (double) hexExponentModulo(power, d) / d;
            } else {
                term = Math.pow(16, power) / d;
                if (term < Epsilon) {
                    break;
                }
            }

            sum += term;
            power--;
            d += 8;
        }

        return sum;
    }

    /// <summary>
    /// Return 16^p mod m.
    /// </summary>
    /// <param name="p"></param>
    /// <param name="m"></param>
    /// <returns></returns>
    private static int hexExponentModulo(int p, int m) {
        int power = 1;
        while (power * 2 <= p) {
            power *= 2;
        }

        int result = 1;

        while (power > 0) {
            if (p >= power) {
                result *= 16;
                result %= m;
                p -= power;
            }

            power /= 2;

            if (power > 0) {
                result *= result;
                result %= m;
            }
        }

        return result;
    }

}
