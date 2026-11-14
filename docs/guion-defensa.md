# Guion de la defensa de Game Trader

Guion para presentar el proyecto ante el tribunal: qué preparar antes, en qué orden contar las cosas, qué enseñar en la demo (con qué usuario y qué tiene que salir) y las preguntas que es probable que hagan. Pensado para unos **20 minutos** de exposición y demo, más las preguntas.

## 1. Antes de la defensa

### El día anterior

- [ ] `main` actualizado en el portátil de la defensa (`git pull`) y la API compilada.
- [ ] Fotos de la demo en `database/fotos-demo/`.
- [ ] La app instalada en el móvil (o en el emulador) **con la versión release** del último release de GitHub.
- [ ] Probado el guion entero una vez, de principio a fin, cronometrado.
- [ ] Copia de seguridad: `database\exportar-datos.ps1` y el `.zip` en un USB, junto con el APK, la memoria y los manuales.

### Media hora antes

1. **Restaurar la demo**, para empezar con los datos limpios:

   ```powershell
   powershell -ExecutionPolicy Bypass -File database\restaurar-demo.ps1
   ```

2. **Arrancar la API** y comprobar que en el log salen la versión, el puerto, la carpeta de fotos y "Actualizaciones de la app: activadas".
3. **Conectar el móvil a la API:**
   - Si el móvil y el portátil están en la **misma wifi**: IP del portátil (`ipconfig`), regla del firewall para el puerto 8080 y la dirección en **Ajustes > Avanzado**.
   - Si la wifi del centro no deja (es lo habitual en redes de centros educativos, que aíslan los dispositivos): **ngrok** con el dominio fijo y esa dirección `https://...` en Ajustes > Avanzado. Comprobarlo con antelación.
4. **Emulador** (si se usa): arrancarlo en frío (*Device Manager > Cold Boot Now*) para que tenga la última versión.
5. **App de gestión:** abrirla una vez para comprobar que conecta (su `config.properties` tiene que estar en el portátil).
6. **Iniciar sesión** en el móvil con Laura y dejar la app en Inicio. Tener a mano a Marcos en el emulador o en un segundo móvil (para el chat y las ofertas en directo).
7. Cerrar notificaciones, Opera y todo lo que no haga falta: el portátil va justo de RAM con el emulador y Android Studio abiertos.

### Usuarios de la demo

Todos con la contraseña `1234`.

| Usuario | Papel en la demo |
| --- | --- |
| `laura@test.com` (Laura Pérez) | Usuaria principal: compra, reseña y tiene la biblioteca con favoritos. Es amiga de Marcos |
| `marcos@test.com` (Marcos Rey) | Vendedor: recibe la oferta de Laura y contesta en el chat. Tiene Super Mario 64 en su lista de deseos |
| `sara@test.com` (Sara Gómez) | No acepta ofertas sobre su biblioteca. Vende Super Mario 64 |
| `admin@gametrader.com` | Administrador, para la app de gestión |

## 2. Exposición (unos 6 minutos)

| Tiempo | Qué contar | Apoyo |
| --- | --- | --- |
| 1 min | **El problema:** las apps de segunda mano generalistas no sirven para el retro (no distinguen plataforma, modelo, conservación ni caja y manual), y a los coleccionistas les gusta enseñar su colección | Apartado 1 de la memoria |
| 1 min | **Qué es Game Trader:** compraventa entre particulares más una parte social (bibliotecas, reseñas, amigos y chat) | — |
| 2 min | **Arquitectura:** app Kotlin Multiplatform (Android e iOS con el mismo código), API REST con Spring Boot, MySQL, y la app de gestión de escritorio con JDBC. La app nunca habla con MySQL: todo pasa por la API | Diagrama del apartado 5.1 |
| 1 min | **Seguridad:** BCrypt, JWT que se invalida al cerrar sesión, permisos en el servidor, límite de intentos, fotos comprobadas por su firma y el token cifrado en el móvil | Apartado 5.4 |
| 1 min | **Cómo lo he trabajado:** por fases, una rama por funcionalidad, diario de desarrollo, versiones etiquetadas (1.0, 1.1, 1.2) y pruebas automáticas (89 de la API, 67 de la app y 9 de la app de gestión) | Diario y CHANGELOG |

## 3. Demo (unos 12 minutos)

Cada paso dice qué hacer, qué tiene que salir y qué contar mientras tanto.

### 3.1. Catálogo y anuncio (Laura) · 2 min

