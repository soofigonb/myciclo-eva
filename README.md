<div align="center">

# 🌷 MyCiclo · EVA

### Conocimiento es bienestar 💜

Aplicación Android para acompañar el seguimiento del ciclo menstrual,  
registrar observaciones y aprender sobre el uso de EVA.

**Kotlin · Jetpack Compose · Room · Retrofit · Spring Boot · PostgreSQL**

🌿 Conocer · Registrar · Aprender 🌿

**Grupo 5 · DSY1105 · Duoc UC**

</div>

---

## 🌸 Sobre el proyecto

**MyCiclo · EVA** es una aplicación Android desarrollada como proyecto académico para el caso **Calendario Ciclo Ovulatorio**, de la asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles**, en Duoc UC.

Reúne el seguimiento del ciclo menstrual, una bitácora de observaciones, fotografías y contenido educativo sobre el dispositivo EVA.

El proyecto integra los aportes del equipo y considera el material proporcionado por **MyCiclo SpA**.

---

## 🤝 Equipo de desarrollo

| Integrante | Responsabilidad en la integración |
| :--- | :--- |
| 🌷 Sofía González | API Gateway, integración Android, Docker, despliegue en AWS y revisión final. |
| 🌿 Jonathan Rivera | Microservicio de Seguimiento, inicios menstruales y bitácoras. |
| 🌸 Nitsi Sepúlveda | Microservicio de Usuarios, registro, autenticación y perfil. |

El trabajo se desarrolla mediante ramas y Pull Requests hacia `main`, con revisión e integración de los módulos.

---

## 📱 Funcionalidades implementadas

### 🌷 Bienvenida, cuentas y sesión

- Pantalla de bienvenida con acceso a inicio de sesión y registro.
- Registro de cuentas con nombre, correo y contraseña mediante el microservicio de Usuarios.
- Validación de campos obligatorios, formato de correo y confirmación de contraseña.
- Detección de correos ya registrados en el servidor.
- Opciones para mostrar y ocultar la contraseña.
- Contraseñas de cuentas remotas protegidas con BCrypt en el backend.
- Inicio de sesión con JWT y sesión persistente mediante DataStore.
- Manejo de sesión vencida y cierre de sesión.
- Acceso como invitada con datos locales y registros separados de las cuentas remotas.

### 🏠 Inicio

- Resumen del seguimiento.
- Día del ciclo calculado a partir del último inicio menstrual.
- Registro de fechas de inicio menstrual.
- Selector de fecha con estilo morado.
- Validaciones para impedir fechas futuras e inicios duplicados.
- Mensajes de carga, error y confirmación.
- Tarjeta de Open-Meteo con la temperatura y condición actual de Viña del Mar.

### 🗓️ Calendario

- Vista mensual con navegación entre meses.
- Identificación de fechas con inicios menstruales y registros diarios.
- Consulta de registros asociados al mes.
- Acceso a la bitácora de una fecha seleccionada.
- Restricción del registro de observaciones en fechas futuras.

### 📖 Bitácora diaria

- Creación y actualización de un registro por fecha.
- Selección explícita del patrón observado: Gotas o Helechos.
- Campos opcionales de estado de ánimo, síntomas, flujos y notas.
- Captura de muestras mediante cámara frontal.
- Indicaciones para fotografiar la muestra con EVA.
- Selección de fotografías desde la galería.
- Vista previa y opciones para quitar o reemplazar fotografías.
- Eliminación del registro con confirmación.
- Registros sincronizados con Seguimiento para cuentas remotas y guardados en Room para el modo invitada. Las fotografías se guardan en el dispositivo.

### 📂 Historial

- Consulta de inicios menstruales y bitácoras.
- Cálculo de días entre fechas consecutivas de inicio menstrual.
- Visualización de observaciones y fotografías guardadas.
- Edición de bitácoras y fechas de inicio menstrual.
- Eliminación de bitácoras e inicios menstruales con confirmación.
- Limpieza de fotografías privadas sin uso al actualizar o eliminar bitácoras.

### 👤 Perfil

- Consulta de nombre, correo, fecha de nacimiento y fotografía.
- Edición del nombre y fecha de nacimiento.
- Validaciones visuales junto a los campos.
- Fotografía de perfil desde cámara o galería.
- Opción de quitar o reemplazar la fotografía.
- Confirmación de actualización y finalización de la edición.
- Selector de fecha de nacimiento en español y con estilo morado.
- Acceso al historial y cierre de sesión.

### 📚 Aprender

