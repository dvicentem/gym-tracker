# TODO — Gym Tracker

Plan original en 5 hitos. Verificado de extremo a extremo con dos emuladores emparejados
(teléfono + reloj), no solo compilando.

## Hito 1 — Data layer + CRUD en teléfono ✅

Room completo (rutinas/ejercicios), pantallas móvil (`RoutineListScreen`, `RoutineEditorScreen`,
`ExercisePickerSheet`). Probado: crear rutina, persiste en la lista.

## Hito 2 — Esqueleto del reloj con datos hardcodeados ✅

Módulo `wear` con Wear Compose: `RoutineSelectionScreen`, `ActiveWorkoutScreen`,
`WorkoutSummaryScreen`. Bugs corregidos en emulador: `ScalingLazyColumn` en vez de `Column` (recorte
en pantalla redonda), estado `isFinished` sobrescrito en `ActiveWorkoutViewModel`.

## Hito 3 — Sincronización real teléfono→reloj ✅

Módulo `sync` (DTOs, `SyncCodec`, `SyncPaths`, `RoutineSyncSender`), usando `DataClient`/`MessageClient`
directamente en vez de Horologist. `RoutineSyncListenerService` en el reloj, con upsert de
`ExerciseEntity` antes de la rutina (FK). Confirmado con emuladores emparejados vía Android Studio.

## Hito 4 — Registro de sesión + envío reloj→teléfono ✅

DAO/repositorio de sesiones. Cada serie se persiste inmediatamente en Room del reloj (sobrevive a
reinicio a mitad de entreno). Al finalizar, se envía la sesión (mecanismo simplificado en Hito 6, ver
más abajo); `SessionResultListenerService` la guarda en el teléfono con `originDevice = "watch"`.
Confirmado con mismo `sessionId` en ambas bases de datos.

## Hito 5 — Tests unitarios ✅

Infraestructura de test añadida desde cero (no existía nada en el catálogo ni `testImplementation`
alguno): `junit` y `kotlinx-coroutines-test` en `gradle/libs.versions.toml`. Saneado numérico del
editor de rutina extraído de `ExerciseRow` a `app/.../ui/editor/NumericInputSanitizers.kt` (funciones
top-level puras) y cubierto por `NumericInputSanitizersTest` (JUnit4 plano). Máquina de estados de
`ActiveWorkoutViewModel` cubierta por `ActiveWorkoutViewModelTest` con un `FakeSessionDao` en memoria
(sin Robolectric ni emulador — `SessionDao` no tiene tipos de Android en su firma) y
`kotlinx-coroutines-test` (`runTest`) para el `init` que lanza corrutina. Verificado que los tests
protegen de verdad: se revirtió temporalmente el `.take(2)` y el `exerciseIndex++` de
`advanceToNextExercise` y ambos tests fallaron como se esperaba, antes de restaurar el comportamiento.
`CLAUDE.md` actualizado con el comando `./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest`.

Fuera de alcance (deliberado): cobertura de UI Compose (altura/centrado de chips, auto-scroll real en
pantalla) — requeriría `androidTestImplementation("androidx.compose.ui:ui-test-junit4")` +
`ui-test-manifest` y `wear/src/androidTest` con emulador o Robolectric-Compose, coste notablemente
mayor. El test de la máquina de estados ya protege indirectamente la condición que dispara el
auto-scroll (los cambios de `exerciseIndex`).

## Hito 6 — Casos límite: reloj y teléfono desconectados durante el entreno ✅

Se asume la desconexión como caso *normal*, no raro (el entreno ocurre lejos del teléfono).
`SessionSyncSender` (reloj→teléfono) pasa a usar solo `DataClient.putDataItem`, igual que
`RoutineSyncSender`, quitando el camino `MessageClient`/`NodeClient` que no aportaba nada estando
desconectado y que además causaba duplicación de series cuando sí había conexión al terminar (mensaje

+ DataItem llegando ambos). Bug de raíz corregido en `SessionSetLogEntity.id`: pasa de
   `UUID.randomUUID()` a una clave determinista `sessionId:exerciseId:setNumber`, así que reaplicar la
   misma serie (redelivery del Data Layer, reintento futuro, o volver atrás y corregir una serie) hace
   `REPLACE` en vez de duplicar — cubierto por `SessionSetLogEntityTest` y `SessionRepositoryTest` en
   `:data` (primeros tests de ese módulo). `SessionResultListenerService` borra el `DataItem` tras
   aplicarlo para no acumularlos sin límite. `WorkoutSummaryScreen` deja claro que el guardado es local y
   la sincronización con el teléfono es automática en cuanto haya conexión.

