package edu.eci.arsw.math;

/**
 * Hilo que calcula un segmento contiguo de digitos hexadecimales de PI
 * usando la formula BBP.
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
    private final byte[] digits;

    /**
     * @param start posicion del primer digito que calcula este hilo.
     * @param count cantidad de digitos que calcula este hilo.
     */
    public CalculateThread(int start, int count) {
        this.start = start;
        this.count = count;
        this.digits = new byte[count];
    }

    @Override
    public void run() {
        byte[] result = PiDigits.getDigits(start, count);
        System.arraycopy(result, 0, digits, 0, count);
    }

    public int getStart() {
        return start;
    }

    public int getCount() {
        return count;
    }

    /**
     * Digitos calculados. Solo debe consultarse despues de join().
     */
    public byte[] getDigits() {
        return digits;
    }
}