El módulo reúne cuatro secciones educativas:

| Sección | Contenido |
| :--- | :--- |
| 📖 Cómo utilizar EVA | Preparación, secado, observación y registro de la muestra. |
| 🔬 Guía de patrones | Ejemplos visuales, fotografías de referencia y orientación para observar los patrones. |
| 🌸 Fases del ciclo | Información sobre las fases del ciclo menstrual. |
| 💬 Preguntas frecuentes | Uso, cuidados y alcance del dispositivo. |

La **Guía de patrones** incorpora tres ejemplos con sus títulos y explicaciones:

- Sin helechos visibles.
- Patrón de helechos.
- Patrón de helechos marcado.

También incluye **cinco fotografías adicionales de referencia**, que muestran la diversidad visual de las muestras.

Las imágenes se incorporan como recursos locales y pueden consultarse sin conexión. Se conservaron los colores y patrones del material original.

Todas las secciones educativas incluyen navegación de regreso a **Aprender**, con botones al inicio y al final del contenido.

Los textos y las imágenes se basan en el material educativo proporcionado por **MyCiclo**.

### ⚙️ Ajustes y recordatorios

- Programación de un recordatorio de secado para aproximadamente una hora.
- Prueba de notificación en diez segundos.
- Cancelación del recordatorio y de la prueba.
- Solicitud del permiso de notificaciones cuando corresponde.
- Acceso a los ajustes de notificaciones del teléfono.
- Mensajes visuales de confirmación.

> Android puede ajustar el momento del aviso por ahorro de batería. Después de reiniciar el teléfono se debe programar nuevamente. Para la prueba de diez segundos, se mantiene abierta la pantalla de Ajustes.

---

## 🧭 Navegación

La barra inferior contiene:

**Inicio · Calendario · Perfil · Aprender · Más**

El menú **Más** permite abrir **Ajustes** e **Historial**.

La bienvenida y los formularios de acceso se muestran sin barra inferior. El historial también es accesible desde Perfil.

Las cuatro secciones educativas permiten regresar a la pantalla principal de Aprender.

---

## 🎨 Identidad visual y retroalimentación

La interfaz utiliza tonos rosados y morados, tarjetas redondeadas e íconos para identificar acciones y contenidos.

| Color | Código | Uso |
| :--- | :--- | :--- |
| 💜 Morado | `#56328B` | Títulos, botones y elementos destacados. |
| 🌷 Rosado suave | `#FFF0F5` | Fondo de pantallas. |
| 🤍 Blanco rosado | `#FFFCFE` | Tarjetas. |
| 🪻 Lavanda | `#EADDFF` | Avatar e indicadores de selección. |

La aplicación incorpora:

- Mensajes e íconos de error.
- Aparición animada de errores y avisos con `AnimatedVisibility`.
- Ajustes animados de tamaño con `animateContentSize`.
- Indicadores de carga.
- Bloqueo de acciones durante operaciones de guardado y eliminación.
- Diálogos de confirmación para eliminar registros y cerrar sesión.
- Confirmaciones visuales después de guardar.
- Fotografías de referencia acompañadas de títulos y descripciones.
- Contenido desplazable para consultar las secciones completas.

---

## 🛠️ Tecnologías

| Tecnología | Uso |
| :--- | :--- |
| Kotlin | Lenguaje de programación. |
| Jetpack Compose y Material 3 | Interfaz y componentes visuales. |
| Navigation Compose | Navegación entre pantallas. |
| ViewModel | Estado y lógica de presentación. |
| Coroutines, Flow y StateFlow | Operaciones asíncronas y observación de datos. |
| Room | Registros del modo invitada y referencias locales a fotografías de muestras. |
| DataStore Preferences | Sesión activa y token de la cuenta remota. |
| Retrofit y Gson | Peticiones al Gateway y a Open-Meteo. |
| Spring Boot y Spring Security | API Gateway, microservicios y validación JWT. |
| PostgreSQL en Supabase y Flyway | Datos remotos y migraciones de esquema. |
| Docker Compose, EC2 y Nginx | Contenedores y acceso público al Gateway por HTTPS. |
| JUnit, Mockito y JaCoCo | Pruebas unitarias de Android y medición de cobertura. |
| CameraX | Cámara frontal para fotografías de muestras. |
| Activity Result API | Selección de imágenes, cámara de perfil y permisos. |
| AlarmManager y notificaciones Android | Recordatorio de secado. |
| Git y GitHub | Control de versiones e integración del equipo. |

