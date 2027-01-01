# Prueba de lluvia

Aplicación temporal para decidir si «El Tiempo» deja de ser un widget de Claude y pasa a aplicación propia. Responde a dos preguntas: si la lluvia se mueve bien en la pantalla de inicio del Galaxy S25 y cuánta batería gasta. Si gasta mucho, Salvador no la quiere (01/01/2027).

## Cómo se mueve

Un widget no puede ejecutar código para animar, pero Android admite `ViewFlipper`, que pasa solo de una vista a otra:

- **Fluida:** dos capas (lejos y cerca). Cada una son dos copias de la misma imagen que se relevan deslizándose hacia abajo. La imagen no se vuelve a dibujar, solo se desplaza.
- **Fotogramas:** catorce imágenes, una cada 75 ms.
- **Quieta:** sin movimiento. Es la referencia para medir.

`ViewFlipper` se para cuando su ventana deja de verse (`onWindowVisibilityChanged`, código de Android): no debería gastar con otra aplicación delante ni con la pantalla apagada.

Orden de las capas: paisaje, lluvia, velo que oscurece arriba y abajo para leer los textos, y datos de muestra. Desde la versión 3 la prueba va en 4×3 y llueve en todo el widget, como el diseño que quiere Salvador (foto a sangre, sin óculo): con más superficie en movimiento, la medición de la versión 2 no serviría. El paisaje es provisional; la foto real no se sube aquí, porque este repositorio es público.

## Cómo se mide

Seis tramos de 26 s en orden simétrico (quieta, fotogramas, fluida, fluida, fotogramas, quieta), leyendo la corriente de la batería cada segundo y descartando los 7 primeros. El resultado es la diferencia con «quieta» y su margen. Límite propuesto por Claude, a confirmar por Salvador: 1 % de batería por cada hora mirando la pantalla de inicio.

## Aprendido

- Un widget no admite `<View>` como separador: sale «Can't load widget». Se usa un `TextView` vacío. La versión 3 se publicó rota por esto; ahora solo se publica si el widget carga y la lluvia se mueve en el móvil virtual.

## Archivos

Los de Android van sueltos en esta carpeta y `prepara.sh` los coloca. `genera_lluvia.py` y `genera_disenos.py` se ejecutan a mano al cambiar la lluvia o el diseño. Capturas y vídeos de la última prueba: rama `pruebas-lluvia`.
