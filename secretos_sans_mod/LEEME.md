# Mod "Secretos de Sans" (NeoForge 1.21.1)

Álbum con interfaz propia para los personajes secretos. Lee los mismos tags que el script de KubeJS
(`visto_<id>` y `contado_<id>`), así que no cambia nada de cómo funciona Sans.

## Qué hace
- **Tecla K** (se puede cambiar en Controles) o comando **/secretos**: abre el álbum.
- **Aviso sutil** al encontrar un personaje (lo detecta solo, mirando el tag `visto_<id>`): tintineo suave y una pastilla
  discreta arriba ("★ Nuevo secreto en el álbum [K]") que se desvanece en unos 3 segundos.
- **3 categorías** (alfabéticas): Cine, series y literatura / Personas / Videojuegos y anime. Los personajes también van en orden alfabético.
- Interfaz animada: el panel entra deslizándose, partículas flotando, título que brilla, tarjetas que "saltan" al aparecer,
  brillo al pasar el ratón, onda al elegir, marcador de categoría animado, barras de progreso con destello, scroll suave.
- Los recién encontrados llevan una marca **NUEVO** parpadeante.
- Abajo, el detalle: el dato curioso **se escribe poco a poco con la voz de Sans** (3 frases de voz al azar mientras escribe).
  Si el texto es largo, se desplaza con la rueda del ratón encima del panel.
- Los textos del álbum son los de los diálogos del NPC de Sans.

## Antes de compilar
Los textos ya vienen de tu NPC de Sans. Si cambias un diálogo, cambia también el campo `dato` en
`src/main/resources/assets/secretos_sans/secretos.json` y vuelve a compilar.

## Opción fácil: que GitHub lo compile por ti (no hay que instalar nada)
1. Crea una cuenta gratis en github.com (si no tienes).
2. Arriba a la derecha: **+ → New repository**. Ponle de nombre `secretos-sans` y pulsa **Create repository**.
3. En la página del repositorio vacío pulsa **uploading an existing file**.
4. Descomprime este zip y **arrastra a esa página las carpetas `src` y `.github`** (y el LEEME si quieres). Espera a que
   termine de subir y pulsa **Commit changes**.
5. Entra en la pestaña **Actions**. Verás "Compilar mod" ejecutándose (tarda unos 5 minutos). Si no arranca solo, pulsa
   "Compilar mod" → **Run workflow**.
6. Cuando salga el check verde, abre esa ejecución y abajo, en **Artifacts**, descarga **secretos-sans-jar**.
   Dentro hay el `.jar`: ese es el mod.
7. Pon el `.jar` en la carpeta `mods` del **servidor y de los jugadores**.

Si sale una X roja, abre la ejecución, entra en el paso que falló y copia el texto del error.

## Opción avanzada: compilarlo en tu ordenador
Con el MDK oficial de NeoForge 1.21.1 (ModDevGradle): borra sus clases de ejemplo y `src/main/templates`, copia mi `src/`,
pon `mod_id=secretos_sans` en `gradle.properties` y ejecuta `./gradlew build` (Java 21).

## Importante con KubeJS
El script nuevo `sans_secretos.js` ya no trae el álbum de cofre ni el comando `/secretos`:
ahora lo da el mod. Si dejas la versión vieja del script, los dos intentarán registrar `/secretos`.
