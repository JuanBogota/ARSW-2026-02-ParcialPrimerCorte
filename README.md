
### Escuela Colombiana de Ingeniería
### Arquitecturas de Software - ARSW
## Ejercicio Fórmula BBP - Parcial Practico
## Juan Daniel Bogotá Fuentes

**Ejercicio Fórmula BBP**

La fórmula [BBP](https://en.wikipedia.org/wiki/Bailey%E2%80%93Borwein%E2%80%93Plouffe_formula) (Bailey–Borwein–Plouffe formula) es un algoritmo que permite calcular el enésimo dígito de PI en base 16, con la particularidad de no necesitar calcular nos n-1 dígitos anteriores. Esta característica permite convertir el problema de calcular un número masivo de dígitos de PI (en base 16) a uno [vergonzosamente paralelo](https://en.wikipedia.org/wiki/Embarrassingly_parallel). En este repositorio encontrará la implementación, junto con un conjunto de pruebas. 

Para este ejercicio se quiere calcular, en el menor tiempo posible, y en una sola máquina (aprovechando las características multi-core de la mismas) al menos el primer millón de dígitos de PI (en base 16). Para esto

1. Cree una clase de tipo Thread que represente el ciclo de vida de un hilo que calcule una parte de los dígitos requeridos.
2. Haga que la función PiDigits.getDigits() reciba como parámetro adicional un valor N, correspondiente al número de hilos entre los que se va a paralelizar la solución. Haga que dicha función espere hasta que los N hilos terminen de resolver el problema para combinar las respuestas y entonces retornar el resultado. Para esto, puede utilizar el método Join() del API de concurrencia de Java.
3. Ajuste la implementación para que cada 5 segundos los hilos se detengan e impriman el número de digitos que han procesado y una vez se presione la tecla enter que los hilos continúen su proceso.

---

## Solución

### Estructura

| Clase | Responsabilidad |
|---|---|
| `PiDigits` | Fórmula BBP. `getDigits(start, count)` es la versión secuencial original; `getDigits(start, count, N)` reparte el trabajo entre N hilos, coordina las pausas y combina los resultados. |
| `CalculateThread` | Hilo (`extends Thread`) que calcula su parte de los dígitos y la guarda en su propio arreglo. |
| `PauseControl` | Monitor compartido (`synchronized` + `wait()`/`notifyAll()`) para detener y reanudar los hilos. |
| `Main` | Punto de entrada: `java edu.eci.arsw.math.Main [hilos] [digitos]` (por defecto: núcleos disponibles y 1.000.000 de dígitos). |

### 1. Hilo de cálculo

`CalculateThread` recibe en su constructor el rango total, su índice y el número de hilos. El rango se parte en bloques de 8 dígitos (los que produce cada evaluación de la serie BBP) y los bloques se reparten **de forma intercalada**: el hilo `i` calcula los bloques `i, i+N, i+2N, ...`.

Se usa reparto intercalado y no segmentos contiguos porque en BBP el costo de un dígito crece con su posición: con segmentos contiguos el último hilo hace casi todo el trabajo. Medido con 30.000 dígitos en 2 núcleos:

| Reparto | 1 hilo | 2 hilos |
|---|---|---|
| Segmentos contiguos | 18,0 s | 10,5 s |
| Bloques intercalados | 17,6 s | 9,1 s (speedup ≈ 1,92) |

Cada hilo escribe solo en su propio arreglo, así que no hay estado mutable compartido sobre los dígitos ni condiciones de carrera.

### 2. `getDigits(start, count, N)` con `join()`

Crea N hilos (nunca más que bloques de dígitos), los inicia con `start()`, espera a que todos terminen con `join()` y reconstruye el arreglo final en orden (el bloque `b` está en el hilo `b % N`).

### 3. Pausa cada 5 segundos

- Los hilos llaman a `PauseControl.checkpoint()` antes de cada bloque; si hay una pausa activa se bloquean en `wait()`.
- El hilo que llamó a `getDigits` espera con `join(timeout)` hasta 5 s. Si los hilos no han terminado, activa la pausa, espera a que **todos** estén realmente detenidos (`awaitStopped`) para que el reporte sea consistente, imprime cuántos dígitos procesó cada hilo y el total, y espera ENTER.
- Al presionar ENTER, `resume()` despierta a todos los hilos con `notifyAll()`.
- El contador de progreso de cada hilo es `volatile`: tiene un solo escritor (el propio hilo) y el coordinador solo lo lee.

Ejemplo de salida:

```
---- Hilos en pausa ----
Hilo 0: 11360 de 12504 digitos procesados
Hilo 1: 11552 de 12496 digitos procesados
Total: 22912 de 25000 digitos (91.65%)
Presione ENTER para continuar...
```

### Pruebas

`mvn test` ejecuta:

- `PiDigitsTest`: los 128 primeros dígitos hexadecimales de PI son correctos (secuencial y con 1 a 8 hilos), y la versión paralela da exactamente lo mismo que la secuencial para distintos rangos y valores de N (incluido N mayor que la cantidad de dígitos).
- `PauseControlTest`: durante la pausa ningún hilo avanza, y con pausas periódicas el resultado sigue siendo idéntico al secuencial.
