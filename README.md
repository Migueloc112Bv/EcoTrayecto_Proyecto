# 🍃 EcoTrayecto - App de Movilidad Sostenible y Gamificación

**EcoTrayecto** es una aplicación móvil nativa para Android desarrollada en **Kotlin** y **Jetpack Compose**. Su objetivo principal es incentivar el uso de medios de transporte sostenibles (caminar, bicicleta, transporte público, etc.), registrando los trayectos del usuario, calculando la reducción de su huella de carbono (CO₂), otorgando recompensas mediante un sistema de gamificación y permitiendo competir en un ranking global de usuarios.

---

## 📱 Características Principales

- 🔐 **Autenticación e Identidad**: Registro e inicio de sesión seguro gestionado con **Firebase Authentication**.
- 🗺️ **Registro de Trayectos e Integración con Mapas**:
  - Selección interactiva de origen y destino utilizando **Google Maps SDK** y **Places Autocomplete API**.
  - Cálculo de distancias y tiempo estimado por modo de transporte (caminar, bicicleta, transporte público, automóvil).
- 💾 **Persistencia Local y Sincronización en la Nube (Offline-First)**:
  - Almacenamiento local mediante **Room Database**.
  - Sincronización bidireccional automática con **Cloud Firestore**.
- 🏆 **Gamificación y Logros**:
  - Sistema de puntos, niveles y estimación de huella de carbono ahorrada.
  - Desbloqueo de insignias y retos ecológicos.
- 📊 **Ranking Global**: Tabla de clasificación interactiva entre usuarios según su impacto ambiental.
- 📜 **Historial de Viajes**: Registro detallado de viajes realizados con métricas de sostenibilidad.
- 🔔 **Notificaciones Programadas**: Recordatorios y alertas locales impulsadas por **WorkManager**.

---

## 🛠️ Arquitectura y Tecnologías

La aplicación sigue los principios de **Clean Architecture** y el patrón **MVVM (Model-View-ViewModel)**.

### Tecnologías Utilizadas
- **Lenguaje:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Navegación:** Navigation Compose
- **Persistencia de Datos:** Room Database + KSP
- **Backend / Cloud:** Firebase Auth & Cloud Firestore
- **Mapas y Geolocalización:** Google Maps Compose SDK, Play Services Location
- **Tareas en Segundo Plano:** WorkManager
- **Asincronía:** Kotlin Coroutines & Flow
- **Pruebas:** JUnit 4 & Compose UI Testing

---

## 🚀 Requisitos e Instalación

### Prerrequisitos
- **Android Studio** Ladybug (o superior)
- **JDK 11** o superior
- Dispositivo Android o Emulador con **Android 10.0 (API level 29)** o superior
- Clave de API de **Google Maps** (Maps SDK for Android & Places API)

### Pasos para Ejecutar el Proyecto

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/Migueloc112Bv/EcoTrayecto_Proyecto.git
   cd EcoTrayecto_Proyecto
   ```

2. **Configurar las credenciales de Google Maps:**
   - Abre `app/src/main/AndroidManifest.xml`.
   - Reemplaza `YOUR_GOOGLE_MAPS_API_KEY` por tu API Key válida de Google Cloud Console:
     ```xml
     <meta-data
         android:name="com.google.android.geo.API_KEY"
         android:value="TU_API_KEY_AQUI" />
     ```

3. **Configurar Firebase:**
   - Asegúrate de contar con el archivo `google-services.json` correspondiente a tu proyecto de Firebase en el directorio `app/`.

4. **Compilar y Ejecutar:**
   - Abre el proyecto en Android Studio.
   - Sincroniza Gradle (`Gradle Sync`).
   - Ejecuta la aplicación en un emulador o dispositivo físico (`Shift + F10` o botón *Run*).

---

## 📂 Estructura del Proyecto

```
com.android.proyecto/
├── dblocal/          # Entidades Room y DAOs para almacenamiento local
├── models/           # Modelos de datos del dominio (Ruta, Viaje, Usuario, etc.)
├── notifications/    # WorkManager y receivers de notificaciones
├── repository/       # Repositorios (Auth, Firestore, Room, Mapas)
├── screens/          # Composables de pantallas (Inicio, Historial, Ranking, Perfil, etc.)
├── viewmodels/       # ViewModels que gestionan el estado UI y la lógica de negocio
├── MainActivity.kt   # Actividad principal e integración de la app
└── MainScaffold.kt   # Estructura principal de navegación y BottomBar
```

---

## 📄 Licencia

Este proyecto se desarrolló como parte de un proyecto académico / desarrollo personal. Todos los derechos reservados.
