# Prueba de lluvia

Aplicación temporal para decidir si «El Tiempo» deja de ser un widget de Claude y pasa a aplicación propia. Responde a dos preguntas: si la lluvia se mueve bien en la pantalla de inicio del Galaxy S25 y cuánta batería gasta. Si gasta mucho, Salvador no la quiere (01/01/2027).

## Cómo se mueve

Un widget no puede ejecutar código para animar, pero Android admite `ViewFlipper`, que pasa solo de una vista a otra:

Versión 6, tras medir que el movimiento continuo gasta demasiado (fotogramas +72 mA, fluida +152 mA en el Galaxy S25):

- **Ráfagas:** una tanda de gotas cruza en 1,7 s y deja 3,3 s de calma.
- **Pocas gotas:** veinte gotas a ocho fotogramas por segundo.
- **Cambio de luz:** el paisaje pasa de soleado a nublado en 2,5 s y se queda quieto 12,5 s. Vale también para brillo y niebla.
- **Quieta:** la referencia.

Hipótesis que se pone a prueba: lo caro es que la pantalla se redibuje sin parar, más que la cantidad de gotas.

`ViewFlipper` se para cuando su ventana deja de verse (`onWindowVisibilityChanged`, código de Android): no debería gastar con otra aplicación delante ni con la pantalla apagada.

Orden de las capas: paisaje, lluvia, velo que oscurece arriba y abajo para leer los textos, y datos de muestra. Desde la versión 3 la prueba va en 4×3 y llueve en todo el widget, como el diseño que quiere Salvador (foto a sangre, sin óculo): con más superficie en movimiento, la medición de la versión 2 no serviría. El paisaje es provisional; la foto real no se sube aquí, porque este repositorio es público.

## Cómo se mide

Ocho tramos de 38 s en orden simétrico, leyendo la corriente cada segundo y descartando los 6 primeros. La pantalla se mantiene encendida. El resultado es la diferencia con «quieta» y su margen. Límite propuesto por Claude, a confirmar por Salvador: 1 % de batería por cada hora mirando la pantalla de inicio.

## Aprendido

- Un widget no admite `<View>` como separador: sale «Can't load widget». Se usa un `TextView` vacío. La versión 3 se publicó rota por esto; ahora solo se publica si el widget carga y la lluvia se mueve en el móvil virtual.

## Archivos

Los de Android van sueltos en esta carpeta y `prepara.sh` los coloca. `genera_lluvia.py` y `genera_disenos.py` se ejecutan a mano al cambiar la lluvia o el diseño. Capturas y vídeos de la última prueba: rama `pruebas-lluvia`.

Ya no se usan (versiones 1 a 5): `fluida.xml`, `fotogramas.xml`, `entra_*`, `sale_*`, `gotas_*`, `lluvia_lejos.webp`, `lluvia_cerca.webp` y `arquitectura.webp`.
