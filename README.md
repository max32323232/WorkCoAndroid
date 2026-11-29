# Work.Co Android

Aplicación Android en Java para organizar proyectos estudiantiles, con Firebase Authentication, Cloud Firestore e interfaz XML con Material Components.

## Arquitectura MVVM

| Paquete | Responsabilidad |
|---|---|
| [`model`](app/src/main/java/cl/workco/app/model) | Proyecto, perfil, usuario, resultados de listas y validaciones. |
| [`view`](app/src/main/java/cl/workco/app/view) | Activities y adaptadores: muestran datos, recogen entradas y navegan. |
| [`viewmodel`](app/src/main/java/cl/workco/app/viewmodel) | Estado observable con LiveData, validaciones y coordinación de operaciones. |
| [`data`](app/src/main/java/cl/workco/app/data) | Repositorios de autenticación, proyectos, perfiles, comunidad y conectividad. |

Las pantallas envían acciones a los ViewModel y observan sus LiveData. Los repositorios encapsulan Firebase: las vistas y los ViewModel no reciben Task, Query, DocumentSnapshot ni ListenerRegistration.

La explicación por pantalla y las decisiones de ciclo de vida están en [docs/MVVM.md](docs/MVVM.md).

## Funciones

- Registro, inicio y cierre de sesión con correo y contraseña.
- Creación, listado en tiempo real, edición y eliminación de proyectos propios.
- Estado de caché, cambios pendientes y sincronización confirmada.
- Perfil con descripción de autoguardado y habilidades.
- Comunidad de proyectos de otras cuentas, si las reglas de Firestore lo permiten.

## Configuración

1. Abrir la carpeta del repositorio en Android Studio.
2. Instalar Android SDK Platform 36 y utilizar JDK 17 para Gradle.
3. Registrar la app `cl.workco.app` en el proyecto Firebase correspondiente.
4. Colocar su archivo real `google-services.json` en `app/google-services.json`. El archivo sigue excluido de Git.
5. Habilitar Authentication con correo y contraseña y crear Cloud Firestore.
6. Revisar las reglas de la base de datos antes de probar Perfil y Comunidad: el archivo `firestore.rules` incluido solo contempla proyectos propios y no permite acceder a `usuarios`. Esta restricción ya existía antes de reorganizar el código; consulta [la limitación documentada](docs/MVVM.md#reglas-de-firestore).
7. Sincronizar Gradle y ejecutar `app` en un emulador o dispositivo con API 23 o superior.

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

Hay 12 pruebas de lógica en [ViewModelsTest.java](app/src/test/java/cl/workco/app/viewmodel/ViewModelsTest.java). La validación realizada y lo que falta ejecutar en Android están detallados en [docs/MVVM.md](docs/MVVM.md#verificación).

## Versiones fijadas

Java 17; AGP 8.13.2; Gradle 8.13; SDK mínimo 23; compileSdk/targetSdk 36; Material 1.13.0; AppCompat 1.7.1; Core 1.16.0; RecyclerView 1.4.0; Firebase BoM 34.7.0; google-services 4.4.4. La reorganización añade Lifecycle ViewModel, LiveData y SavedState 2.9.4; JUnit 4.13.2 y Arch Core Testing 2.2.0 para las pruebas locales.
