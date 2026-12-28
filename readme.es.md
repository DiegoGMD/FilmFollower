<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/app_icon.webp" alt="FilmFollower logo" width="150">
</p>

<h1 align="center">FilmFollower</h1>

<p align="center">
  Lleva un registro de las películas y series que ves, con la base de datos de TMDB.
</p>

[![en](https://img.shields.io/badge/lang-en-blue.svg)](readme.md)
[![es](https://img.shields.io/badge/lang-es-red.svg)](readme.es.md)

## Funcionalidades

- **Busca y descubre:** Busca películas y series, explora los títulos en tendencia y obtén recomendaciones.
- **Detalles:** Consulta sinopsis, reparto, trailers, generos y notas.
- **Seguimiento de películas y series:** Guarda películas y series como *lista de pendientes*, *visto* o *archivado*
- **Finalización automática:** Las series terminadas o canceladas se guardan como *completadas* una vez has visto todos sus episodios.
- **Listas:** Guarda tus favoritos, crea listas personalizadas, reordena su contenido, exportalas e importalas.
- **Almacenamiento local:** Tu lista de pendientes se guarda en tu equipo en SQLite

## Capturas de pantalla

<table>
  <tr>
    <td><img src="screenshots/StartScreen.png" alt="Start screen" width="250"></td>
    <td><img src="screenshots/ShowsScreen.png" alt="Shows screen" width="250"></td>
    <td><img src="screenshots/FilmsScreen.png" alt="Films screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/SearchScreen.png" alt="Search screen" width="250"></td>
    <td><img src="screenshots/ContentScreen.png" alt="Content screen" width="250"></td>
    <td><img src="screenshots/ProfileScreen.png" alt="Profile screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/SettingsScreen.png" alt="Settings screen" width="250"></td>
    <td><img src="screenshots/SettingsScreen2.png" alt="Settings screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/ListsScreen.png" alt="Lists screen" width="250"></td>
    <td><img src="screenshots/ListDetailScreen.png" alt="List detail screen" width="250"></td>
  </tr>
</table>

## Tecnologías utilizadas

| Area          | Technology                     |
|---------------|--------------------------------|
| Lenmguaje     | Kotlin                         |
| UI            | Jetpack Compose                |
| Red           | Retrofit, OkHttp, Gson         |
| Persistencia  | SQLite (`SQLiteOpenHelper`)    |
| Concurrencia  | Kotlin Coroutines              |
| Fecha y hora  | ThreeTenABP                    |

## Download

[![Download APK](https://img.shields.io/badge/Download-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/DiegoGMD/FilmFollower/releases/tag/v0.1.1/FilmFollower_v0.1.1.apk)

1. Pulsa el botón de arriba.
2. Abre el archivo descargado y, si es necesario, permite instalar aplicaciones de origen desconocido.
3. Configura TMDB como se describe a continuación.

### Configuración de TMDB

1. Inicia sesión en TMDB y abre **Settings → API**.
2. Copia tu **API Read Access Token** (no la API Key, que es más corta).
3. En FilmFollower, **pega** el token **en** el campo de texto de **la pantalla de inicio**.

## Compilar desde el código fuente

### Requisitos previos

- Android Studio
- Un dispositivo Android o un emulador
- Una cuenta de TMDB

### Instalación

1. Clona el repositorio:
   ```bash
   git clone https://github.com/DiegoGMD/FilmFollower.git
   ```
2. Abre el proyecto en Android Studio y deja que Gradle sincronice.
3. Ejecuta la aplicación en tu equipo o emulador.

## Arquitectura

```text
com.diegogmd.filmfollower
├── data
│   ├── local        # Base de datos SQLite y cliente de API
│   ├── remote       # Interceptores de peticiones
│   └── repository   # Acceso a datos de TMDB 
├── model            # Entidades, operaciones de base de datos y respuestas de la API
├── ui               # Pantallas y componentes de Compose
└── viewmodels       # Estado y lógica de la interfaz
```

## Modelo de datos

| Tabla                      | Proposito                                          |
|----------------------------|----------------------------------------------------|
| `Film`, `TvShow`           | Títulos guardados y su estado de visualización     |
| `Season`, `Episode`        | Estructura de las series y fechas de visualización |
| `Genre`                    | Géneros de TMDB                                    |
| `FilmGenre`, `TvShowGenre` | Relación entre títulos y géneros                   |
| `List`, `ListItem`         | Favoritos y listas personalizadas                  |

Las películas y series guardadas se actualizan desde TMDB cuando sus datos tienen más de 7 días y se sincronizan. La actualización conserva tu estado de visualización y tu historial.

## Atribución

Este producto utiliza la API de TMDB, pero no está avalado ni certificado por TMDB.

## Author

**DiegoGMD** ([@DiegoGMD](https://github.com/DiegoGMD))