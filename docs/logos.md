# Logos

Una aplicación Android que trae dentro una entrada por cada aplicación web, con su logo y su nombre. Para el móvil son aplicaciones normales: salen en el cajón y sus iconos no llevan marca. Cada una abre su web a pantalla completa con Chrome, donde están los datos.

**Cambiar un logo:** subir los iconos nuevos al repositorio de la aplicación, como siempre. La acción `logos` los recoge cada noche y publica una versión; para que sea al momento, Actions → logos → Run workflow. En el móvil, el botón «Actualizar logos» abre la descarga en Chrome y se instala encima: los iconos cambian en su sitio, sin perder datos.

**Añadir una aplicación:** una línea en `logos/aplicaciones.json` y publicar.

**No cambiar nunca** el nombre de una actividad publicada: su icono desaparecería de la pantalla de inicio.

`genera.py` lee los manifiestos web y escribe iconos, colores y actividades. `salvagzpr.github.io/.well-known/assetlinks.json` lleva la huella de la firma: sin ella se vería una barra con la dirección arriba. GitHub apaga las acciones programadas tras 60 días sin cambios en el repositorio: si pasa, lanzarla a mano.

**Arranque:** el logo se ve desde la pulsación hasta que Chrome enseña la web (`*_arranque.xml`, que escribe `genera.py`), sin pantalla vacía ni doble animación. La velocidad de la web depende de su `sw.js`: ver `ops/docs/informes/apertura-rapida.md`.

**Sesiones:** cada aplicación usa con Chrome su propio número de sesión (`Web.java`), sacado del nombre de su actividad. No volver al constructor corto de `TwaLauncher`: da el mismo a todas y, al abrir una, Chrome puede traer delante la anterior. Si se cambia de aplicación antes de que la primera abra su web, `onStop` la cancela y se abre al volver.

**Desinstalar:** Android quita el paquete entero, nunca un solo icono, y no deja impedirlo sin ser administradora del dispositivo. Por eso:
- el nombre del paquete (`conjunto`, en `textos.xml`) es «TODAS sus aplicaciones (Logos)»: es el que enseña Android al desinstalar. Los iconos llevan el suyo;
- al mantener pulsado cualquier icono sale «No desinstalar», con «se borran todas» si cabe (`*_aviso.xml`, que escribe `genera.py`). Las copias de Chrome no lo llevan: sirve para distinguirlas. No es un acceso directo de los descartados, no pone marca;
- la aplicación Logos busca copias instaladas desde Chrome (`org.chromium.webapk.*`) y lleva a la ficha de cada una para quitar solo esa.

**Pruebas:** la acción `prueba-cruces` abre unas aplicaciones con otras a medio cerrar, en la versión anterior y en la publicada, y anota cuál sale. La acción `logos` instala una copia con el logo de Garaje cambiado, la actualiza y comprueba que el icono cambia en su sitio; `prueba-instalacion` descarga lo publicado con Chrome y enseña los avisos de Android.
