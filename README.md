# Orilla

![Doce vistas del widget: amanecer, día, atardecer, noche, lluvia, niebla, nieve y tormenta](vista.png)

Widget de Android con el tiempo en pixel art: un lago que cambia según la hora, el cielo y la fase de la luna. Datos de Open-Meteo, sin clave ni IA.

- `./construir.sh` genera `build/orilla.apk` (sin Gradle; usa el SDK de `~/Android/Sdk`).
- `Escena.java` dibuja el paisaje en Java puro. `java -cp build/pc Vista build/vista.png` saca una hoja con todos los cielos, sin emulador.
- `Tiempo.java` baja y lee los datos; `Tarea.java` actualiza cada media hora; `Toque.java` responde a los toques.
- `clave.jks` y `clave.pass` no van al repo. Sin ellas no se puede actualizar la app instalada: hay que guardarlas.
