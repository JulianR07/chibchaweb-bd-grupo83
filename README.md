# ChibchaWeb — API REST + PostgreSQL

Sistema de información de **ChibchaWeb**, una empresa de hosting de Sugamuxi con clientes en Colombia, países vecinos y África. Gestiona los clientes y sus tarjetas, la contratación de hosting (paquetes Chibcha-Plata, Oro y Platino), las solicitudes de registro y transferencia de dominios con su envío a registradores externos, los cobros y los tickets de soporte técnico. Lo usan los clientes, los gestionadores (de clientes, empleados y usuarios) y el equipo de servicio técnico.

Proyecto final de **Bases de Datos** · Universidad Distrital Francisco José de Caldas · Grupo 83 · Docente: René Alejandro Lobo Quintero.

## Integrantes

| Nombre completo | Código |
|---|---|
| Jorge Miguel Méndez Barón | 20241020030 |
| Edgar Julian Roldan Rojas | 20241020041 |

## Requisitos previos

- **Java 17** o superior (JDK)
- **Maven 3.9+** (o el que trae IntelliJ / VS Code con *Extension Pack for Java*)
- **PostgreSQL 14+** con **pgAdmin 4**
- Navegador web moderno

## Inicio rápido en Windows

Con PostgreSQL y Java 17+ instalados, haga doble clic en **`1_CREAR_BASE_DE_DATOS.bat`** (crea la base y ejecuta los scripts; usa la clave `postgres` del usuario postgres, editable en el archivo) y luego en **`2_INICIAR_API.bat`** (descarga Maven si hace falta e inicia la API; deje esa ventana abierta). Después abra http://localhost:8080.

## Instalación

1. **Clonar el repositorio**
   ```bash
   git clone <url-del-repositorio>
   cd chibchaweb
   ```
2. **Crear la base de datos** (como `postgres`, en pgAdmin o en consola):
   ```sql
   CREATE DATABASE chibchaweb;
   ```
3. **Ejecutar los scripts de `/sql/` en orden** sobre la base `chibchaweb`:

   | Orden | Script | Contenido |
   |---|---|---|
   | 1 | `01_ddl.sql` | Extensión pgcrypto y las 11 tablas con todas sus restricciones |
   | 2 | `02_funciones_triggers.sql` | Funciones `fn_meses_plan_pago`, `fn_monto_hosting` y triggers de ticket y cobro |
   | 3 | `03_vistas.sql` | Las 4 vistas que usa la API |
   | 4 | `04_datos_prueba.sql` | Datos de prueba |
   | 5 | `05_dcl.sql` | Roles `usuario_app`, `usuario_reportes` y `rol_lectura` con permisos mínimos |
   | — | `06_consultas_negocio.sql` | (Opcional) las 10 preguntas de negocio de la Entrega 1 |

   En pgAdmin: *Query Tool* → abrir cada archivo → **Execute (F5)**. En consola, desde la carpeta `sql`:
   ```bash
   psql -U postgres -d chibchaweb -f 00_crear_todo.sql
   ```
   Los scripts se pueden volver a ejecutar: borran y recrean todo.
