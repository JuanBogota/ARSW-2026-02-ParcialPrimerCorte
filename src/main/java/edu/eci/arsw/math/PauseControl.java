package edu.eci.arsw.math;

/**
 * Monitor compartido para pausar y reanudar los hilos de calculo.
 *
 * Los hilos llaman a {@link #checkpoint()} entre bloques de digitos: si hay
 * una pausa activa se bloquean con wait() hasta que el hilo coordinador llame
 * a {@link #resume()}, que los despierta con notifyAll().
 *
 * Todo el estado se protege con el lock intrinseco del objeto (metodos
 * synchronized), asi que no hay condiciones de carrera sobre las banderas ni
 * sobre los contadores.
 */
public class PauseControl {

    private boolean paused = false;
    private int waiting = 0;
    private int finished = 0;

    /** Solicita que los hilos se detengan en su proximo checkpoint. */
    public synchronized void pause() {
        paused = true;
    }

    /** Reanuda todos los hilos detenidos. */
    public synchronized void resume() {
        paused = false;
        notifyAll();
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    /**
     * Punto de control de los hilos de calculo: si hay pausa activa, el hilo
     * espera aqui hasta que se reanude.
     */
    public synchronized void checkpoint() throws InterruptedException {
        if (!paused) {
            return;
        }
        waiting++;
        notifyAll(); // avisa al coordinador que este hilo ya se detuvo
        try {
            while (paused) {
                wait();
            }
        } finally {
            waiting--;
        }
    }

    /** Lo llama cada hilo de calculo al terminar (normalmente o no). */
    public synchronized void threadFinished() {
        finished++;
        notifyAll();
    }

    /**
     * Bloquea al coordinador hasta que todos los hilos esten detenidos o
     * hayan terminado, para que el reporte de progreso sea consistente.
     */
    public synchronized void awaitStopped(int totalThreads) throws InterruptedException {
        while (paused && waiting + finished < totalThreads) {
            wait();
        }
    }
}
