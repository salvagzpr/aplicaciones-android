# Logos

Una aplicación Android con una entrada por cada aplicación web. Cada entrada abre su web a pantalla completa con Chrome, donde están los datos: se ve lo mismo que en la instalada desde el navegador.

**Cambiar un logo:** subir los iconos nuevos al repositorio de la aplicación, como siempre. La acción `logos` los recoge sola cada noche; para que sea al momento, Actions → logos → Run workflow. En el móvil: botón «Actualizar logos», pulsación larga en cualquier logo → «Actualizar logos», o nada (de noche, cargando y con wifi, se actualiza sola).

**Añadir una aplicación:** una línea en `logos/aplicaciones.json`.

`genera.py` lee el manifiesto web (nombre, colores, icono, compartir) y escribe el resto. La web `salvagzpr.github.io/.well-known/assetlinks.json` lleva la huella de la firma: sin ella se vería una barra con la dirección arriba.

**Avisos de Android, comprobados en el móvil virtual (29/12/2026):** la primera vez pide «Permitir de esta fuente». Con cada versión nueva, Play Protect puede pedir «Analizar aplicación», porque no la ha visto antes: se acepta. No desactivar Play Protect para ahorrarlo. Si eso sale de noche, la actualización espera al siguiente toque del botón.

**Prueba completa:** Actions → prueba-actualizacion. Instala la versión anterior y pulsa el botón; el resultado queda en la rama `pruebas-actualizacion`.
