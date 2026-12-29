# Firma

Android solo actualiza una aplicación si la versión nueva lleva la misma firma. La llave se calcula en cada compilación a partir de una frase que Salvador escribió en Settings → Secrets → Actions → `FIRMA_ANDROID` y guarda en Bitwarden. Nadie puede leerla desde GitHub, tampoco Claude.

Si se pierde o se cambia: las aplicaciones siguen funcionando, pero habrá que desinstalarlas e instalarlas de nuevo, y cambiar la huella en `salvagzpr.github.io`.

Sin la frase, las acciones compilan y prueban, pero no publican.