1. **Inicio > Anuncios.** Las tarjetas en cuadrícula. *Contar:* la foto es lo más grande, el estado (reservado) va sobre la foto, y en una tablet o en horizontal salen más columnas.
2. **Buscar "Mario"** y abrir **Filtros**: plataforma **Super Nintendo**. *Contar:* más de 50 plataformas con sus modelos (Fat, Slim…) y "Otra" para lo que falte; los filtros se guardan al cerrar la app.
3. Abrir **Super Mario World**. Se ve la plataforma, la conservación, si incluye caja y manual, y el vendedor (Marcos).
4. Tocar el **corazón** para guardarlo en Favoritos.

### 3.2. Oferta y chat en directo (Laura y Marcos) · 3 min

1. Con Laura, en el anuncio de Marcos: **Enviar mensaje** y escribir "¿Funciona bien?". *Contar:* el chat pide cada 3 segundos solo los mensajes nuevos; es más sencillo que WebSockets y suficiente para esto.
2. Con Marcos (emulador o segundo móvil): **Buzón > Mensajes** y contestar. A Laura le aparece sin recargar.
3. Con Laura: **Hacer oferta** de 50 €.
4. Con Marcos: en el chat con Laura aparece la oferta como una tarjeta. **Aceptar** desde ahí. Suena el aviso, el anuncio pasa a reservado y a Laura le llega "Oferta de 50,00 € aceptada". *Contar:* como en Vinted, todo se habla por el chat y nadie ve el email del otro. En una sola transacción, la API reserva el anuncio, rechaza las demás ofertas pendientes y deja los avisos en el chat.

> Si solo hay un dispositivo: hacer la oferta con Laura, cerrar sesión y aceptarla con Marcos. El chat se enseña con las conversaciones que ya hay en los datos de prueba.

### 3.3. Parte social (Laura) · 3 min

1. **Inicio > Reseñas:** el feed. Pulsar **Amigos** para ver solo las de Marcos.
2. En la reseña de **Final Fantasy VII** de Marcos: dar **me gusta** (cambia al momento, de 0 a 1). Después, en la de **Metal Gear Solid**, abrir los **comentarios** (hay una conversación entre Laura y Marcos) y escribir uno. *Contar:* la API cuenta los me gusta y los comentarios de toda la lista con una sola consulta, no con una por reseña.
3. Tocar el nombre de **Marcos**: su perfil con los botones de **Biblioteca**, **Reseñas** y **Lista de deseos**, y el contador de cada uno.
4. **Perfil > Mis reseñas > Reseñar un juego:** "Chrono Trigger", Super Nintendo, **4,5 estrellas** pulsando la mitad de la quinta. *Contar:* la puntuación se guarda de 1 a 10 para no tener decimales.
5. **Perfil > Mi biblioteca:** los juegos favoritos destacados arriba; marcar otro desde el menú de un objeto.

### 3.4. Lista de deseos (Marcos) · 1 min

1. Con Marcos: **Perfil > Mi lista de deseos.** Super Mario 64 dice **"1 a la venta"**.
2. Pulsarlo: se abre la lista con el anuncio de Sara (38 €). *Contar:* la API cuenta los anuncios disponibles del mismo producto que no son suyos.

### 3.5. Detalles de calidad · 1 min

1. **Ajustes:** cambiar a **gallego** y a **modo oscuro**. Toda la app cambia al momento.
2. **Formulario de Vender:** intentar publicar con precio 0. Sale el error debajo del campo, sin enviar nada.
3. Si da tiempo: **apagar la API** y tirar hacia abajo en el catálogo. Sale un mensaje con "Reintentar", sin cierres. Volver a encenderla.

### 3.6. App de gestión (administrador) · 2 min

1. Entrar con `admin@gametrader.com`. Intentar antes con `laura@test.com` para enseñar que un usuario normal no entra.
2. **Usuarios:** bloquear a **Sara**. Si Sara tuviera la sesión abierta en un móvil, perdería el acceso en la siguiente petición, con el aviso de cuenta bloqueada. *Contar:* además se invalidan sus tokens.
3. **Informes:** generar **Anuncios por plataforma** en PDF. *Contar:* JasperReports con la consulta SQL dentro de la plantilla, y los textos salen en castellano o en gallego.
4. Desbloquear a Sara al terminar.

### 3.7. Actualización automática (opcional) · 1 min

Solo si está todo configurado y probado antes. Enseñar **Ajustes > Buscar actualizaciones** y explicar el recorrido: push a `main` → la acción de GitHub compila y firma el APK → la API lo pide a GitHub con un token que nunca sale del servidor → la app lo descarga y abre el instalador.

