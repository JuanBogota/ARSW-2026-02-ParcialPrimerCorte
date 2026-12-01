/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package edu.eci.arsw.math;

/**
 *
 * @author hcadavid
 */
public class Main {

    public static void main(String a[]) {
        int threads = a.length > 0 ? Integer.parseInt(a[0]) : Runtime.getRuntime().availableProcessors();
        int count = a.length > 1 ? Integer.parseInt(a[1]) : 1000000;

        System.out.println(bytesToHex(PiDigits.getDigits(0, 10, threads)));

        long ini = System.currentTimeMillis();
        byte[] digits = PiDigits.getDigits(0, count, threads);
        long fin = System.currentTimeMillis();

        String hex = bytesToHex(digits);
        System.out.println("Primeros digitos: " + hex.substring(0, Math.min(50, hex.length())));
        System.out.println(count + " digitos calculados con " + threads + " hilos en " + (fin - ini) + " ms");
    }

    private final static char[] hexArray = "0123456789ABCDEF".toCharArray();

    public static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        StringBuilder sb=new StringBuilder();
        for (int i=0;i<hexChars.length;i=i+2){
            //sb.append(hexChars[i]);
            sb.append(hexChars[i+1]);            
        }
        return sb.toString();
    }

}