Adicionalmente, las sesiones ya no se quedan para siempre en el Room del reloj: el teléfono, tras
aplicar una sesión, escribe un `DataItem` de confirmación en `/session-acks/{sessionId}` (nuevo
`SyncPaths.SESSION_ACK_PREFIX`, sin sender dedicado — se envía directamente desde
`SessionResultListenerService`, igual que el borrado del `DataItem` de entrada). El reloj lo recibe en
el nuevo `wear/.../sync/SessionAckListenerService`, borra su copia local
(`SessionRepository.deleteSession`, `CASCADE` sobre las series) y borra el propio ack tras procesarlo.
Es idempotente (borrar una sesión ya borrada es un no-op) — cubierto por los nuevos casos en
`SessionRepositoryTest`.

## Hito 7 — Historial de sesiones en el teléfono ✅

Versión mínima: nueva `SessionDao.observeAll()`/`SessionRepository.observeAll()` (`Flow`, ordenado por
`startedAt DESC`, mismo patrón que `RoutineDao.observeAll()`). Nueva `SessionHistoryScreen` +
`SessionHistoryViewModel` en `app/.../ui/history/`, accesible desde un icono en la `TopAppBar` de
`RoutineListScreen`, mostrando por sesión el nombre de la rutina, fecha/hora de inicio y duración
(sin fecha/hora de fin). Formateo (`formatStartedAt`/`formatDuration`) extraído a
`SessionHistoryFormatting.kt` como funciones puras, cubierto por `SessionHistoryFormattingTest`
(verificado revirtiendo temporalmente el cálculo de horas y comprobando que el test falla). Sin
paginación de momento (ver Hito 8).

## Hito 8 — Pulido (pendiente)

### Buenas prácticas (calidad/robustez), por coste-beneficio

- [ ] Estados vacíos/error adicionales — coste bajo, mejora inmediata de UX

### UX del reloj — hallazgos en dispositivo físico (Samsung Watch 7)

- [x] Ajustar el scroll inicial de `ActiveWorkoutScreen` al mostrar un nuevo ejercicio — hoy el primer texto (nombre del ejercicio) queda casi a mitad de pantalla, debería quedar más arriba
- [x] Al completar una serie, hacer scroll para que el título del ejercicio siguiente sea visible (ya sea la siguiente serie del mismo ejercicio o la primera serie del ejercicio siguiente) — en general, revisar la posición de scroll por defecto de `ScalingLazyColumn` en cada cambio de vista
- [ ] La pantalla se apaga demasiado rápido durante el entreno y el reloj vuelve a la esfera de inicio inmediatamente — revisar `Wearable`/ambient mode y si hace falta mantener la pantalla encendida (`Screen.keepScreenOn` o el ambient mode de Wear Compose) mientras la app está activa
- [ ] A veces, al volver a la app tras salir de ella, la app no responde — investigar causa (posible problema de lifecycle/estado tras `onStop`/`onDestroy` tratado, o bloqueo en corrutina/sync)
- [x] Los botones +/- de peso en `ActiveWorkoutScreen` incrementan/decrementan siempre en pasos de 2.5 kg — cambiar a un paso variable según el rango: de 0 a 10 kg valores enteros (paso 1), de 10 a 40 kg pasos de 2.5 aproximando siempre al multiplo mas cercano de 2.5, y de 40 kg en adelante paso 5 y siendo múltiplos de 5. Decisión sobre el cruce de rango en el límite de 10 kg (el único ambiguo: 40 kg ya cae limpio en ambos lados): al bajar desde 10 kg exactos, se salta directamente a valores enteros (10 → 9), en vez de dar un paso de 2.5 (10 → 7.5)

### Funcionalidad, por coste-beneficio

