# Barix

[English](README.md) · [Português](README.pt-BR.md) · **[Español](README.es.md)**

<p align="center"><img src="docs/assets/preview.gif" width="280" alt="Barix: pantallas de resultado de lectura para entrada válida, ya usada e inválida"></p>

Aplicación Android nativa (Kotlin + Jetpack Compose) para el control de acceso a eventos. La portería escanea el código QR de la entrada y la app decide en el momento, incluso sin conexión, si la entrada es válida, ya usada o inválida. Las lecturas se guardan en una cola local y pueden sincronizarse cuando vuelve la red.

Estado: MVP de demostración. No es un producto listo para eventos reales. Barix es el nombre del producto; el repositorio y el paquete Android conservan los identificadores `portaria` / `app.portaria`.

## Qué funciona

- Validación sin conexión de la entrada por QR firmado (`PTR1`) con HMAC-SHA256 truncado (80 bits) y comparación en tiempo constante.
- Decisión de lectura: VÁLIDA, YA USADA (muestra primera lectura/portería) o INVÁLIDA (motivo).
- Debounce de 3 segundos para el mismo QR (sin generar intento).
- Cola local (Room) de eventos inmutables para sincronización idempotente.
- Resolución de conflicto sin conexión entre dos porterías: gana el menor timestamp; desempate por id de la portería; la lectura perdedora pasa a `DUPLICATE_LATE` (preservada en auditoría).
- Lista del día con búsqueda sin acentos ni mayúsculas (nombre, e-mail y código), filtros por estado/tipo, check-in manual con motivo, deshacer entrada con PIN de supervisor, walk-in en la puerta, contadores y exportación CSV.
- Interfaz: grafito industrial (`#0B0E13`) con azul señal (`#0EA5E9`) en el tema oscuro y cerúleo profundo (`#0369A1`) en el claro; verde/ámbar/rojo solo en veredictos, siempre con palabra e icono. Barra superior con evento activo, aforo e indicador de sync; cuatro pestañas (Leer · Lista · Informe · Ajustes); Ajustes divididos en Operación, Evento y CSV y Sync; Modo Exprés, linterna, sonido/vibración por veredicto, reducción de movimiento. Saira, Saira Condensed y Spline Sans Mono embebidas, 100% sin conexión.
- Eventos: evento activo con ocupación, cerrados y creación en 3 pasos (datos, cupos por tipo, importación CSV de invitados) guardada en el dispositivo; cerrar/reabrir evento; informe con ocupación por tipo, curva por hora, Portería A × B, CSV de invitados y de auditoría; línea de tiempo con auditoría de conflictos (`DUPLICATE_LATE`).
- Login con teclado numérico propio y elección Portería A/B; PIN del equipo cambiable en Ajustes y restaurable por el supervisor.
- Fuente remota simulada en la app (latencia/falla inyectables) y servidor de demostración opcional en `tools/`.
- Inglés (por defecto), portugués (Brasil) y español, seleccionables en Ajustes.
- Los CSV exportados llevan cabecera del emisor (evento, puerta, hora) y un código de integridad `BX-XXXX-XXXX`.
- Importación CSV de invitados en el evento activo (se omiten duplicados por nombre y e-mail).

## Qué no es

- No integra con taquilla real, pago ni emisión de entradas para venta.
- No usa evento real, datos reales ni claves reales.
- No depende de Play Services para la lectura de QR (ML Kit bundled).

## Pantallas

| Lectura | Entrada permitida | Ya usada | Inválida |
| --- | --- | --- | --- |
| <img src="docs/screenshots/scan_es_dark_100.png" alt="Pantalla de lectura en español, tema oscuro" width="170"> | <img src="docs/screenshots/result_valid_es_dark_100.png" alt="Resultado de entrada permitida en español, tema oscuro" width="170"> | <img src="docs/screenshots/result_already_used_es_dark_100.png" alt="Resultado de entrada ya usada en español, tema oscuro" width="170"> | <img src="docs/screenshots/result_invalid_es_dark_100.png" alt="Resultado de entrada inválida en español, tema oscuro" width="170"> |

## Tecnología

Kotlin 2.2.21 · Jetpack Compose + Material 3 (Compose BOM 2026.02.00) · Room 2.8.4 · DataStore 1.2.1 · CameraX 1.5.3 · ML Kit Barcode Scanning 17.3.0 (bundled) · WorkManager 2.11.1 · kotlinx-coroutines 1.10.2 · kotlinx-serialization 1.9.0 · Android Gradle Plugin 8.13.2 · Node.js (`qrcode` 1.5.4). minSdk 26, compileSdk 36, targetSdk 36, build-tools 36.0.0.

## Requisitos

- Java 17
- Android SDK con plataforma 36 y build-tools 36.0.0
- Node.js 24+ (solo para las herramientas de demostración en `tools/`)

## Inicio rápido

```bash
cd tools
npm install
npm run generate
```

Salida esperada:

```text
Generated 240 tickets
Event: Gala Night — Barix Demo 2026 (EVT-DEMO-2026)
Output: tools/out
Files: demo-event.json (gitignored, contains demo key), demo-event-public.json, tickets.html
Demo PIN: 2468
Supervisor PIN: 1357
```

Abrir `tools/out/tickets.html`, compilar e instalar el APK de debug (ver Pruebas), entrar con el PIN de demostración impreso por el generador y apuntar la cámara a un QR.

## Entradas de demostración

