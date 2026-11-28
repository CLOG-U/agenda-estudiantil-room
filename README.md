# Agenda estudiantil con Room

Aplicación Android para organizar entregas por materia. Permite crear, editar, marcar como completada y eliminar cada entrega. La lista se puede filtrar por estado e incluye un contador de progreso. Room guarda el título, la materia, las notas y el estado en `agenda.db` en el dispositivo, por lo que pueden consultarse sin conexión después de cerrar la aplicación.

## Cómo funciona

| Componente | Responsabilidad |
| --- | --- |
| `Delivery` | Define una fila en la tabla `deliveries` con una clave primaria autogenerada. |
| `DeliveryDao` | Inserta, edita y elimina entregas. Expone la consulta de la lista como `Flow`. |
| `AgendaDatabase` | Abre una instancia de Room por proceso y la vincula con el archivo `agenda.db`. |
| `AgendaViewModel` | Ejecuta las escrituras en corrutinas y expone la lista como `StateFlow`. |
| `AgendaScreen` | Observa el estado desde Compose, muestra las entregas y envía las acciones al ViewModel. |

Cuando el usuario guarda un cambio, el DAO escribe en SQLite mediante Room. Room vuelve a emitir la lista y Compose actualiza la pantalla. Al abrir de nuevo la app, la consulta inicial lee las filas guardadas en el archivo.

## Abrir y compilar

1. Abre la carpeta del proyecto en Android Studio. Selecciona JDK 17 o el JDK integrado compatible y asegúrate de tener instalado el SDK de Android 35.
2. Deja que Gradle sincronice las dependencias. La primera sincronización requiere Internet.
3. Ejecuta la configuración `app` en un emulador o teléfono con Android 7.0 (API 24) o posterior.

En Windows, puedes compilar con `gradlew.bat :app:assembleDebug`. En macOS y Linux usa `./gradlew :app:assembleDebug`.

## Comprobar la persistencia

1. Crea dos entregas de materias distintas y completa una de ellas.
2. Edita las notas de una entrega y anota el total de pendientes y completadas.
3. Ve a **Ajustes → Aplicaciones → Agenda estudiantil → Forzar detención**. Abre la app de nuevo.
4. Verifica el título, la materia, las notas, el estado y el contador. Elimina una entrega, vuelve a forzar la detención y comprueba que siga eliminada.

La prueba instrumentada `AgendaPersistenceTest` cubre la creación, la edición, el cambio de estado y la eliminación mientras cierra y vuelve a abrir una base de datos en disco. Con un emulador o teléfono conectado, ejecútala con `gradlew.bat :app:connectedDebugAndroidTest` en Windows o `./gradlew :app:connectedDebugAndroidTest` en macOS y Linux.

## Referencias

- [TaskAppRoom](https://github.com/ElkinDelgado25/TaskAppRoom), ejemplo revisado para la actividad. Guarda tareas de forma reactiva con Room, un DAO, un repositorio y un ViewModel. Su README usa `gradlew`, aunque el árbol revisado no incluye el Wrapper. Esta agenda incorpora el Wrapper, agrega materia y edición de entregas, y usa una prueba automatizada para verificar el guardado en disco.
- [Cómo conservar datos con Room](https://developer.android.com/codelabs/basic-android-kotlin-compose-persisting-data-room?hl=es-419), Android Developers.
