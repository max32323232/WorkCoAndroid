# Work.Co Android

Aplicación Android en Java para organizar y compartir proyectos estudiantiles por institución educativa, con Firebase Authentication, Cloud Firestore e interfaz XML con Material Components.

## Arquitectura MVVM

| Paquete | Responsabilidad |
|---|---|
| [`model`](app/src/main/java/cl/workco/app/model) | Proyecto, perfil, usuario, resultados de listas y validaciones. |
| [`view`](app/src/main/java/cl/workco/app/view) | Activities, adaptadores y configuración de apariencia: muestran datos, recogen entradas y navegan. |
| [`viewmodel`](app/src/main/java/cl/workco/app/viewmodel) | Estado observable con LiveData, validaciones y coordinación de operaciones. |
| [`data`](app/src/main/java/cl/workco/app/data) | Repositorios de autenticación, proyectos, perfiles, comunidad y conectividad. |

Las pantallas envían acciones a los ViewModel y observan sus LiveData. Los repositorios encapsulan Firebase: las vistas y los ViewModel no reciben `Task`, `Query`, `DocumentSnapshot` ni `ListenerRegistration`.

`WorkCoApplication.java` se encuentra directamente en el paquete `cl.workco.app`. Restaura la apariencia y cierra cualquier sesión anterior al iniciar un nuevo proceso de la aplicación. La preferencia visual se gestiona en `view/Apariencia.java`.

## Funciones

- Registro e inicio de sesión con correo y contraseña mediante Firebase Authentication.
- Pantalla de acceso como punto de entrada y cierre de sesión desde Perfil.
- Creación, listado en tiempo real, edición y eliminación de proyectos propios.
- Proyectos con título, descripción, categoría, estado, institución de publicación y marca de favorito.
- Estado de caché, cambios pendientes y sincronización confirmada en el listado propio.
- Perfil con nombre editable, descripción con autoguardado, habilidades e institución educativa.
- Comunidad con proyectos de otras cuentas publicados en la institución seleccionada en el perfil.
- Botones con fondo, campos diferenciados y tarjetas con bordes en las vistas principales.
- Modos Sistema, Claro y Oscuro desde Perfil → Apariencia, con elección persistente en el dispositivo.

## Instituciones y visibilidad

1. Seleccionar y guardar una institución educativa en Perfil.
2. En Nuevo proyecto, elegir la institución donde se publicará. El formulario propone la del perfil y permite seleccionar otra.
3. Comunidad consulta únicamente los proyectos publicados en la institución del perfil y excluye los propios.
4. El propietario puede seguir administrando sus proyectos desde Mis proyectos, aunque los publique en otra institución o cambie la de su perfil.

La lista de instituciones se define en [`strings_perfil.xml`](app/src/main/res/values/strings_perfil.xml), en el recurso `instituciones_educativas`.

Los proyectos antiguos sin el campo `institucion` requieren asignarlo explícitamente al editarlos antes de aparecer en la comunidad correspondiente.

## Apariencia

En **Perfil → Apariencia** se puede elegir:

| Opción | Comportamiento |
|---|---|
| Sistema | Sigue el tema del teléfono. Es la opción predeterminada. |
| Claro | Mantiene la paleta clara. |
| Oscuro | Utiliza fondos oscuros y colores con contraste, conservando el verde de la aplicación. |

La app utiliza `Theme.Material3.DayNight.NoActionBar`, recursos en `res/values/` y `res/values-night/`, y `AppCompatDelegate` para aplicar el modo. La elección se guarda localmente con `SharedPreferences`; se conserva al cerrar sesión y al reiniciar la app, sin agregar campos en Firestore.

## Configuración

1. Abrir la carpeta del repositorio en Android Studio.
2. Instalar Android SDK Platform 36 y configurar JDK 17 para Gradle.
3. Registrar la app `cl.workco.app` en el proyecto Firebase correspondiente.
4. Colocar el archivo real `google-services.json` en `app/google-services.json`. Mantenerlo excluido de Git.
5. Habilitar Authentication con correo y contraseña y crear Cloud Firestore.
6. Publicar el contenido actualizado de [`firestore.rules`](firestore.rules) en la pestaña Reglas de Cloud Firestore, en el mismo proyecto Firebase utilizado por la app.
7. Sincronizar Gradle y ejecutar `app` en un emulador o dispositivo con API 23 o superior.
8. Iniciar sesión y guardar una institución en Perfil antes de publicar proyectos o consultar Comunidad.

## Reglas de Firestore

El archivo [`firestore.rules`](firestore.rules) contempla las colecciones `proyectos` y `usuarios`:

- Las operaciones requieren autenticación.
- Cada usuario puede crear y modificar únicamente su propio perfil en `usuarios/{uid}`.
- Las cuentas autenticadas pueden consultar perfiles por su identificador para mostrar los autores; no pueden listar todos los perfiles ni eliminarlos.
- Un proyecto puede leerse si pertenece al usuario o si su institución coincide con la guardada en el perfil del lector.
- Crear proyectos requiere una institución válida guardada en el perfil. Editarlos requiere además ser su propietario; eliminarlos requiere ser su propietario.
- Se validan los campos permitidos, los tipos, las longitudes, los estados y el propietario de cada proyecto.

El filtrado de Comunidad se realiza mediante una consulta por `institucion` y se complementa con las reglas del servidor. Publicar únicamente cambios de interfaz no actualiza las reglas de Firebase.

## Compilación y pruebas

Windows:

```bat
gradlew.bat testDebugUnitTest assembleDebug
```

macOS/Linux:

```sh
bash gradlew testDebugUnitTest assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`. Android Studio crea `local.properties` con la ruta del SDK del equipo.

El proyecto incluye 23 pruebas de lógica en [`ViewModelsTest.java`](app/src/test/java/cl/workco/app/viewmodel/ViewModelsTest.java), que cubren autenticación, sesiones, proyectos, borradores, perfil, habilidades e instituciones. La compilación y estas pruebas se completaron correctamente durante la preparación de las modificaciones.

La integración con el proyecto Firebase real debe comprobarse en un dispositivo o emulador: registro, inicio y cierre de sesión, edición del perfil, publicación, visibilidad entre instituciones, cambios de tema y recuperación de conectividad.

## Versiones fijadas

Java 17; AGP 8.13.2; Gradle 8.13; SDK mínimo 23; compileSdk/targetSdk 36; Material 1.13.0; AppCompat 1.7.1; Core 1.16.0; RecyclerView 1.4.0; Firebase BoM 34.7.0; google-services 4.4.4; Lifecycle ViewModel, LiveData y SavedState 2.9.4; JUnit 4.13.2 y Arch Core Testing 2.2.0.