El generador crea 240 invitados ficticios en `tools/out/` (gitignored):

- `demo-event.json`: evento ficticio con 240 invitados y clave de demostración local.
- `demo-event-public.json`: manifiesto sin clave.
- `tickets.html`: página para imprimir o mostrar en pantalla con los QR.

El QR usa la misma codificación de la app (`PTR1.<eventId>.<ticketId>.<type>.<signature>`, firma Base32 URL-safe sin padding).

PIN de demostración: `2468`. PIN de supervisor: `1357` (solo demostración).

## Cómo probar la lectura sin dispositivo

1. Generar las entradas (`npm run generate`).
2. Abrir `tools/out/tickets.html` en el navegador.
3. Ejecutar la app en un dispositivo o emulador Android e iniciar sesión con el PIN de demostración `2468`, operador y portería.
4. Apuntar la cámara a un QR de la página.

Sin dispositivo ni emulador en este entorno, la validación se hizo con pruebas JVM del dominio y con la prueba de compatibilidad cruzada del vector fijo (Kotlin + Node).

Servidor de sincronización de demostración (opcional, dos porterías):

```bash
cd tools
npm run serve
# http://localhost:8787/health
```

El servidor escucha en el puerto `8787` por defecto (modificable con `PORT`) y expone `GET /health`, `GET /event` y `POST /sync`; el almacenamiento es solo en memoria.

## Qué se valida

| Regla | Cubierta por |
| --- | --- |
| Códec de la entrada `PTR1`: evento, entrada, tipo o firma adulterados son rechazados; clave incorrecta es rechazada; padding, caracteres inválidos y tamaños incorrectos son rechazados | `domain/src/test/.../TicketCodecTest.kt` |
| Kotlin y Node generan el mismo token y la misma firma para un vector fijo | `CrossCompatTest.kt` + `tools/vector.json` |
| Dos porterías leen la misma entrada sin conexión: gana el menor timestamp, el empate decide por el id de la portería, la perdedora pasa a duplicada tardía | `domain/src/test/.../SyncResolverTest.kt` |
| La sincronización es idempotente, reintenta con backoff limitado y avisa desvío de reloj | `domain/src/test/.../SyncCoordinatorTest.kt` |
| Check-in manual y deshacer exigen motivo; deshacer exige el PIN del supervisor; toda acción es auditada | `domain/src/test/.../DomainRulesTest.kt` |
| La búsqueda ignora acentos y mayúsculas | `domain/src/test/.../DomainRulesTest.kt` |
| Los colores mantienen contraste WCAG AA | `app/src/test/.../ContrastTest.kt` |

## Verificar una exportación

El código son los 8 primeros dígitos hexadecimales del SHA-256 del archivo sin su propia línea:

```bash
grep -v '^# integrity,' invitados.csv | sha256sum | cut -c1-8
```

Compare (sin distinguir mayúsculas e ignorando `BX-` y el guion) con la línea `# integrity`. Detecta ediciones; no es una firma, porque cualquiera puede recalcularlo.

## Pruebas

Dominio (JVM):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :domain:test
```

Herramientas (Node):

```bash
cd tools
npm test
```

App (JVM, sin emulador):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:testDebugUnitTest
```

Lint:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:lintDebug
```

APK debug:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:assembleDebug
```

`make check` ejecuta las pruebas de dominio, las pruebas unitarias de la app, el lint y las pruebas de las herramientas con el mismo límite de memoria. El CI (`.github/workflows/ci.yml`) ejecuta los pasos de Gradle y publica el APK de debug como artefacto.

## Estructura

- `domain/`: reglas puras Kotlin (códec, validación, decisión de lectura, debounce, sync, CSV).
- `app/`: app Android (Compose, Room, DataStore, CameraX, ML Kit).
- `tools/`: generador de entradas de demostración, página HTML de QR y servidor de sync de demostración opcional.
- `docs/`: especificación, revisión, progreso, decisiones, recurso de vista previa y capturas de pantalla.
- `design/`: sistema visual.
- `site/`: página estática de vitrina y sus recursos.

## Limitaciones conocidas

- No probado en cámara real, dispositivo físico ni emulador en este entorno.
- Rendimiento de lectura de QR en cámara real no medido.
- La ejecución en segundo plano de WorkManager y la sincronización entre dos dispositivos físicos no se probaron.
- Paparazzi 1.3.5 era incompatible en este entorno; las capturas JVM en `docs/screenshots/` se generaron con Paparazzi 2.0.0-alpha02 (`recordPaparazziDebug`), con un placeholder neutro en lugar del preview de la cámara (ver `docs/revisao.md`).
- El servidor de sync en `tools/` es solo una demostración en memoria.

## Documentación

- [docs/ESPECIFICACAO.md](docs/ESPECIFICACAO.md) — especificación del producto
- [docs/decisions.md](docs/decisions.md) — decisiones y referencias
- [docs/revisao.md](docs/revisao.md) — informe de verificación y mediciones
- [docs/progresso.md](docs/progresso.md) — registro de progreso y rutas de las capturas
- [design/design-system.md](design/design-system.md) — sistema visual de Barix
- [CHANGELOG.md](CHANGELOG.md) · [LEGAL.md](LEGAL.md) · [SECURITY.md](SECURITY.md) · [CONTRIBUTING.md](CONTRIBUTING.md)
- [site/index.html](site/index.html) — página estática de vitrina

## Licencia

[MIT](LICENSE) © Barix contributors
