# Cambios de grupos en ProyReuniones

## Estructura en Cloud Firestore

- `groups/{groupId}`: `name`, `memberUids` (arreglo de UID de usuarios normales) y `createdAt`.
- `chatMessages/{messageId}`: ahora incluye `groupId`. El valor `general` identifica el chat general.
- `meetings/{meetingId}`: ahora incluye `groupId`. El valor `general` identifica las reuniones generales anteriores; los demás valores corresponden al ID del grupo.
- `users/{uid}` conserva `role` (`admin` o `usuario`). Las cuentas nuevas siguen creándose como `usuario`.

## Permisos

- Los administradores pueden crear/eliminar grupos y asignar o retirar usuarios normales.
- Los usuarios normales solo consultan los grupos cuyo `memberUids` contiene su UID.
- El chat general es visible para cualquier usuario autenticado.
- Los mensajes y reuniones de grupo requieren pertenecer al grupo (o ser administrador).

## Publicar reglas

Después de actualizar el proyecto, publica el contenido de `firestore.rules` en Firebase Console > Firestore Database > Rules. Sin estas reglas, la separación de grupos no queda protegida en el servidor.

## Compatibilidad con los datos anteriores

Al iniciar sesión un administrador, la aplicación marca como `groupId: "general"` los mensajes y reuniones antiguos que todavía no tengan ese campo. Así se conservan dentro del chat general y sus reuniones.

La caché local de Room se incrementó de versión y se recrea automáticamente si es necesario; los datos principales continúan en Firestore.
