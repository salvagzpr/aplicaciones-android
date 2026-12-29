# Logos

Una aplicación Android que pone los iconos de las aplicaciones web en la pantalla de inicio y les cambia el dibujo cuando hace falta. Cada icono abre su web a pantalla completa con Chrome, donde están los datos: se ve lo mismo que en la instalada desde el navegador.

**Cambiar un logo:** subir los iconos nuevos al repositorio de la aplicación, como siempre. En el móvil, botón «Actualizar logos», o nada: al abrir cualquiera de ellas, una vez al día, se ponen al día solos. No se instala ni se publica nada.

**Añadir una aplicación:** una línea en `logos/aplicaciones.json`. Aparece en el móvil al actualizar, sin reinstalar.

**Por qué así:** Android permite a una aplicación cambiar el dibujo de los accesos que ella ha puesto (`ShortcutManager.updateShortcuts`). No sirve para los que instala Chrome.

**Solo hay que publicar una versión** si cambia el código. `genera.py` lee los manifiestos web y escribe iconos, colores y actividades. `salvagzpr.github.io/.well-known/assetlinks.json` lleva la huella de la firma: sin ella se vería una barra con la dirección arriba.

**Pruebas:** la acción `logos` instala una copia con el logo de Piano cambiado y comprueba que el botón lo arregla; `prueba-instalacion` descarga lo publicado con Chrome y enseña los avisos de Android.
