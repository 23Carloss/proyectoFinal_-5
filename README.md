# Closet-Virtual
Aplicacion movil desarrollada en kotlin para digitalizar prendas, crear outfits, ver tus outifits de la semana o mes y ver outfits que compartan otras personas para poder agregarlos a tus favoritos

## Validación de la sincronización

- [x] Revisar la cola Room para conservar los cambios pendientes durante una descarga, mantener el orden por cuenta y retirar los IDs numéricos después de guardar las referencias nuevas.
- [x] Revisar el registro, la recuperación de sesión, el cierre de sesión y la copia de fotos al almacenamiento interno. Las escrituras actuales de Firestore omiten las imágenes y Android excluye la carpeta de fotos de sus respaldos.
- [x] Compilar las fuentes Kotlin con el compilador directo, comprobar los recursos XML de respaldo con AAPT2 y verificar en SQLite el orden de la cola y su separación por UID.
- [x] Correo electrónico/contraseña habilitado en Firebase Authentication, confirmado por el usuario.
- [x] El usuario confirmó que Firestore no muestra colecciones. Se omite la asignación manual de `ownerUid` para documentos antiguos.
- [ ] En **Firestore → Reglas**, pegar el contenido completo de `firestore.rules` y publicar. Crear datos de prueba desde la app antes de simular lecturas, actualizaciones y eliminaciones. Usar un documento privado de la cuenta A y repetir con el UID de una cuenta B. Para simular la creación, usar un ID nuevo.
- [x] Generar el APK de depuración con `:app:assembleDebug` desde Android Studio.
- [ ] Probar el APK actualizado en Android con dos cuentas.

### Alta y edición de prendas y outfits

- [x] Guardar el registro correcto por ID y confirmar en Room antes de cerrar el formulario. Si el guardado falla, mostrar el error y conservar el formulario abierto.
- [x] Guardar color, estampado, temporada y formalidad en el alta y la edición de prendas. La migración de Room 12 a 13 se comprobó en SQLite con una prenda existente.
- [x] Compilar la versión actualizada e iniciar la app en el emulador Pixel 8 Pro hasta la pantalla de acceso.
- [ ] Comprobar los cuatro recorridos en Android. Crear una prenda, editarla y confirmar que aparece una sola vez con el mismo ID. Crear un outfit con esa prenda, editar el color y las etiquetas, y confirmar que conserva su ID y sus prendas seleccionadas.
- [ ] Repetir en modo avión y verificar en Firestore que la reconexión actualiza los mismos documentos.

| Operación simulada | UID A | UID B |
| --- | --- | --- |
| Leer, actualizar o eliminar un documento privado de A | Permitir | Denegar |
| Crear un documento nuevo con `ownerUid` igual al UID de A | Permitir | Denegar |
| Cambiar `ownerUid` de A a B en un documento de A | Denegar | Denegar |
| Leer un outfit de A con `isPublic: true` | Permitir | Permitir |
| Leer, crear, actualizar o eliminar el perfil en `/users/<uid-de-A>` según exista o no | Permitir | Denegar |

1. Con conexión, registrar una cuenta de prueba A, crear una prenda y un outfit, y verificar que aparecen en Firestore con `ownerUid`.
2. Activar modo avión. Crear, editar y eliminar prendas y outfits, registrar un outfit diario y actualizar el perfil. Elegir una foto para una prenda, outfit y perfil. Cerrar y volver a abrir la app sin cerrar sesión. Comprobar que los cambios y las fotos siguen disponibles. Para consultar el registro diario tras reabrir, revisar la tabla `daily_outfits` con Database Inspector.
3. Recuperar la conexión. Verificar los cambios en las tres colecciones y en `users`. Comprobar que no se duplican documentos ni se guardan rutas `file://` o `content://`.
4. Para probar la separación de cuentas, dejar otro cambio pendiente en A, cerrar sesión sin conexión, reconectar e iniciar sesión con B. Verificar que el cambio solo se envía al volver a iniciar sesión con A.
5. Si se incorporan datos antiguos de prueba, completar su campo `ownerUid` y comprobar que la prenda aparece en una ruta UUID, que los outfits y el outfit diario llevan esa referencia y que el documento numérico desaparece.

El filtro **Explorar Outfits** usa los outfits públicos de la lista local. La búsqueda de outfits de otras cuentas en Firestore queda pendiente como función de producto. Las fotos se conservan en el dispositivo donde se guardaron.
