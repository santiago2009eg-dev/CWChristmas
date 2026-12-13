# CWChristmas — CRAFTWARMC CHRISTMAS 2026 🎄

Calendario navideño de recompensas diarias para **CRAFTWARMC NETWORK**.
13 regalos, del **13 al 25 de diciembre de 2026**. El día 25 entrega el rango temporal **NAVIDAD** (7 días) con LuckPerms.

## Cómo obtener el .jar (GitHub Actions)

1. Sube **todo el contenido de esta carpeta** a tu repositorio (rama `main`), incluyendo `.github/workflows/build.yml`.
2. Entra a **Actions** → abre la ejecución más reciente.
3. Descarga el `.jar` de dos sitios:
   - **Abajo, en "Artifacts"** → `CWChristmas` (un .zip que contiene el .jar).
   - **Releases** (columna derecha de la pestaña *Code*) → en *Assets*.

Compilar a mano: `mvn clean package` (Java 17 + Maven) → `target/CWChristmas-1.0.0.jar`.

## Instalación en el servidor

1. Requisitos: Spigot/Paper **1.20+** y **Java 17**. Para el rango: **LuckPerms**.
2. Copia el .jar a `plugins/` y reinicia.
3. Edita `plugins/CWChristmas/rewards.yml` y cambia los comandos de ejemplo
   (`eco give`, `terracoins give`, `crate key give`) por los de tus plugins reales.
4. `/cwchristmas reload` para aplicar cambios (no hace falta recompilar).

### Rango NAVIDAD (LuckPerms)
- Por defecto el plugin **crea el grupo `navidad`** si no existe (con prefijo `&c&l[NAVIDAD] `).
- Dale los permisos que quieras: `/lp group navidad permission set <permiso> true`
- Se entrega como grupo **temporal** (7 días). LuckPerms lo retira solo al vencer y
  **no toca los rangos permanentes** del jugador.
- Cada jugador lo recibe una sola vez (registro en `data.yml`).

## Comandos y permisos

| Comando | Descripción | Permiso |
|---|---|---|
| `/navidad` (alias `/christmas`) | Abre el calendario | `cwchristmas.use` (todos) |
| `/cwchristmas reload` | Recarga la configuración | `cwchristmas.admin` |
| `/cwchristmas give <jugador> <día> [force]` | Entrega una recompensa (el jugador debe estar conectado) | `cwchristmas.admin` |
| `/cwchristmas reset <jugador>` | Reinicia su calendario (y su registro del rango) | `cwchristmas.admin` |
| `/cwchristmas setday <día\|off>` | Fuerza el día activo para pruebas | `cwchristmas.admin` |
| `/cwchristmas info <jugador>` | Días reclamados y estado del rango | `cwchristmas.admin` |

> ⚠️ `setday` afecta a **todos** los jugadores y se guarda aunque reinicies. Úsalo para probar y apágalo con `/cwchristmas setday off`.

## Archivos de configuración
- `config.yml` — fechas, zona horaria, rango, diseño del menú, sonidos y partículas.
- `messages.yml` — todos los mensajes y textos del menú.
- `rewards.yml` — recompensa de cada día (comandos, objetos, sorpresa al azar, rango).
- `data.yml` — registros de reclamación (lo genera el plugin; no lo edites con el servidor encendido).

## Cómo funciona la seguridad
- Cada día se desbloquea a las 00:00 de `America/Mexico_City` (se valida con la hora del servidor).
- Solo se puede reclamar **el día de hoy**; los días perdidos no se recuperan.
- El día se marca y se **guarda en disco antes** de entregar el premio → reiniciar o reconectar no permite repetirlo.
- Si LuckPerms falla al dar el rango, el regalo del 25 **no se consume** y puede reintentarse.
- El menú está protegido: no se pueden sacar ni mover objetos (clics, arrastre, shift, teclas numéricas).
