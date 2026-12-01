package edu.eci.arsw.math;

/**
 * Hilo que calcula una parte de los digitos hexadecimales de PI usando la
 * formula BBP.
 *
 * El rango total se divide en bloques de {@link PiDigits#DIGITS_PER_SUM}
 * digitos y los bloques se reparten de forma intercalada (round-robin): el
 * hilo i calcula los bloques i, i+N, i+2N, ... Como en BBP el costo de un
 * digito crece con su posicion, este reparto balancea la carga mucho mejor
 * que asignar a cada hilo un segmento contiguo.
 *
 * Entre bloque y bloque el hilo pasa por {@link PauseControl#checkpoint()},
 * donde se detiene si el coordinador solicito una pausa.
 *
 * Cada hilo escribe solo en su propio arreglo de resultados, por lo que no
 * comparte estado mutable con los demas hilos (no hay condiciones de carrera
 * sobre los digitos).
 *
 * @author juanbogota
 */
public class CalculateThread extends Thread {

    private final int start;
    private final int count;
    private final int index;
    private final int totalThreads;
    private final byte[] digits;
    private final PauseControl control;
    /** Un solo escritor (este hilo) y lectores externos: basta con volatile. */
    private volatile int processed = 0;

    /**
     * @param start        posicion del primer digito del rango total.
     * @param count        cantidad total de digitos del rango.
     * @param index        indice de este hilo (0..totalThreads-1).
     * @param totalThreads numero total de hilos.
     * @param control      monitor de pausa compartido por todos los hilos.
     */
    public CalculateThread(int start, int count, int index, int totalThreads, PauseControl control) {
        super("CalculateThread-" + index);
        this.start = start;
        this.count = count;
        this.index = index;
        this.totalThreads = totalThreads;
        this.digits = new byte[digitsAssigned(count, index, totalThreads)];
        this.control = control;
    }

    @Override
    public void run() {
        int blockSize = PiDigits.DIGITS_PER_SUM;
        int blocks = (count + blockSize - 1) / blockSize;
        int pos = 0;
        try {
            for (int b = index; b < blocks; b += totalThreads) {
                control.checkpoint();
                int offset = b * blockSize;
                int size = Math.min(blockSize, count - offset);
                byte[] block = PiDigits.getDigits(start + offset, size);
                System.arraycopy(block, 0, digits, pos, size);
                pos += size;
                processed = pos;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            control.threadFinished();
        }
    }

    /**
     * Cuantos digitos le corresponden al hilo {@code index}.
     */
    static int digitsAssigned(int count, int index, int totalThreads) {
        int blockSize = PiDigits.DIGITS_PER_SUM;
        int blocks = (count + blockSize - 1) / blockSize;
        int total = 0;
        for (int b = index; b < blocks; b += totalThreads) {
            total += Math.min(blockSize, count - b * blockSize);
        }
        return total;
    }

    /** Digitos que este hilo ya calculo. */
    public int getProcessed() {
        return processed;
    }

    /** Digitos que le corresponden en total a este hilo. */
    public int getAssigned() {
        return digits.length;
    }

    public int getIndex() {
        return index;
    }

    /**
     * Digitos calculados por este hilo, en el orden de sus bloques. Solo debe
     * consultarse despues de join().
     */
    public byte[] getDigits() {
        return digits;
    }
}