- [ ] Paginación del historial de sesiones — de momento carga todas de golpe (`observeAll()`); con uso diario sin límite crecerá sin control, solución estándar sería Paging 3 + `PagingSource` de Room
- [ ] Fecha/hora de fin de sesión en el historial (hoy solo se muestra inicio + duración)
- [x] Detalle de series/ejercicios por sesión en el historial (los datos ya existen en `session_set_logs`)
- [ ] Filtros/búsqueda y borrar sesión desde el historial
- [ ] Ciclo de vida de la sesión activa en el reloj — hoy `ActiveWorkoutViewModel` genera un `sessionId` nuevo en su constructor cada vez que se entra en `ActiveWorkoutScreen`, así que cerrar la app (o simplemente perder el foco y volver a `RoutineSelectionScreen`) abandona en Room, sin terminar ni sincronizar, cualquier sesión en curso, y reabrir la app arranca otra sesión nueva sin más. Cambiar a: (1) como mucho una sesión abierta (`finishedAt IS NULL`) a la vez — `SessionRepository`/Room necesitan una forma de consultar "la sesión abierta actual" en vez de que cada entrada a la pantalla cree la suya; (2) botón "Cerrar sesión" al final de `ActiveWorkoutScreen` para cerrarla explícitamente en cualquier momento, no solo al terminar la rutina; (3) cierre automático al completar la última serie del último ejercicio — hoy eso solo navega a `WorkoutSummaryScreen`, que además exige pulsar "Finalizar" para marcarla terminada (`WorkoutSummaryViewModel.finishAndSend`) y enviarla al teléfono, así que decidir si ese paso pasa a ser automático también; (4) si se reabre la app con una sesión abierta pendiente, `RoutineSelectionScreen` debe preguntar "continuar entreno" o "cerrar sesión y empezar una nueva" en vez de ir directo a la lista de rutinas
- [ ] Entrada por corona rotatoria en el reloj — API de Wear Compose acotada, mejora de UX de entrada
- [ ] Importar rutina desde archivo (CSV o JSON) en el teléfono — requiere parsing/validación y nueva UI de importación
- [ ] Soporte para sensores de frecuencia cardíaca durante el entreno en el reloj — API de hardware nueva, permisos runtime, posible esquema Room y DTO de sync nuevos

## Hito 9 — Flujo de pull requests ✅

El remoto es `dvicentem/gym-tracker` en GitHub y la rama principal es `main`. GitHub Actions
(`.github/workflows/tests.yml`) ejecuta los tests de `data`, `app` y `wear` en cada pull request y en
cada push a `main`; si algo falla, los informes quedan adjuntos a la ejecución.

- [x] Crear el remoto en GitHub y añadirlo como `origin`
- [x] Crear la rama `main` y hacer el primer push
- [x] Ejecutar los tests en cada pull request con GitHub Actions

## Hito 10 — No perder ningún entreno (en curso)

- [x] Sincronizar una rutina ya no quita sus ejercicios de las demás rutinas del reloj, y volver a guardar una rutina ya no desvincula sus sesiones anteriores: `@Upsert` en vez de `REPLACE`, que en SQLite borra la fila y dispara las acciones de las claves foráneas. Cubierto por `RoutineRepositoryTest`, sobre una base de datos real con Robolectric
- [x] Un entreno cuya rutina ya se ha borrado se guarda en el teléfono sin enlace a ella, con su nombre y todas sus series (`SessionDao.applySyncedSession`). Antes la clave foránea rechazaba la sesión entera. Cubierto por `SyncedSessionTest`
- [x] Un entreno se puede terminar en el reloj se llame como se llame la rutina: la ruta al resumen solo lleva el id de la sesión y el nombre se lee de Room. Antes, un nombre con «/» o vacío cerraba la app al completar la última serie, sin enviar la sesión. Cubierto por `WearNavHostTest`, que recorre entrenos completos en la navegación real
- [x] Un ejercicio repetido en una rutina conserva las series de cada repetición: cada serie guarda la posición del ejercicio en la rutina (`exerciseIndex`), que pasa a formar parte de su id, y el historial muestra cada repetición por separado. Esquema 1 → 2 con migración automática, probada con datos de la versión 1 en `GymDatabaseMigrationTest`