---

## 🧩 Organización del proyecto

El código se organiza con un enfoque **MVVM**, separando interfaz, estado, lógica y acceso a datos.

| Ubicación | Responsabilidad |
| :--- | :--- |
| `data/local` | Base de datos y sesión local. |
| `data/local/entities` | Entidades persistidas en Room. |
| `data/local/dao` | Consultas y operaciones de datos. |
| `data/remote` | Clientes Retrofit, contratos HTTP y manejo de errores remotos. |
| `data/repository` | Acceso a cuentas, ciclos y registros. |
| `ui/screens` | Pantallas y ViewModels por módulo. |
| `ui/navigation` | Rutas y navegación. |
| `ui/components` | Componentes compartidos. |
| `ui/theme` | Tema, colores y tipografía. |
| `utils` | Contraseñas y notificaciones. |
| `res/drawable-nodpi` | Fotografías educativas de referencia EVA. |

Las pantallas educativas de texto comparten el componente `ContenidoEducativo`, que mantiene una presentación y navegación uniformes.

La Guía de patrones utiliza tarjetas con imágenes y una lista desplazable para presentar los ejemplos.

| Carpeta del repositorio | Contenido |
| :--- | :--- |
| `android/` | App, configuración Gradle y pruebas Kotlin. |
| `backend/api-gateway/` | Entrada de la app, validación JWT y Swagger de ambos servicios. |
| `backend/usuarios-service/` | Cuentas y perfil en el esquema `db_usuarios`. |
| `backend/seguimiento-service/` | Inicios menstruales y bitácoras en el esquema `db_seguimiento`. |
| `backend/docker-compose.yml` | Construcción y ejecución de los tres contenedores. |
| `backend/.env.example` | Plantilla de variables de la base de datos y JWT. |

---

## 💾 Almacenamiento y sesión

- En una cuenta remota, el perfil, los inicios menstruales y las bitácoras se guardan en PostgreSQL, asociados a la cuenta autenticada.
- El modo invitada guarda su seguimiento en Room y permite registrar datos en el dispositivo.
- DataStore conserva el identificador y el token de la sesión activa.
- Las fotografías seleccionadas o capturadas se guardan en archivos privados de la aplicación.
- Las migraciones de Room permiten actualizar el esquema sin recurrir al borrado destructivo de datos.
- Las imágenes educativas se incluyen dentro de la aplicación como recursos locales.

---

## 📷 Recursos nativos y permisos

| Recurso | Uso |
| :--- | :--- |
| Cámara | Fotografías de muestras y de perfil. |
| Selector de imágenes | Fotografías desde la galería. |
| Notificaciones | Avisos para revisar el secado de la muestra. |

Los permisos se solicitan al utilizar la función correspondiente. Si se rechaza el acceso a la cámara, sigue disponible la selección desde la galería.

---

## 🚀 Ejecutar el proyecto

### Requisitos

- Android Studio y los componentes del SDK solicitados por Gradle.
- SDK de compilación Android 35.
- JDK 17.
- Emulador o teléfono con **Android 10 — API 29 o superior**.
- Cámara disponible para probar capturas.
- Notificaciones habilitadas para probar los recordatorios.

### 1. Clonar

```bash
git clone https://github.com/soofigonb/myciclo-eva.git
cd myciclo-eva
```

### 2. Abrir y sincronizar

Abre `android/` en Android Studio y espera a que finalice la sincronización de Gradle.

### 3. Ejecutar

Selecciona un emulador o teléfono y presiona **Run ▶**.

La compilación de depuración usa `http://10.0.2.2:8080/` para conectarse al backend local desde el emulador. Para usar AWS desde Android Studio, agrega `EVA_GATEWAY_URL=https://52.203.102.163/` a las propiedades locales de Gradle o pasa `-PEVA_GATEWAY_URL=https://52.203.102.163/` al compilar.

Usa una cuenta registrada en el servidor para probar registro, sesión, perfil y seguimiento. Las cuentas locales de versiones anteriores conservan sus datos en el dispositivo y requieren un registro nuevo para usar el servidor. El modo invitada y las fotos continúan en el dispositivo.

### Compilar desde Git Bash

```bash
./gradlew :app:assembleDebug --no-configuration-cache
```

### Compilar desde PowerShell

```powershell
.\gradlew.bat :app:assembleDebug --no-configuration-cache
```

El APK de depuración se genera en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Backend local con Docker

