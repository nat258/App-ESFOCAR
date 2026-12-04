# ESFOCAR App

Aplicación móvil Android desarrollada con Kotlin para apoyar el estudio y el repaso de contenidos de la Escuela de Formación de Carabineros (ESFOCAR). El proyecto presenta juegos y actividades tipo trivia para hacer el aprendizaje más interactivo y facilitar la revisión de temas.

> **Proyecto académico:** ESFOCAR App es un MVP educativo y no está conectado oficialmente con sistemas institucionales de Carabineros.

## Características

- Experiencia de estudio basada en preguntas y trivias.
- Juegos educativos para repasar contenidos.
- Pantallas de inicio de sesión y registro.
- Gestión de perfiles y diferentes tipos de usuarios.
- Administración de cuentas de estudiantes y profesores.
- Gestión y consulta de documentos de estudio en PDF.
- Almacenamiento local de datos.
- Interfaz moderna construida con Jetpack Compose.

## Tecnologías utilizadas

- **Kotlin** — lenguaje principal.
- **Android Studio** — entorno de desarrollo.
- **Jetpack Compose** — construcción declarativa de la interfaz.
- **Material Design 3** — componentes y diseño visual.
- **Navigation Compose** — navegación entre pantallas.
- **Room** y **SQLite** — persistencia local de datos.
- **KSP** — generación de código para Room.
- **Retrofit** y **Gson** — comunicación HTTP y procesamiento JSON.
- **Coil** — carga y visualización de imágenes.
- **Gradle Kotlin DSL** — configuración automatizada del proyecto.

## Requisitos

Antes de ejecutar el proyecto necesitas:

- **Android Studio** actualizado.
- **JDK 11** o una versión compatible.
- **Android SDK 37**.
- Un emulador o dispositivo físico con **Android 8.0/API 26** o superior.
- Conexión a Internet solo si se utilizan funciones que dependen de servicios remotos.

## Instalación y ejecución

### 1. Clonar el repositorio

Abre una terminal y ejecuta:

```bash
git clone https://github.com/nat258/App-ESFOCAR.git
cd App-ESFOCAR
```

### 2. Abrir el proyecto

1. Abre Android Studio.
2. Selecciona **Open** o **Abrir**.
3. Busca la carpeta `App-ESFOCAR` recién creada.
4. Espera a que Android Studio sincronice Gradle y descargue las dependencias necesarias.

### 3. Ejecutar la aplicación

Puedes utilizar cualquiera de estas opciones:

- Conecta un teléfono Android con la depuración USB habilitada.
- Crea un dispositivo virtual desde el **Device Manager** de Android Studio.
- Presiona el botón **Run** y selecciona `app` como configuración.

### 4. Compilar desde la terminal

En Linux o macOS:

```bash
./gradlew assembleDebug
```

En Windows:

```bat
gradlew.bat assembleDebug
```

El APK de prueba se generará en:

```text
app/build/outputs/apk/debug/
```

## Configuración opcional de servicios externos

El proyecto admite valores de Supabase definidos como variables locales. Si necesitas utilizarlos, crea o modifica el archivo `local.properties` en la raíz del proyecto y agrega:

```properties
SUPABASE_URL=TU_URL_DE_SUPABASE
SUPABASE_PUBLISHABLE_KEY=TU_CLAVE_PUBLICABLE
```

El archivo `local.properties` no debe subirse al repositorio porque puede contener datos locales o información privada.

> La aplicación también utiliza persistencia local con Room, por lo que algunos datos pueden funcionar sin conexión.

## Estructura del proyecto

```text
.
├── app/
│   └── src/
│       └── main/
│           ├── java/com/example/proyecto_esfocar/
│           │   ├── data/       # Bases de datos y repositorios
│           │   ├── model/      # Entidades y modelos de datos
│           │   ├── ui/         # Pantallas y componentes Compose
│           │   ├── util/       # Funciones y utilidades
│           │   ├── viewmodel/  # Estado y lógica de presentación
│           │   └── MainActivity.kt
│           ├── res/            # Iconos, estilos y otros recursos
│           └── AndroidManifest.xml
├── gradle/
│   └── libs.versions.toml      # Versiones de dependencias
├── build.gradle.kts
└── settings.gradle.kts
```

## Pruebas

Para ejecutar las pruebas locales:

```bash
./gradlew test
```

Para ejecutar las pruebas instrumentadas con un emulador o dispositivo conectado:

```bash
./gradlew connectedAndroidTest
```

## Generar una versión APK

Para generar una APK de depuración:

```bash
./gradlew assembleDebug
```

El archivo generado tendrá una extensión `.apk` y podrá instalarse en dispositivos compatibles para pruebas.

## Alcance del proyecto

La aplicación está orientada a fines académicos y de aprendizaje. Antes de utilizarla en un entorno real deberían revisarse:

- La seguridad de las cuentas y contraseñas.
- La protección de datos personales.
- La validez y procedencia del contenido educativo.
- La configuración de servicios externos.
- Las políticas institucionales de uso.

## Contribuciones

Las contribuciones son bienvenidas:

1. Haz un fork del repositorio.
2. Crea una rama con tu cambio:

   ```bash
   git checkout -b feature/nueva-funcionalidad
   ```

3. Realiza y prueba tus modificaciones.
4. Envía un Pull Request describiendo claramente el cambio.

## Autor

Proyecto desarrollado por [nat258](https://github.com/nat258).

## Licencia

Este repositorio no incluye actualmente una licencia. Antes de copiar, modificar o distribuir el código, consulta al propietario del proyecto.