## 4. Si algo falla en directo

| Problema | Qué hacer |
| --- | --- |
| El móvil no conecta con la API | Pasar a ngrok, o hacer la demo en el emulador, que usa `http://10.0.2.2:8080` |
| La wifi del centro no funciona | Compartir datos desde el móvil y conectar el portátil a esa red |
| El emulador se cierra solo | Device Manager > Cold Boot Now, o usar el móvil |
| Los datos han quedado "sucios" de un ensayo | `database\restaurar-demo.ps1` (tarda unos segundos) |
| Nada funciona | Enseñar las capturas de `docs/capturas/` y la memoria, y explicar el recorrido de cada funcionalidad |

## 5. Preguntas probables del tribunal

| Pregunta | Respuesta corta |
| --- | --- |
| ¿Por qué Kotlin Multiplatform y no Flutter? | Aprovecho Kotlin y Android, que es lo que hemos visto en el ciclo, y comparto casi todo el código (pantallas incluidas) entre Android e iOS. Flutter obligaba a aprender Dart |
| ¿Por qué la app no se conecta directamente a MySQL? | Porque la app se puede modificar: las reglas y los permisos tienen que estar en un servidor que controlo. Además, así la contraseña de la base de datos nunca está en el móvil |
| ¿Y la app de gestión sí se conecta a MySQL? | Es de escritorio, la usa solo el administrador en un equipo de confianza y lo pide el anteproyecto. Aun así usa `PreparedStatement` y comprueba el rol de administrador |
| ¿Cómo funciona el login? | La contraseña se guarda con BCrypt. Al entrar, la API devuelve un JWT firmado que la app envía en cada petición. Al cerrar sesión se guarda la hora, y los tokens anteriores dejan de valer |
| ¿Qué pasa si alguien prueba contraseñas sin parar? | A los 5 fallos seguidos, ese email queda bloqueado 15 minutos (429), y los fallos quedan en el log |
| ¿Por qué las ofertas van por el chat y no se ve el email? | Por privacidad, como en Vinted: el email es un dato personal y no hace falta para cerrar un trato. Al hacer, aceptar o rechazar una oferta, la API añade un mensaje de ese tipo en la conversación, y la app lo pinta como una tarjeta con su estado actual |
| ¿Cómo evitas que alguien suba un archivo que no es una foto? | Además del tipo que declara quien la sube, la API mira los primeros bytes del archivo (la firma de JPG, PNG o WEBP) |
| ¿Dónde se guarda el token en el móvil? | Cifrado: en Android con una clave del Android Keystore y en iOS en el llavero (Keychain). Las copias de seguridad de la app están desactivadas |
| ¿Qué arquitectura tiene la app? | Capas: pantalla → ViewModel → repositorio → API. Las dependencias se crean en un contenedor hecho a mano, sin frameworks, porque el proyecto es pequeño |
| ¿Cómo has probado la app? | Pruebas automáticas de la lógica importante (JWT, ofertas, permisos, ViewModels y validaciones) con una API simulada, y un guion de pruebas manuales en el emulador |
| ¿Cómo se actualiza la app? | Una acción de GitHub compila el APK firmado en cada cambio de `main`. La API, que tiene el token de GitHub, le dice a la app si hay una versión nueva y le pasa el APK |
| ¿Qué harías con más tiempo? | Servidor con Docker, recomendaciones y ubicación en Inicio, ficha retro con región y precio orientativo, intercambios, y notificaciones push |
| ¿Qué ha sido lo más difícil? | Kotlin Multiplatform (separar lo común de lo de cada sistema), la codificación de caracteres entre Windows y MySQL, y diseñar una API segura de verdad |
| ¿Por qué cambiaste cosas respecto al plan? | Al usar la app como un coleccionista vi que hacían falta (chat, reseñas, catálogo de plataformas). Cada cambio y su porqué está en el diario y en el apartado 14 de las directrices |
| ¿Has usado alguna herramienta para generar código? | Responder con sinceridad cómo se ha trabajado, y explicar con tus palabras cualquier parte del código que te pidan |

## 6. Lo que hay que llevar

- Portátil con la API, MySQL, Android Studio y la app de gestión, y el cargador.
- Móvil con la app instalada y cargado; si puede ser, un segundo dispositivo para Marcos.
- USB con la copia de los datos, el APK, la memoria, los manuales y esta guía.
- La memoria impresa o en PDF, por si el tribunal quiere ir a un apartado concreto.
