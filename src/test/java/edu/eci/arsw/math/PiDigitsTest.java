package edu.eci.arsw.math;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PiDigitsTest {

    /** Primeros digitos hexadecimales de PI despues del punto (PI = 3.243F6A88...). */
    private static final String PI_HEX =
            "243F6A8885A308D313198A2E03707344A4093822299F31D0082EFA98EC4E6C89452821E638D01377BE5466CF34E90C6CC0AC29B7C97C50DD3F84D5B5B5470917";

    @Test
    public void secuencialCoincideConDigitosConocidos() {
        assertEquals(PI_HEX, Main.bytesToHex(PiDigits.getDigits(0, PI_HEX.length())));
    }

    @Test
    public void paraleloCoincideConDigitosConocidos() {
        for (int n = 1; n <= 8; n++) {
            assertEquals("N=" + n, PI_HEX, Main.bytesToHex(PiDigits.getDigits(0, PI_HEX.length(), n)));
        }
    }

    @Test
    public void paraleloCoincideConSecuencialEnRangosArbitrarios() {
        int[][] casos = {{1, 1000}, {0, 1}, {3, 7}, {10, 999}, {100, 4097}};
        for (int[] c : casos) {
            byte[] esperado = PiDigits.getDigits(c[0], c[1]);
            for (int n : new int[]{1, 2, 3, 4, 7, 16, 5000}) {
                assertArrayEquals("start=" + c[0] + " count=" + c[1] + " N=" + n,
                        esperado, PiDigits.getDigits(c[0], c[1], n));
            }
        }
    }

    @Test
    public void conteoCeroRetornaArregloVacio() {
        assertEquals(0, PiDigits.getDigits(5, 0, 4).length);
    }

    @Test(expected = IllegalArgumentException.class)
    public void numeroDeHilosInvalido() {
        PiDigits.getDigits(0, 10, 0);
    }

    @Test(expected = RuntimeException.class)
    public void intervaloInvalido() {
        PiDigits.getDigits(-1, 10, 2);
    }
}
