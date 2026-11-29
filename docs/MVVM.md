# Organización MVVM de Work.Co

La separación se aplica a todo el flujo de la aplicación. Las Activities muestran el estado y envían las acciones del usuario; los ViewModel validan y coordinan; los repositorios consultan o modifican Firebase y convierten sus respuestas a objetos del proyecto.

## Ubicación de las clases

La raíz de los paquetes es `app/src/main/java/cl/workco/app/`.

| Carpeta | Clases principales |
|---|---|
| `model` | `Proyecto`, `Perfil`, `Usuario`, `ListaProyectos`, `Comunidad`, `Validaciones`. |
| `view` | `BaseActivity`, `AutenticacionActivity`, las seis Activities de la aplicación y los dos adaptadores. |
| `viewmodel` | `SesionViewModel`, `AutenticacionViewModel`, `ProyectosViewModel`, `ProyectoFormViewModel`, `PerfilViewModel`, `ComunidadViewModel`. |
| `data` | `AuthRepositorio`, `ProyectoRepositorio`, `PerfilRepositorio`, `ComunidadRepositorio`, `ConexionRepositorio`, `ErroresFirebase`. |

`Resultado<T>`, `Receptor<T>` y `Suscripcion` son contratos de comunicación que evitan exponer las clases de Firebase fuera del acceso a datos. `FactoriaViewModel` crea los ViewModel e inyecta sus dependencias. `Evento<T>` entrega una sola vez los avisos y las acciones de cierre para que no se repitan al recrear una pantalla.

## Pantallas y responsabilidades

| Vista | ViewModel | Operaciones |
|---|---|---|
| `LoginActivity` y `RegistroActivity` | `AutenticacionViewModel` | Validar credenciales, evitar envíos simultáneos y autenticar. Ambas reutilizan la presentación de `AutenticacionActivity`. |
| `BaseActivity` | `SesionViewModel` | Consultar la sesión para navegar y cerrar sesión sin exponer Firebase a las vistas. |
| `MainActivity` | `ProyectosViewModel` | Escuchar proyectos propios, ordenar, mostrar estado de sincronización y eliminar. |
| `ProyectoFormActivity` | `ProyectoFormViewModel` | Cargar el proyecto, comprobar propietario, validar, conservar borrador e ID y guardar. |
| `PerfilActivity` | `PerfilViewModel` y `ProyectosViewModel` | Nombre, descripción, habilidades y listado de proyectos propios. Comparte la lógica de listado y eliminación con Inicio. |
| `ComunidadActivity` | `ComunidadViewModel` | Cargar proyectos y autores, excluir los propios y ordenar la lista. |

Ejemplo: al pulsar Guardar, la Activity envía la acción al ViewModel. Este valida el borrador y la conexión, pide el guardado al repositorio y publica los estados de espera, error o éxito. La Activity observa esos estados para actualizar los controles o cerrarse.

## Ciclo de vida y operaciones pendientes

- Los ViewModel se obtienen con `ViewModelProvider`, por lo que conservan el estado durante cambios de configuración como la rotación.
- Las vistas observan con su `LifecycleOwner`; las tareas de Firebase no almacenan referencias a Activities.
- Los listados y el perfil comienzan a escuchar en `onStart` y cancelan la suscripción en `onStop` y `onCleared`.
- Un contador de generación y el UID descartan respuestas de escuchas canceladas, cargas anteriores o sesiones que ya cambiaron.
- El formulario guarda el ID y los campos del borrador en `SavedStateHandle`. Al restaurarlo reutiliza el mismo ID. El bloqueo de envíos se conserva durante la rotación mientras vive el ViewModel.
- Las escrituras ya enviadas no se cancelan al salir de la pantalla. Después de terminar el proceso, no se garantiza restaurar una operación en curso ni su aviso de éxito; hay que comprobar el resultado del servidor.
- La descripción del perfil se guarda tras 800 ms sin escribir, al perder el foco y al salir. Los snapshots no sobrescriben el borrador modificado. Si hay otra escritura pendiente, salir envía también el último texto; solo la respuesta de la última solicitud actualiza el estado de guardado.
- Las habilidades mantienen el texto de entrada ante un error y se limpian al confirmar el guardado. El ViewModel valida duplicados y límites.
- Las credenciales no se guardan en el ViewModel ni en `SavedStateHandle`.

La interfaz sigue usando los mismos XML. `applicationId`, colección de proyectos y nombres de campos se conservan; el manifiesto apunta ahora a las Activities del paquete `view`.

## Reglas de Firestore

El `firestore.rules` existente permite leer y modificar únicamente proyectos del usuario autenticado. No incluye una regla para `usuarios/{uid}`. Por eso, con ese archivo publicado:

- Perfil no puede leer ni guardar su descripción o habilidades.
- Comunidad no puede consultar todos los proyectos ni leer los nombres de otros usuarios.

Esta reorganización conserva esas reglas. Antes de probar estas funciones se debe definir la política de lectura de los proyectos compartidos y de los perfiles, y publicar las reglas correspondientes. La limitación no se soluciona cambiando el paquete Java ni filtrando los resultados en pantalla.

## Verificación

Comprobaciones realizadas durante la reorganización:

- Análisis sintáctico de los 36 archivos Java, incluidos los tests, con el parser del JDK.
- Lectura de los 14 XML y comprobación de recursos `R`, imports locales, paquetes y clases declaradas en el manifiesto.
- Comprobación de que `view` y `viewmodel` no importan el SDK Firebase.
- Ejecución de los 12 métodos de prueba de `ViewModelsTest` mediante un ejecutor JVM local con sustitutos mínimos de Lifecycle, SavedStateHandle y los contratos de repositorio. Aprobaron todos. Esto comprueba la lógica de los ViewModel; no valida la implementación real de Lifecycle ni la integración Android/Firebase.
- Revisión del diff y conservación de los layouts, reglas, applicationId y exclusión de `google-services.json`.

Se intentó iniciar el wrapper de Gradle. El entorno no puede resolver `services.gradle.org` y no tiene Android SDK. Por tanto, no se ejecutaron `testDebugUnitTest`, `assembleDebug`, un emulador ni pruebas contra el proyecto Firebase real, y no se generó un APK.

Pruebas pendientes en Android Studio, con SDK y configuración Firebase:

1. Ejecutar `testDebugUnitTest` y `assembleDebug`.
2. Registrarse, iniciar sesión, cerrar sesión y volver a entrar.
3. Crear, editar y eliminar un proyecto. Girar la pantalla durante el guardado y comprobar que no se duplica.
4. Editar un borrador, girar la pantalla y comprobar título, descripción, categoría y estado seleccionado.
5. Cortar y recuperar internet para verificar caché, reintento y confirmación de escrituras.
6. Con reglas compatibles, probar descripción, cambios rápidos seguidos de salir, habilidades y comunidad con dos cuentas.

## Documentación de referencia

- [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel)
- [LiveData](https://developer.android.com/topic/libraries/architecture/livedata)
- [SavedStateHandle](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-savedstate)
- [Versiones de Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle)
- [Firebase Authentication](https://firebase.google.com/docs/auth/android/password-auth)
- [Escuchas de Cloud Firestore](https://firebase.google.com/docs/firestore/query-data/listen)
