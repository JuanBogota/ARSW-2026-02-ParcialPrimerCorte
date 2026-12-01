package edu.eci.arsw.math;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

///  <summary>
///  An implementation of the Bailey-Borwein-Plouffe formula for calculating hexadecimal
///  digits of pi.
///  https://en.wikipedia.org/wiki/Bailey%E2%80%93Borwein%E2%80%93Plouffe_formula
///  *** Translated from C# code: https://github.com/mmoroney/DigitsOfPi ***
///  </summary>
public class PiDigits {

    /** Digitos que produce cada evaluacion de la serie BBP. */
    static final int DIGITS_PER_SUM = 8;
    private static int DigitsPerSum = DIGITS_PER_SUM;
    private static double Epsilon = 1e-17;

    /** Cada cuanto se detienen los hilos para reportar su progreso. */
    public static final long PAUSE_INTERVAL_MILLIS = 5000;

    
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
     * entre N hilos. Cada 5 segundos los hilos se detienen, se imprime cuantos
     * digitos ha procesado cada uno y se espera a que el usuario presione
     * Enter para continuar. Al final espera (join) a que todos terminen y
     * combina sus resultados en orden.
     * @param start The starting location of the range.
     * @param count The number of digits to return
     * @param threads Numero de hilos (N) entre los que se paraleliza.
     * @return An array containing the hexadecimal digits.
     */
    public static byte[] getDigits(int start, int count, int threads) {
        return getDigits(start, count, threads, PAUSE_INTERVAL_MILLIS, System.in);
    }

    /**
     * Version parametrizable (intervalo de pausa y entrada) para pruebas.
     */
    static byte[] getDigits(int start, int count, int threads, long pauseIntervalMillis, InputStream input) {
        if (start < 0 || count < 0) {
            throw new RuntimeException("Invalid Interval");
        }
        if (threads <= 0) {
            throw new IllegalArgumentException("El numero de hilos debe ser mayor que cero");
        }

        PauseControl control = new PauseControl();
        CalculateThread[] workers = createWorkers(start, count, threads, control);
        for (CalculateThread worker : workers) {
            worker.start();
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(input));
        try {
            while (!waitAll(workers, pauseIntervalMillis)) {
                control.pause();
                control.awaitStopped(workers.length);
                if (allFinished(workers)) {
                    control.resume();
                    break;
                }
                printProgress(workers, count);
                System.out.println("Presione ENTER para continuar...");
                readLine(reader);
                control.resume();
            }
        } catch (InterruptedException e) {
            for (CalculateThread worker : workers) {
                worker.interrupt();
            }
            Thread.currentThread().interrupt();
            throw new RuntimeException("Calculo interrumpido", e);
        }

        joinAll(workers);
        return combine(workers, count);
    }

    /**
     * Espera a que todos los hilos terminen, como maximo {@code millis} ms.
     * @return true si todos terminaron.
     */
    static boolean waitAll(CalculateThread[] workers, long millis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + millis;
        for (CalculateThread worker : workers) {
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                break;
            }
            worker.join(remaining);
        }
        return allFinished(workers);
    }

    private static boolean allFinished(CalculateThread[] workers) {
        for (CalculateThread worker : workers) {
            if (worker.isAlive()) {
                return false;
            }
        }
        return true;
    }

    private static void printProgress(CalculateThread[] workers, int count) {
        int total = 0;
        System.out.println("---- Hilos en pausa ----");
        for (CalculateThread worker : workers) {
            total += worker.getProcessed();
            System.out.println("Hilo " + worker.getIndex() + ": " + worker.getProcessed()
                    + " de " + worker.getAssigned() + " digitos procesados");
        }
        System.out.printf("Total: %d de %d digitos (%.2f%%)%n", total, count,
                count == 0 ? 100.0 : 100.0 * total / count);
    }

    private static void readLine(BufferedReader reader) {
        try {
            reader.readLine(); // si la entrada se cerro (EOF) simplemente se continua
        } catch (IOException e) {
            throw new RuntimeException("Error leyendo la entrada estandar", e);
        }
    }

    /**
     * Crea los hilos. Nunca se crean mas hilos que bloques de digitos.
     */
    static CalculateThread[] createWorkers(int start, int count, int threads, PauseControl control) {
        int blocks = (count + DigitsPerSum - 1) / DigitsPerSum;
        int activeThreads = Math.max(1, Math.min(threads, blocks));
        CalculateThread[] workers = new CalculateThread[activeThreads];
        for (int t = 0; t < activeThreads; t++) {
            workers[t] = new CalculateThread(start, count, t, activeThreads, control);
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

    /**
     * Reconstruye el arreglo final: el bloque b esta en el hilo b % N, en la
     * posicion (b / N) de su lista de bloques.
     */
    static byte[] combine(CalculateThread[] workers, int count) {
        byte[] digits = new byte[count];
        int n = workers.length;
        int[] pos = new int[n];
        int blocks = (count + DigitsPerSum - 1) / DigitsPerSum;
        for (int blk = 0; blk < blocks; blk++) {
            int t = blk % n;
            int offset = blk * DigitsPerSum;
            int size = Math.min(DigitsPerSum, count - offset);
            System.arraycopy(workers[t].getDigits(), pos[t], digits, offset, size);
            pos[t] += size;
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
