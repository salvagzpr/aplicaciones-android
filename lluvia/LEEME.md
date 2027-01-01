# Prueba de lluvia

Aplicación temporal para decidir si «El Tiempo» deja de ser un widget de Claude y pasa a aplicación propia. Responde a dos preguntas: si la lluvia se mueve bien en la pantalla de inicio del Galaxy S25 y cuánta batería gasta. Si gasta mucho, Salvador no la quiere (01/01/2027).

## Cómo se mueve

Un widget no puede ejecutar código para animar, pero Android admite `ViewFlipper`, que pasa solo de una vista a otra:

- **Fluida:** dos capas (lejos y cerca). Cada una son dos copias de la misma imagen que se relevan deslizándose hacia abajo. La imagen no se vuelve a dibujar, solo se desplaza.
- **Fotogramas:** doce imágenes, una cada 70 ms.
- **Quieta:** sin movimiento. Es la referencia para medir.

`ViewFlipper` se para cuando su ventana deja de verse (`onWindowVisibilityChanged`, código de Android): no debería gastar con otra aplicación delante ni con la pantalla apagada.

Orden de las capas: paisaje, lluvia, arquitectura con el hueco transparente y textos. Para usar una foto basta con cambiar `paisaje.webp`.

## Cómo se mide

Seis tramos de 26 s en orden simétrico (quieta, fotogramas, fluida, fluida, fotogramas, quieta), leyendo la corriente de la batería cada segundo y descartando los 7 primeros. El resultado es la diferencia con «quieta» y su margen. Límite propuesto por Claude, a confirmar por Salvador: 1 % de batería por cada hora mirando la pantalla de inicio.

## Archivos

Los de Android van sueltos en esta carpeta y `prepara.sh` los coloca. `genera_lluvia.py` y `genera_disenos.py` se ejecutan a mano al cambiar la lluvia o el diseño. Capturas y vídeos de la última prueba: rama `pruebas-lluvia`.
