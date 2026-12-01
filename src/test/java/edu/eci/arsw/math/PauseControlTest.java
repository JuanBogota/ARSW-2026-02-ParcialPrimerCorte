package edu.eci.arsw.math;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.Test;

public class PauseControlTest {

    @Test
    public void losHilosNoAvanzanMientrasEstanEnPausa() throws Exception {
        PauseControl control = new PauseControl();
        CalculateThread[] workers = PiDigits.createWorkers(0, 20000, 2, control);
        for (CalculateThread w : workers) {
            w.start();
        }
        Thread.sleep(300);

        control.pause();
        control.awaitStopped(workers.length);
        int[] antes = new int[workers.length];
        for (int i = 0; i < workers.length; i++) {
            antes[i] = workers[i].getProcessed();
            assertTrue("El hilo " + i + " deberia seguir vivo (en espera)", workers[i].isAlive());
        }

        Thread.sleep(500);
        for (int i = 0; i < workers.length; i++) {
            assertEquals("El hilo " + i + " avanzo estando en pausa", antes[i], workers[i].getProcessed());
        }

        control.resume();
        PiDigits.joinAll(workers);
        for (CalculateThread w : workers) {
            assertFalse(w.isAlive());
            assertEquals(w.getAssigned(), w.getProcessed());
        }
        assertArrayEquals(PiDigits.getDigits(0, 20000), PiDigits.combine(workers, 20000));
    }

    @Test
    public void pausaPeriodicaReportaProgresoYContinuaConEnter() {
        StringBuilder enters = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            enters.append('\n');
        }
        PrintStream original = System.out;
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        System.setOut(new PrintStream(salida));
        byte[] resultado;
        try {
            resultado = PiDigits.getDigits(0, 6000, 3, 100,
                    new ByteArrayInputStream(enters.toString().getBytes()));
        } finally {
            System.setOut(original);
        }

        String texto = salida.toString();
        assertTrue(texto.contains("Hilos en pausa"));
        assertTrue(texto.contains("Hilo 0:"));
        assertTrue(texto.contains("Presione ENTER"));
        assertArrayEquals(PiDigits.getDigits(0, 6000), resultado);
    }
}