4. **Configurar la conexión** en `api/src/main/resources/application.properties`. Por defecto la API se conecta con el usuario de mínimo privilegio que crea `05_dcl.sql`:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/chibchaweb
   spring.datasource.username=usuario_app
   spring.datasource.password=clave_app_chibcha2026
   ```
   Si cambian la contraseña en `05_dcl.sql`, cámbienla también aquí (o usen las variables de entorno `DB_URL`, `DB_USER` y `DB_PASS`).
5. **Ejecutar la aplicación**
   ```bash
   cd api
   mvn spring-boot:run
   ```
   O, desde el IDE, ejecutar la clase `ChibchaWebApplication`.
6. Abrir **http://localhost:8080** e iniciar sesión. Cada usuario entra a su propia área, según su rol.

## Páginas y roles

La interfaz es un sitio con inicio de sesión. Al entrar, cada usuario va a su área y en el menú solo ve las áreas que su rol permite. El servidor también lo verifica: cada petición lleva el token de la sesión, y `SeguridadInterceptor` responde **401** si no hay sesión válida y **403** si el rol no tiene permiso.

| Página | Quién entra | Qué hace |
|---|---|---|
| `index.html` | Todos | Inicio de sesión (con bloqueo tras 3 intentos) |
| `registro.html` | Visitantes | Crear cuenta de cliente (tarjeta cifrada) |
| `cliente.html` | **Cliente** | Ver sus sitios; contratar hosting eligiendo plan; solicitar dominios, que quedan **en espera** hasta que el registrador **acepta o rechaza al azar** (70 % de aceptación); reportar problemas y ver la respuesta del técnico; ver sus cobros; editar su perfil, tarjeta y contraseña |
| `soporte.html` | Servicio Técnico | Ver tickets por estado y nivel, escalar y cerrar con respuesta (queda registrado el técnico que cerró) |
| `rrhh.html` | Gestionador de Empleados | Registrar empleados con sus roles y consultar el personal |
| `clientes.html` | Gestionador de Clientes | Consultar clientes y sus sitios; editar país y dirección |
| `usuarios.html` | Gestionador de Usuarios | Ver cuentas e intentos fallidos; desbloquear |
| `cobros.html` | Contador | Registrar pagos, ver la cartera vencida y el resumen por plan de pago |
| `admin.html` | Administrador | CRUD de planes y registradores, procesar solicitudes de dominio, reportes. También puede entrar a todas las áreas de empleados (no al portal del cliente) |

Cada cliente solo ve **sus propios** datos: las rutas `/mi/...` toman el `id_cliente` de la sesión, nunca de la petición.

**Usuarios de prueba** (contraseña `Chibcha2026*`):

| Rol | Correo |
|---|---|
| Cliente | `laura.gomez@correo.com` |
| Servicio Técnico | `camila.torres@chibchaweb.co` |
| Recursos humanos + Usuarios | `ricardo.suarez@chibchaweb.co` |
| Gestión de clientes | `paula.rios@chibchaweb.co` |
| Contador | `andrea.leon@chibchaweb.co` |
| Administrador | `natalia.vega@chibchaweb.co` |

La cliente Amara Okafor (`amara.okafor@correo.ng`) tiene la **tarjeta vencida**, a propósito, para demostrar el rechazo.

## Estructura del repositorio

```
chibchaweb/
├── README.md
├── .gitignore
├── docs/
│   ├── diagrama_er.png / .svg         Diagrama entidad-relación
├── sql/                               Scripts (ejecutar en orden 01 → 05)
└── api/                               Proyecto Spring Boot
    ├── pom.xml
    └── src/main/
        ├── java/co/edu/udistrital/chibchaweb/
        │   ├── controlador/           Endpoints REST (MiControlador = portal del cliente)
        │   ├── seguridad/             Sesiones y permisos por rol (SeguridadInterceptor)
        │   ├── servicio/              Reglas de negocio y transacciones (@Transactional)
        │   ├── repositorio/           SQL con JdbcTemplate
        │   ├── modelo/  dto/          Records de respuesta y de petición
        │   └── error/                 ApiException, validaciones y manejador global de errores
        └── resources/
            ├── application.properties
            └── static/                Páginas web: index (login), registro, cliente, soporte, rrhh,
                                       clientes, usuarios, cobros, admin + comun.js y estilos.css