Con Docker Compose v2, copia `backend/.env.example` a `backend/.env`. Completa la URL JDBC, el usuario y la contraseña de cada base de Supabase y configura un `JWT_SECRET` compartido entre los contenedores. Para generar el secreto puedes ejecutar `node scripts/generar-claves.mjs` desde `backend/`, con Node.js instalado.

```bash
cd backend
docker compose up --build -d
docker compose ps
```

Abre Swagger en [localhost:8080/docs](http://localhost:8080/docs). Guarda el `.env` con los valores reales fuera del control de versiones.

### Backend en AWS para la evaluación

El APK firmado de entrega usa `https://52.203.102.163/` como URL base. Para probarlo, inicia AWS Academy Learner Lab y espera a que la instancia EC2 y sus contenedores estén en ejecución. Puedes consultar el contrato de Usuarios y Seguimiento en [Swagger](https://52.203.102.163/docs).

| Flujo | Método y ruta |
| --- | --- |
| Registro e inicio de sesión | `POST /api/v1/usuarios/registro` y `POST /api/v1/usuarios/login` |
| Perfil | `GET` y `PUT /api/v1/usuarios/perfil` |
| Inicios menstruales | `GET` y `POST /api/v1/seguimiento/inicios-menstruales`, `GET`, `PUT` y `DELETE /api/v1/seguimiento/inicios-menstruales/{id}` |
| Bitácoras | `GET` y `POST /api/v1/seguimiento/bitacoras`, `GET`, `PUT` y `DELETE /api/v1/seguimiento/bitacoras/{id}` |
| Clima en Inicio | `GET https://api.open-meteo.com/v1/forecast` |

Las rutas de perfil y seguimiento requieren un token JWT en el encabezado `Authorization: Bearer <token>`. Nginx publica el Gateway en la IP elástica de EC2. Cuando el laboratorio se detiene, el servicio vuelve a estar disponible al iniciar la instancia y sus contenedores.

Usa una cuenta ficticia para la demostración. Desde el APK comprueba el inicio de sesión, el perfil, el historial y un ciclo completo de creación, consulta, edición y eliminación de un registro de prueba.

### APK firmado de entrega

Configura en tu terminal local `EVA_KEYSTORE_FILE` con la ruta del `.jks`, `EVA_KEY_ALIAS` con el alias y `EVA_KEYSTORE_PASSWORD` y `EVA_KEY_PASSWORD` con las contraseñas. Desde `android/`, compila con la URL HTTPS real del Gateway:

```powershell
.\gradlew.bat :app:assembleRelease --no-configuration-cache "-PEVA_GATEWAY_URL=https://52.203.102.163/"
```

El APK firmado queda en `android/app/build/outputs/apk/release/app-release.apk`. Android SDK verificó la firma con `apksigner verify --verbose --print-certs`, con esquema **APK Signature Scheme v2** y certificado **CN=MyCiclo EVA**. El alias de la llave de entrega es `myciclo-eva`. Guarda el `.jks` y sus contraseñas fuera del repositorio.

El ZIP de entrega reúne el código fuente, el APK, el reporte de Android y el registro de verificación. En un teléfono con una instalación de MyCicloEVA firmada con otra llave, usa un dispositivo limpio para conservar los datos de esa instalación.

---

## 🧪 Comprobaciones funcionales

En Inicio, la tarjeta de clima consulta `https://api.open-meteo.com/v1/forecast` mediante Retrofit. Muestra la temperatura y la condición actual de Viña del Mar con coordenadas fijas. No solicita permisos de ubicación.

Para ejecutar las pruebas unitarias de Android y generar el reporte de cobertura, abre una terminal en `android/`:

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
```

El reporte de JaCoCo queda en `android/app/build/reports/coverage/test/debug/index.html`, relativo a la raíz del repositorio. Para reproducir la medición de la lógica de Android, suma en `report.xml` los contadores `LINE` de todos los archivos `*ViewModel.kt` y de los paquetes `cl.myciclo.eva.data.repository` y `cl.myciclo.eva.data.remote`. Divide las líneas cubiertas por la suma de cubiertas y omitidas. La ejecución de entrega aprobó 17 pruebas y obtuvo 904 de 1.083 líneas de lógica cubiertas (83,47 %). El total general del HTML también incluye pantallas Compose y otras capas.

### Verificación del backend

Los reportes de JaCoCo del backend se generan por servicio con `mvn verify` y quedan en `target/site/jacoco/index.html`.

| Servicio | Ramas cubiertas | Cobertura de ramas |
| :--- | ---: | ---: |
| `usuarios-service` | 22/26 | 84,62 % |
| `seguimiento-service` | 49/58 | 84,48 % |

En AWS se verificaron Swagger, registro, inicio de sesión, edición de perfil y el CRUD completo de inicios menstruales y bitácoras mediante peticiones HTTPS. El APK firmado se instaló y abrió en un emulador limpio con Android 14. Queda pendiente repetir desde sus pantallas el inicio de sesión, el CRUD y la carga de Open-Meteo en un dispositivo estable.

### Prueba manual de la aplicación

Para revisar los principales flujos de la aplicación:

1. Crear una cuenta e iniciar sesión.
2. Comprobar errores con campos vacíos, correos inválidos y contraseñas distintas.
3. Editar el perfil, seleccionar una fecha de nacimiento y guardar una fotografía.
4. Probar la fotografía de perfil desde cámara y galería.
5. Registrar un inicio menstrual y comprobar la restricción de duplicados.
6. Comprobar que no se acepten fechas futuras para los registros.
7. Crear una bitácora seleccionando un patrón.
8. Incorporar una fotografía desde cámara o galería.
9. Consultar, actualizar y eliminar registros desde Historial.
10. Cerrar y abrir la aplicación para comprobar persistencia.
11. Acceder con otra cuenta y comprobar la separación de registros.
12. Probar notificaciones, permisos y cancelación.
13. Navegar por las cuatro secciones educativas.
14. Comprobar que la Guía de patrones muestre los tres ejemplos y las cinco muestras.
15. Verificar los botones de regreso al inicio y al final de las secciones educativas.
16. Comprobar que Open-Meteo muestre el clima en Inicio y que la app informe una pérdida de conexión o una sesión vencida.

Esta lista sirve como guía de revisión manual de los flujos implementados.

---

## 📋 Planificación y colaboración

El equipo documenta la planificación en [Trello](https://trello.com/b/TdKksSbz/myciclo-eva-desarrollo-de-la-app) y mantiene el historial de cambios en [GitHub](https://github.com/soofigonb/myciclo-eva/commits/).

- Trabajo mediante ramas.
- Integración mediante Pull Requests.
- Commits con descripciones de los cambios.
- Distribución y seguimiento de tareas en el tablero del equipo.
- Evidencia de trabajo en equipo en las tarjetas de [calendario](https://trello.com/c/I65YqIA5), [bitácora](https://trello.com/c/3OIT1rMB) y [APK de entrega](https://trello.com/c/qXQbdfoD).

---

## 🌷 Logros del proyecto

- Interfaz coherente con la identidad visual de MyCiclo · EVA.
- Navegación entre seguimiento, calendario, perfil, historial y educación.
- Cuentas remotas con sesión JWT persistente y registros separados por usuaria.
- Formularios con validaciones, mensajes e íconos de error.
- Creación, consulta, actualización y eliminación de registros.
- Fotografías desde cámara y galería.
- Perfil editable con fotografía y fecha de nacimiento.
- Guía educativa con ocho imágenes de referencia EVA.
- Navegación de regreso uniforme en las secciones educativas.
- Recordatorios con notificaciones y gestión de permisos.
- Persistencia en Supabase para cuentas remotas y en Room para el modo invitada.
- Organización del código con pantallas, ViewModels, repositorios y DAO.
- Desarrollo colaborativo mediante ramas, commits y Pull Requests.

---

## 💜 Alcance educativo

EVA permite observar patrones en muestras de saliva seca. No mide hormonas directamente ni confirma por sí sola que la ovulación haya ocurrido.

El contenido, las imágenes de referencia y los registros de esta aplicación tienen un propósito educativo y de seguimiento personal.

**No deben utilizarse como método anticonceptivo ni como reemplazo de una evaluación profesional de salud.**

---

## 🔗 Referencias

- [Repositorio del proyecto](https://github.com/soofigonb/myciclo-eva)
- [Sitio oficial de MyCiclo](https://myciclo.cl/)
- [Instagram de MyCiclo](https://www.instagram.com/myciclo_official/)
- **EVA y el Ciclo de Fertilidad Femenina — Guía de apoyo para estudiantes**, proporcionada por MyCiclo.
- Caso, guías y pautas de evaluación de **DSY1105**.

---

<div align="center">

🌷 **MyCiclo · EVA** 🌷

*Conocimiento es bienestar.*

**Sofía · Jonathan · Nitsi**

**Grupo 5 · DSY1105 · Duoc UC**

</div>
