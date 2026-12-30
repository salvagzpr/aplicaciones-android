# Decisiones

- 29/12/2026 · **Los logos pasan a una aplicación Android** con una entrada por aplicación. Chrome solo cambia el icono de una web instalada si se parece mucho al anterior o si se acepta un aviso suyo; no hay forma de forzarlo desde la web.
- 29/12/2026 · **Descartado que «Logos» se actualice a sí misma.** Se programó y funcionaba, pero Play Protect la bloqueó por dañina: descargar e instalar programas es propio de los maliciosos. No volver a pedir `REQUEST_INSTALL_PACKAGES`.
- 29/12/2026 · **Descartados los accesos directos**, por orden de Salvador. Podían cambiar de dibujo sin instalar nada, pero Android les pone en la esquina una marca de la aplicación que los creó, y no se puede quitar. A cambio, un logo nuevo pide instalar una versión encima.
- 29/12/2026 · Se fuerza Chrome y no el navegador preferido: en otro navegador las aplicaciones saldrían vacías.
- 29/12/2026 · **Auriculares** es una versión propia de OpenSCQ30 pedida por Salvador; él se ocupa de volver a la oficial si algo falla.
- 30/12/2026 · **Una sesión de Chrome por aplicación.** Aviso de Salvador: al abrir Inspiración salió Mis aplicaciones. La biblioteca de Google usa la misma sesión (96375) para todo el paquete y Chrome, si la anterior sigue activa, le entrega a ella la petición. Reproducido en el móvil virtual con la versión 19. Había otra vía, que quedaba en la 20: abrir una y cambiar a otra en menos de medio segundo; la primera terminaba de conectar con Chrome y se ponía delante. Ahora se cancela.
