# Mod "Secretos de Sans" (NeoForge 1.21.1)

Álbum con interfaz propia para los personajes secretos. Lee los mismos tags que el script de KubeJS
(`visto_<id>` y `contado_<id>`), así que no cambia nada de cómo funciona Sans.

## Qué hace
- **Tecla K** (se puede cambiar en Controles) o comando **/secretos**: abre el álbum.
- Izquierda: las 10 categorías con su contador (3/13).
- Derecha: tarjetas de los personajes. Los encontrados enseñan el nombre y si Sans ya te lo ha contado
  (✔ Contado / Pendiente). Los que no has encontrado salen como `???`.
- Abajo: detalle del personaje elegido. Si Sans ya te lo ha contado, aquí se relee su dato curioso.
- Barra de progreso arriba, rueda del ratón para desplazarte, K o Esc para cerrar.

## Cómo compilarlo
1. Descarga el MDK oficial de NeoForge para 1.21.1 (ModDevGradle) o usa el proyecto de uno de tus mods.
2. En el MDK, borra las clases de ejemplo (`src/main/java/com/example/...`) y la carpeta `src/main/templates`
   (para que no choque con mi `neoforge.mods.toml`). En `gradle.properties` pon `mod_id=secretos_sans`.
3. Copia la carpeta `src/` de este zip encima de la del MDK.
4. Ejecuta `./gradlew build` (Java 21). El mod queda en `build/libs/`.
5. Pon el .jar en `mods/` del **servidor y de los jugadores** (el servidor manda los datos y el cliente dibuja la pantalla).

## Antes de compilar
- Los textos de tus amigos (Simio, Chopo, Roc, Getus, MonsterJosu, José Luis) están como hueco en
  `src/main/resources/assets/secretos_sans/secretos.json` (campo `dato`). Escríbelos ahí.
- Si añades personajes nuevos, añádelos también a ese JSON (id, nombre, categoría y dato).

## Importante con KubeJS
El script nuevo `sans_secretos.js` ya no trae el álbum de cofre ni el comando `/secretos`:
ahora lo da el mod. Si dejas la versión vieja del script, los dos intentarán registrar `/secretos`.