```

## Diagrama ER

![Diagrama entidad-relación](docs/diagrama_er.png)

Son 12 tablas, relacionadas mediante 14 llaves foráneas. La tabla `sesion` guarda los inicios de sesión. Las dos relaciones 1:1 (`usuario`–`cliente` y `usuario`–`empleado`) se imponen con FK + `UNIQUE`. Los atributos multivaluados (`empleado_rol` y `solicitud_accion`) van en tablas propias con PK compuesta.

## Endpoints

Todas las respuestas son JSON con nombres en `snake_case`. Los errores tienen siempre esta forma: `{"status", "error", "mensaje", "ruta", "fecha"}`.

Todas las rutas, salvo login, registro y la consulta de planes, exigen el encabezado `Authorization: Bearer <token>`, que devuelve el login.

Códigos HTTP: **200** consulta/actualización correcta · **201** creado · **204** eliminado · **400** dato inválido o violación de CHECK · **401** sin sesión o credenciales incorrectas · **403** el rol no tiene permiso · **404** no existe · **409** conflicto (UNIQUE, FK RESTRICT, trigger o regla de negocio) · **423** cuenta bloqueada.

### CRUD (R2)

| Método | URL | Descripción |
|---|---|---|
| GET | `/planes` | Lista los planes de hosting |
| GET | `/planes/{id}` | Retorna un plan por número |
| POST | `/planes` | Crea un plan |
| PUT | `/planes/{id}` | Actualiza un plan |
| DELETE | `/planes/{id}` | Elimina un plan (409 si tiene sitios o solicitudes) |
| GET | `/registradores` | Lista los registradores de dominio |
| GET | `/registradores/{id}` | Retorna un registrador |
| POST | `/registradores` | Crea un registrador |
| PUT | `/registradores/{id}` | Actualiza un registrador |
| DELETE | `/registradores/{id}` | Elimina un registrador |
| GET | `/usuarios` | Lista las cuentas (sin contraseña) |
| GET | `/usuarios/{id}` | Retorna una cuenta |
| POST | `/usuarios` | Crea una cuenta (contraseña guardada como hash bcrypt) |
| PUT | `/usuarios/{id}` | Actualiza los datos y, opcionalmente, la contraseña |
| DELETE | `/usuarios/{id}` | Elimina una cuenta |
| PUT | `/usuarios/{id}/desbloquear` | Reinicia los intentos fallidos y desbloquea |
| GET | `/clientes` | Lista los clientes (**vista** `v_clientes_publico`) |
| GET | `/clientes/{id}` | Retorna un cliente (**vista** `v_clientes_publico`) |
| GET | `/clientes/{id}/sitios` | Sitios del cliente (**vista** `v_sitios_cliente`) |
| POST | `/clientes` | Crea el perfil de cliente de un usuario existente (tarjeta cifrada) |
| PUT | `/clientes/{id}` | Actualiza país y dirección y, opcionalmente, la tarjeta |
| DELETE | `/clientes/{id}` | Elimina un cliente |
| GET | `/sitios` | Lista los sitios web |
| GET | `/sitios/detalle` | Sitios con plan y propietario (**vista** `v_sitios_cliente`) |
| GET | `/sitios/{id}` | Retorna un sitio |
| POST | `/sitios` | Crea un sitio |
| PUT | `/sitios/{id}` | Actualiza un sitio |
| DELETE | `/sitios/{id}` | Elimina un sitio |
| GET | `/tickets?prioridad=&estado=` | Lista los tickets, con filtro por nivel y estado |
| GET | `/tickets/{id}` | Retorna un ticket |
| POST | `/tickets` | Crea un ticket |
| PUT | `/tickets/{id}` | Actualiza un ticket (409 si está cerrado, por el trigger) |
| DELETE | `/tickets/{id}` | Elimina un ticket |

### Funcionalidades de negocio (R5) y consultas

| Método | URL | Descripción |
|---|---|---|
| POST | `/auth/registro` | R5-1 · Registra un cliente nuevo (usuario + cliente) |
| POST | `/auth/login` | R5-2 · Inicio de sesión con bloqueo tras 3 intentos; devuelve el token |
| GET | `/auth/yo` | Datos y roles de la sesión actual |
| POST | `/auth/logout` | Cierra la sesión (borra el token) |
| GET | `/mi/perfil` | Cliente: sus datos (tarjeta enmascarada) |
| PUT | `/mi/perfil` | Cliente: actualiza datos, tarjeta y contraseña |
| GET | `/mi/sitios` | Cliente: sus sitios (vista `v_sitios_cliente`) |
| POST | `/mi/hosting` | Cliente: contrata hosting (caso principal) |
| GET | `/mi/solicitudes` | Cliente: sus solicitudes con estado |
| POST | `/mi/dominios` | Cliente: solicita un dominio; queda en espera |
| POST | `/mi/solicitudes/{ref}/respuesta` | Cliente: respuesta aleatoria del registrador (acepta o rechaza) |
| GET | `/mi/cobros` | Cliente: sus cobros |
| GET | `/mi/tickets` | Cliente: sus tickets con la respuesta del técnico |
| POST | `/mi/tickets` | Cliente: reporta un problema de uno de sus sitios |
| GET | `/tickets/detalle?prioridad=&estado=` | Soporte: tickets con sitio, cliente y técnico |
| POST | `/dominios/solicitudes/{ref}/procesar` | Admin: respuesta aleatoria del registrador |
| POST | `/hosting/contratar` | R5-3 · **Caso de uso principal**: contrata hosting |
| POST | `/dominios/solicitudes` | R5-4 · Solicita el registro o la transferencia de un dominio |
| POST | `/dominios/solicitudes/{ref}/enviar` | R5-5 · Envía la solicitud al registrador y genera el XML |
| POST | `/tickets/reportar` | R5-6 · El cliente reporta un problema de su sitio |
| PUT | `/tickets/{id}/escalar` | R5-7 · Escala el ticket al siguiente nivel |
| PUT | `/tickets/{id}/cerrar` | R5-8 · Cierra el ticket con observaciones |
| GET | `/empleados` · `/empleados/{id}` | Consulta empleados con sus roles |
| POST | `/empleados` | R5-9 · Registra un empleado (usuario + empleado + roles) |
| GET | `/solicitudes?id_cliente=&tipo=` | Solicitudes con sus acciones y su cobro |
| GET | `/solicitudes/{ref}` | Detalle de una solicitud |
| GET | `/cobros?estado=` | Lista los cobros |
| PUT | `/cobros/{id}/pagar` | Registra el pago de un cobro PENDIENTE |
| GET | `/reportes/clientes-sin-tickets` | **Subconsulta** `NOT EXISTS` (P6) |
| GET | `/reportes/cobros-pendientes?dias=30` | **Subconsulta** `IN` + escalar en el SELECT (P4) |
| GET | `/reportes/tiempo-resolucion` | **Subconsulta** en el FROM (P5) |
| GET | `/reportes/clientes-sobre-promedio-tickets` | **Subconsulta** escalar con `AVG` en el WHERE |
| GET | `/reportes/tickets-por-cliente` | **Vista** `v_reporte_tickets_cliente` (P10) |
| GET | `/reportes/cobros-por-plan-pago` | **Vista** `v_cobros_por_plan_pago` (P7) |
| GET | `/reportes/top-registradores` | Cinco registradores con más envíos (P8) |

## Requerimientos funcionales (R5)

Todas estas operaciones se ejecutan dentro de **una transacción** (`@Transactional`). Si un paso falla, PostgreSQL deshace todo (ROLLBACK).

| # | Funcionalidad | Qué hace | Endpoint | Tablas |
|---|---|---|---|---|
| R5-1 | **Registrar cliente** (RF-01) | Valida la contraseña (≥ 8 caracteres) y la tarjeta: dígito Luhn, prefijo de la franquicia, que no esté vencida y CVV. Guarda la contraseña con `crypt()` (bcrypt) y la tarjeta cifrada con `pgp_sym_encrypt`. El CVV nunca se almacena. | `POST /auth/registro` | INSERT `usuario`, INSERT `cliente` |
| R5-2 | **Iniciar sesión con bloqueo** (RF-02, RNF-02) | Compara el hash. Cada fallo suma `intentos_fallidos` y al tercero pone `bloqueado = TRUE` (HTTP 423). Un acceso correcto reinicia el contador y crea una fila en `sesion` con un token de 8 horas. Usa `noRollbackFor` para que el intento fallido quede guardado aunque se responda con error. Devuelve el tipo de perfil y los roles. | `POST /auth/login` | SELECT/UPDATE `usuario`; INSERT `sesion`; SELECT `cliente`, `empleado`, `empleado_rol` |
| R5-3 | **Contratar hosting** — *caso principal* (RF-06, RF-08, RF-13) | Verifica que el cliente exista y que su tarjeta no esté vencida, y que el plan exista. Calcula el monto con `fn_monto_hosting` (precio mensual × meses del plan de pago). Luego inserta, en orden, la solicitud, su acción `Hosting`, el sitio web y el cobro PENDIENTE. Si la URL ya existe, falla el paso 5 y se deshacen también los pasos 3 y 4. | `POST /hosting/contratar` | SELECT `cliente`, `plan_hosting`; INSERT `solicitud_cliente`, `solicitud_accion`, `sitio_web`, `solicitud_cobro` |
| R5-4 | **Solicitar dominio** (RF-09, RF-10, RF-11, RF-14) | Valida el tipo (RN-12) y la tarjeta. Impide dos trámites activos del mismo dominio (RN-13, también garantizado por el índice único parcial `uq_sol_dominio_activo`). Rechaza el *Registro* de un dominio ya registrado. Crea la solicitud, la acción y el cobro (registro $45.000, transferencia $30.000). | `POST /dominios/solicitudes` | SELECT `cliente`, `solicitud_cliente`; INSERT `solicitud_cliente`, `solicitud_accion`, `solicitud_cobro` |
| R5-5 | **Respuesta del registrador** (RF-12, RN-14) | La solicitud queda *en espera* (PENDIENTE). Al consultar la respuesta se elige al azar un registrador activo, que **acepta con 70 % de probabilidad**. Si acepta, se hace el envío; si rechaza, la solicitud queda RECHAZADA, el cobro pasa a RECHAZADO (anulado) y se registra la acción *Rechazo del registrador*. Solo envía solicitudes de dominio PENDIENTES con un cobro no rechazado, y solo a un registrador activo. Registra las acciones *Validación* y *Envío al registrador*, cambia el estado a ENVIADA con la fecha y el registrador, y devuelve el XML. | `POST /mi/solicitudes/{ref}/respuesta`, `/dominios/solicitudes/{ref}/procesar` o `/enviar` | SELECT `solicitud_cliente`, `solicitud_cobro`, `registrador`, `cliente`, `usuario`; UPDATE `solicitud_cliente`; INSERT `solicitud_accion` |
| R5-6 | **Reportar ticket** (RF-15, RN-15) | Verifica que el sitio pertenezca al cliente. Crea el ticket *Abierto* en nivel 1. | `POST /tickets/reportar` | SELECT `sitio_web`; INSERT `ticket` |
| R5-7 | **Escalar ticket** (RF-20) | Sube un nivel de servicio (máximo 3) y pasa el ticket a *En progreso*. No permite escalar un ticket cerrado. | `PUT /tickets/{id}/escalar` | SELECT/UPDATE `ticket` |
| R5-8 | **Cerrar ticket** (RF-21) | Exige observaciones y verifica que quien cierra tenga el rol *Servicio Técnico*. El trigger `trg_ticket_control` registra `fecha_cierre` y bloquea cambios posteriores. | `PUT /tickets/{id}/cerrar` | SELECT `ticket`, `empleado_rol`; UPDATE `ticket` |
| R5-9 | **Registrar empleado** (RF-16) | Crea la cuenta, el perfil y una fila por rol. Si un rol no es válido o la cédula está repetida, también se deshace la cuenta. | `POST /empleados` | INSERT `usuario`, `empleado`, `empleado_rol` |

## Demostración sugerida para la sustentación

0. **Roles**: entrar como cliente, como técnico y como administrador, y mostrar que cada uno ve un menú distinto. Si el cliente escribe `admin.html` en la barra de direcciones, la página lo regresa a su área; si llama la API directamente, recibe 403.
1. **CRUD**: con el administrador, en *Administración → Planes*, crear, editar y eliminar. Eliminar el plan 1 muestra el error 409 por `ON DELETE RESTRICT`.
2. **Caso principal con éxito**: como cliente, en *Contratar hosting*, elegir un plan, escribir una URL nueva y contratar. En pgAdmin aparecen la nueva fila en `solicitud_cliente`, en `solicitud_accion`, en `sitio_web` y en `solicitud_cobro`.
3. **Caso principal fallando a mitad de camino**: repetir con la URL `tiendalaura.com`. La API ya insertó la solicitud y su acción cuando falla el INSERT del sitio por `uq_sitio_url`. Verificar en pgAdmin que **no quedó nada a medias**:
   ```sql
   SELECT (SELECT COUNT(*) FROM solicitud_cliente) AS solicitudes,
          (SELECT COUNT(*) FROM solicitud_accion)  AS acciones,
          (SELECT COUNT(*) FROM sitio_web)         AS sitios,
          (SELECT COUNT(*) FROM solicitud_cobro)   AS cobros;
   ```
   Los conteos son iguales antes y después del intento fallido. Lo único que avanza es la secuencia del SERIAL, porque las secuencias no se revierten.
4. Otro rechazo útil: contratar con la cliente 7 (tarjeta vencida) responde 400 antes de insertar nada.

## SQL comentado

- Subconsultas: `api/.../repositorio/ReporteRepositorio.java` y `sql/06_consultas_negocio.sql`
- Vistas: `sql/03_vistas.sql` (cada vista indica las tablas que combina, su propósito y el endpoint que la usa)
- Triggers y funciones: `sql/02_funciones_triggers.sql`
