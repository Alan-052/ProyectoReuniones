# System On Time — ProyectoReuniones

Aplicación móvil nativa para **Android** orientada a la organización centralizada de **reuniones empresariales con chat grupal en tiempo real**, gestión de grupos de trabajo, geolocalización GPS y adjuntos multimedia.

> **Contexto académico:** Proyecto final desarrollado en equipo en la Universidad Autónoma del Estado de México (CU UAEMéx Tianguistenco) para la unidad de aprendizaje *Programación Aplicada a Sistemas de Cómputo Móvil* (A–D 2026).

## Funcionalidades principales

- **Autenticación y roles:** registro, inicio y cierre de sesión con **Firebase Authentication**, con perfiles en Cloud Firestore (`usuario` / `admin`).
- **Chat general y por grupos en tiempo real:** mensajería instantánea con `addSnapshotListener`, creación/eliminación de grupos de trabajo y asignación de integrantes con buscador.
- **Gestión de reuniones y calendario:** calendario mensual, formulario con validaciones (fechas no pasadas, hora de fin posterior a inicio y detección de traslapes/empalmes), vista de detalle y eliminación por administrador o creador.
- **Multimedia:** captura desde cámara o selección desde galería con vista previa y carga a **Firebase Cloud Storage** (`meeting_attachments/` y `chat_attachments/`).
- **Geolocalización GPS y mapas:** selector de ubicación nativo con **osmdroid** (mosaicos Esri World Street Map), botón *Mi GPS* con `LocationManager` y apertura de coordenadas en Google Maps desde el detalle.
- **Persistencia local:** capa **Room** preparada para caché local de reuniones (`meetings_cache`) y soporte sin conexión.

## Stack tecnológico

- **Lenguaje y UI:** Kotlin, Jetpack Compose, Material Design 3
- **Arquitectura:** MVVM (en evolución modular con `ViewModel`, `StateFlow` y corrutinas)
- **Backend y nube:** Firebase Authentication, Cloud Firestore, Firebase Cloud Storage
- **Persistencia local:** Room (SQLite)
- **Mapas y ubicación:** osmdroid + `LocationManager` (permisos en tiempo de ejecución)
- **Carga de imágenes:** Coil (`AsyncImage`)

## Estructura del proyecto

```text
├── app/
├── gradle/
├── CONFIGURACION_GRUPOS.md
├── firebase.json
├── firestore.rules
├── storage.rules
├── build.gradle.kts
└── settings.gradle.kts
```
## Requisitos y configuración
- Abrir el proyecto en Android Studio y sincronizar dependencias con Gradle.
- Crear un proyecto en Firebase Console, registrar la app Android y colocar tu propio archivo google-services.json dentro de app/.
- Habilitar Authentication (correo y contraseña), Cloud Firestore y Firebase Storage, y aplicar las reglas contenidas en firestore.rules y storage.rules.
- Compilar y ejecutar en emulador o dispositivo físico Android.

## Créditos

- Amairani García González
- Alan Salinas Pascual (@Alan-052)
- Héctor Rubén Martínez Reyes (@Hector-Ruben) — rol por confirmar
