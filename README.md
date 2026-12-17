<p align="center">
  <img src="docs/banner.png" alt="GenStickerX, stickers con sonido para WhatsApp" width="100%">
</p>

<p align="center">
  <a href="https://github.com/GensOsOfc/GenStickerX/releases/latest"><img src="https://img.shields.io/github/v/release/GensOsOfc/GenStickerX?label=versi%C3%B3n&color=7EDB6A" alt="Versión"></a>
  <img src="https://img.shields.io/badge/Android-6.0%2B-7EDB6A?logo=android&logoColor=white" alt="Android 6.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-GPL--3.0-7EDB6A" alt="Licencia GPL-3.0"></a>
  <img src="https://img.shields.io/badge/hecho%20con-Sketchware%20Pro-26302b" alt="Hecho con Sketchware Pro">
</p>

<p align="center">
  <b>Crea stickers con imagen y audio, y mándalos a cualquier chat de WhatsApp desde tu propio número.</b><br>
  <a href="https://github.com/GensOsOfc/GenStickerX/releases/latest">Descargar APK</a> ·
  <a href="https://youtube.com/@geniousmods">Ver tutorial</a> ·
  <a href="https://whatsapp.com/channel/0029VbBeswKHFxP9TDTHyw0R">Canal de novedades</a>
</p>

---

## Por qué existe

Quería mandar stickers que sonaran y WhatsApp no me dejaba: los paquetes normales solo aceptan imágenes. Así que hice GenStickerX. Armas el sticker en el teléfono (imagen, texto y audio de hasta 10 segundos), y la app lo envía a tu chat con la imagen y el sonido juntos.

> [!WARNING]
> **Usa un número de prueba.** Para enviar con sonido, GenStickerX se vincula a tu cuenta como un dispositivo más, igual que WhatsApp Web. Esa conexión **no es oficial** y WhatsApp puede bloquear la cuenta. Te recomiendo vincular una cuenta secundaria.

## Capturas

<p align="center">
  <img src="docs/screenshots/01-vincular.png" width="19%" alt="Vincular WhatsApp con código">
  <img src="docs/screenshots/02-editor.png" width="19%" alt="Editor: texto y fondo">
  <img src="docs/screenshots/03-sonido.png" width="19%" alt="Audio: recorte y voces">
  <img src="docs/screenshots/04-guardar.png" width="19%" alt="Opciones de guardado">
  <img src="docs/screenshots/05-enviado.png" width="19%" alt="Sticker enviado">
</p>

## Qué puedes hacer

| | |
| --- | --- |
| **Imagen o video** | Elige una foto o un video de la galería. Con video el sticker queda animado. Encajar, Rellenar, zoom, girar 90° y espejo. |
| **Texto** | Escribe lo que dirá el sticker, con color, tamaño, borde y posición (arriba, centro o abajo). |
| **Fondo** | Transparente (el que mejor se ve en WhatsApp) o un color sólido. |
| **Audio** | Usa el audio del mismo video, graba tu voz o elige un archivo. Recorta la parte que quieras, hasta 10 s, y ajusta el volumen. |
| **Voces** | Ardilla, Aguda, Normal, Gruesa y Señor, con control de tono. Velocidad de 0,5× a 2×. |
| **Envío directo** | Busca el contacto y lo mandas desde tu número. El sticker llega con imagen y sonido juntos. |
| **Paquetes** | Organiza tus stickers en paquetes con nombre y autor, y envía el paquete completo a un chat. |
| **Sin sonido** | Guarda el sticker como imagen y añádelo a WhatsApp como un paquete normal (mínimo 3 stickers). |
| **Exportar** | Video MP4 512 × 512 con audio, el WebP del sticker o solo el audio en WAV. |

## Cómo se usa

1. **Vincula WhatsApp.** Escribe tu número con el indicativo del país y toca *Generar código*. En WhatsApp ve a *Dispositivos vinculados › Vincular un dispositivo › Vincular con número de teléfono* y pega el código.
2. **Elige la imagen** o el video y ajústalo con Encajar, Rellenar o el zoom.
3. **Agrega el texto** y deja el fondo transparente.
4. **Ponle sonido** en la pestaña Audio. Recorta hasta 10 s y, si quieres, cambia la voz y toca *Probar voz*.
5. **Guarda** el sticker en un paquete con su nombre y autor.
6. **Envíalo.** Abre el paquete, toca *Escuchar* para comprobarlo y luego *Enviar*. Busca el contacto y confirma.

> [!NOTE]
> Por ahora el envío funciona en chats individuales con número. Los grupos llegan en una próxima versión.

