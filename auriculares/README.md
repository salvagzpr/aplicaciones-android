# Auriculares

OpenSCQ30 2.13.0 (`c730b83`) con otro aspecto. La parte que habla con los auriculares no se ha tocado.

`cambios.patch` contiene todo lo cambiado: portada (`HomeScreen.kt`), dibujo de los auriculares (`Buds.kt`), ecualizador vertical (`Equalizer.kt`), tarjeta del dispositivo, colores, iconos, textos, nombre e identificador propio.

Para editarlo: clonar OpenSCQ30 en ese punto, `git apply`, cambiar, `git add -A` y `git diff --cached --binary > cambios.patch`.

**Diseño:** el orden de la aplicación oficial (auriculares y batería arriba, tres modos de ruido, ecualizador, accesos), con dibujos y textos propios. Nada de imágenes, logotipos ni letras de Soundcore. Lo que un modelo no tenga no aparece; los ajustes desconocidos siguen en «Más ajustes».

**Versión nueva de OpenSCQ30:** cambiar `ORIGINAL` en la acción; si el parche no encaja, la compilación lo dice y no se publica nada.