El tutorial completo está en mi canal de YouTube: [@geniousmods](https://youtube.com/@geniousmods).

## Cómo funciona por dentro

```mermaid
flowchart LR
    A[Studio<br/>editor y pantallas] --> B[MediaEngine · AnimatedWebp<br/>WebP 512 × 512]
    A --> C[AudioFx · Sonic · OpusEncoder<br/>recorte, voz y Ogg/Opus]
    B --> D[WebpExifHelper<br/>metadatos del sticker]
    C --> D
    D --> E[SoundConnect]
    E --> F[libwa_native.so<br/>motor en Go]
    F --> G((WhatsApp))
```

- **Imagen:** `MediaEngine` y `AnimatedWebp` generan el WebP de 512 × 512 (estático o animado) y bajan la calidad sola si pasa de 500 KB.
- **Audio:** `AudioFx` usa Sonic para la velocidad y el tono, y `OpusEncoder` / `OggOpus` lo convierten a Ogg/Opus, el formato que reproduce WhatsApp.
- **Sticker con sonido:** `WebpExifHelper` escribe en el WebP los metadatos del paquete y el hash del audio, para que WhatsApp lo muestre como sticker con sonido.
- **Conexión:** `SoundConnect` habla con `libwa_native.so` por JNI (`WaNativeClient`). Ese motor está escrito en Go sobre [whatsmeow](https://github.com/tulir/whatsmeow), maneja la vinculación por código y envía el sticker desde tu cuenta.
- **Paquetes sin sonido:** `StickerProvider` los expone a WhatsApp como un paquete normal de stickers.

## Estructura del repositorio

```text
GenStickerX/
├── app/
│   ├── java/com/gndev/stickerx/   Código de la app (19 clases)
│   ├── jniLibs/                   Motor nativo para arm64-v8a, armeabi-v7a y x86_64
│   ├── manifest/                  Permisos, provider y servicio que se inyectan al AndroidManifest
│   ├── res/icon.png               Ícono de la app
│   └── proguard-rules.pro
├── sketchware/                    Configuración del proyecto de Sketchware Pro, descifrada y legible
├── docs/                          Banner y capturas
├── LICENSE
└── NOTICE.md                      Librerías de terceros y sus licencias
```

## Compilar desde el código

La app está hecha en **Sketchware Pro** (proyecto `com.gndev.stickerx`, minSdk 23, targetSdk 34, Java 8, D8).

**Opción rápida:** descarga el backup `.swb` de la [release v1.2](https://github.com/GensOsOfc/GenStickerX/releases/tag/v1.2) y restáuralo en Sketchware Pro. Trae todo listo para compilar.

**Opción manual:**

1. Crea un proyecto con el paquete `com.gndev.stickerx`.
2. Copia las clases de `app/java/com/gndev/stickerx/` en el gestor de archivos Java.
3. Copia las carpetas de `app/jniLibs/` en el gestor de librerías nativas.
4. Agrega los permisos y componentes de `app/manifest/` en el gestor del AndroidManifest.
5. Ajusta minSdk 23 y targetSdk 34, y compila.

## Hoja de ruta

- [x] Stickers con sonido enviados desde tu número
- [x] Stickers animados desde video
- [x] Cambio de voz y velocidad
- [x] Exportar a MP4
- [ ] Envío a grupos
- [ ] Paquetes con sonido que se puedan añadir directo a WhatsApp

## Créditos

Hecho por **GenOsDev** ([@GensOsOfc](https://github.com/GensOsOfc)).

| | |
| --- | --- |
| Canal de WhatsApp | [GnDev Proyects](https://whatsapp.com/channel/0029VbBeswKHFxP9TDTHyw0R) |
| YouTube | [@geniousmods](https://youtube.com/@geniousmods) |
| TikTok | [@gn_dev_logic](https://www.tiktok.com/@gn_dev_logic) |
| Telegram | [t.me/chanelthegenioushack](https://t.me/chanelthegenioushack) |

Si te sirve, deja una ⭐ en el repo y cuéntame en el canal qué stickers estás haciendo.

GenStickerX se apoya en trabajo de otros proyectos abiertos: [Sonic](https://github.com/waywardgeek/sonic) de Bill Cox, [whatsmeow](https://github.com/tulir/whatsmeow) y libsignal de Tulir Asokan, entre otros. La lista completa está en [NOTICE.md](NOTICE.md).

## Licencia

Distribuido bajo la [GNU GPL v3.0](LICENSE). Puedes usar, estudiar y modificar el código; si publicas una versión modificada, también debe ser GPL-3.0 y con su código disponible.

GenStickerX es un proyecto independiente. No está afiliado, respaldado ni patrocinado por WhatsApp ni por Meta. "WhatsApp" es una marca de sus respectivos dueños.
