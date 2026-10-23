# CLAUDE.md — apapacho-api

API REST de **Apapacho**, app para adultos mayores (tablet **Home**) y sus familiares (móvil **Care**).
Este servidor maneja cuentas, vinculación de tablets, círculo de cuidado, contactos, agenda, alertas SOS
y sincronización offline. La especificación (secciones 8.x) está en el proyecto de Claude "Apapacho"
(`Apapacho_Especificacion_Tecnica_v0.4.docx`). Es referencia de contenido: las versiones,
restricciones y convenciones de código que mandan son las de este archivo.

## Regla de oro del dominio

**Ningún dato de salud vive en este servidor (Fase 1).** No crear tablas, columnas, DTOs ni endpoints para
medicamentos, tomas, glucosa, presión, malestares, hábitos o reportes médicos. Eso vive solo en la tablet
(SQLite). Si una tarea parece requerirlo, detente y pregunta.

## Stack

- Java 21, Spring Boot 4.1.x (Spring Framework 7, Hibernate 7, Jakarta EE 11)
- Spring Web MVC, Spring Data JPA, PostgreSQL, Flyway
- Lombok (con moderación, ver Convenciones)
- Maven Wrapper (`./mvnw`)

### Particularidades de Spring Boot 4 que debes respetar

- **Jackson 3**: los paquetes son `tools.jackson.*` (ej. `tools.jackson.databind.ObjectMapper`).
  Las anotaciones siguen en `com.fasterxml.jackson.annotation.*`. No uses imports de Jackson 2.
- **Starters modulares**: cada tecnología tiene su starter (`spring-boot-starter-webmvc`,
  `spring-boot-starter-flyway`, `spring-boot-starter-security`, etc.). Agregar solo la librería
  (ej. `flyway-core`) **no** activa la autoconfiguración.
- Paquetes `jakarta.*`, nunca `javax.*`.
- Si no estás seguro de una API de Boot 4 / Framework 7, dilo y verifica en la documentación oficial
  en vez de asumir el comportamiento de Boot 3.

## Comandos

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev   # levantar en local
./mvnw test                                             # pruebas unitarias y de slice
./mvnw verify                                           # build completo con integración
```

Antes de dar una tarea por terminada: `./mvnw verify` debe pasar.

- Paquete raíz: `dev.hagsoft.apapachoapi` (dominio hagsoft.dev invertido). Todo el código vive debajo,
  porque `@SpringBootApplication` solo escanea su paquete y subpaquetes.
- Variable de entorno requerida en dev: `DB_PASSWORD`. En prod: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
  y `SPRING_PROFILES_ACTIVE=prod`.
- Las pruebas con base de datos usan Testcontainers: Docker Desktop debe estar corriendo.

## Arquitectura

**Monolito modular, organizado por funcionalidad, con 3 capas dentro de cada módulo.**

```
presentation  →  business  →  data
(HTTP)           (reglas)      (JPA)
```

- Las dependencias van **solo hacia la derecha**. `data` no conoce `business`; `business` no conoce `presentation`.
- Un controller **nunca** usa un repository directamente.
- Las entidades JPA **nunca** salen de `business`: los controllers reciben y devuelven DTOs.
- Las integraciones externas (FCM, Twilio, almacenamiento) se definen como **interfaz en `business`**
  y se implementan en `integration`. Así se pueden simular en pruebas y cambiar de proveedor.

### Estructura de carpetas

```
src/main/java/dev/hagsoft/apapachoapi/
├── ApapachoApiApplication.java
├── shared/                         # transversal, sin lógica de negocio
│   ├── config/                     # configuración global (Jackson, CORS, reloj, etc.)
│   ├── error/                      # ErrorCode, ApiException, GlobalExceptionHandler
│   ├── persistence/                # BaseEntity, SyncableEntity
│   ├── security/                   # filtros, principal autenticado, utilidades de acceso
│   └── web/                        # respuestas comunes (PageResponse, etc.)
└── modules/
    ├── identity/                   # cuentas, OTP, vinculación, tokens de dispositivo
    ├── carecircle/                 # adulto mayor, miembros, roles, contactos de emergencia
    ├── communication/              # contactos con foto y canal de videollamada
    ├── agenda/                     # citas, fechas importantes, pendientes
    ├── alerts/                     # SOS, entrega, escalamiento, "yo atiendo"
    ├── preferences/                # preferencias remotas acotadas
    ├── notifications/              # envío por FCM / SMS
    ├── sync/                       # push / pull para clientes offline
    └── audit/                      # bitácora de accesos y cambios

src/main/resources/
├── application.yml
├── application-dev.yml
├── application-prod.yml
└── db/migration/                   # migraciones Flyway
```

### Patrón de un módulo (ejemplo: `agenda`)

```
modules/agenda/
├── presentation/
│   └── AgendaController.java       # rutas, @Valid, códigos HTTP. Sin lógica.
├── business/
│   ├── AgendaService.java          # casos de uso, @Transactional, reglas, permisos
│   ├── AgendaMapper.java           # entidad ↔ DTO (métodos estáticos, manual)
│   ├── dto/
│   │   ├── CreateAgendaItemRequest.java   # record + jakarta.validation
│   │   └── AgendaItemResponse.java        # record
│   └── event/
│       └── AgendaItemCreated.java  # evento de dominio (record), si aplica
├── data/
│   ├── AgendaItem.java             # @Entity
│   └── AgendaItemRepository.java   # extends JpaRepository<AgendaItem, UUID>
└── integration/                    # solo si el módulo habla con un sistema externo
```

**Patrón Repository:** se aplica con los repositories de Spring Data JPA en `data/`
(interfaces que extienden `JpaRepository`; Spring genera la implementación). No se crea una capa
extra de "repositorios genéricos" ni DAOs encima: el servicio usa el repository directamente.
Consultas propias con métodos derivados (`findByRecipientIdAndDeletedAtIsNull`) o `@Query`.

Los DTOs viven en `business/dto` porque son el contrato del servicio; el controller los usa
directamente como cuerpo de petición y respuesta.

### Comunicación entre módulos

- Un módulo usa otro **solo a través de su servicio público** en `business`
  (ej. `alerts` llama a `CareCircleService.findEmergencyContacts(...)`).
- **Prohibido** importar `modules.<otro>.data.*` desde otro módulo.
- Para efectos secundarios desacoplados usa eventos: `ApplicationEventPublisher` al publicar y
  `@TransactionalEventListener(phase = AFTER_COMMIT)` al consumir.
  Ejemplo: `alerts` publica `AlertRaised` → `notifications` envía push y SMS.
- Evita dependencias circulares entre módulos. Si aparece una, el diseño está mal: muévelo a un evento.

## Agregar una funcionalidad nueva (checklist)

1. Migración Flyway `V{n}__{descripcion}.sql` en `db/migration/`.
2. Entidad en `data/` extendiendo `BaseEntity` o `SyncableEntity`.
3. Repository en `data/`.
4. DTOs (records) en `business/dto/` con validaciones.
5. Mapper manual en `business/`.
6. Servicio en `business/`: transacciones, reglas, verificación de pertenencia.
7. Controller en `presentation/` bajo `/api/v1/...`.
8. Nuevos `ErrorCode` si hacen falta.
9. Pruebas: servicio (unitaria) + controller (`@WebMvcTest`) + repository si tiene consultas propias.
10. `./mvnw verify`.

Si el módulo no existe, crea toda la estructura del patrón aunque al inicio tenga pocas clases.

## Persistencia

### Identificadores

- Todas las entidades usan `UUID` como `@Id`.
- Las entidades **sincronizables** reciben el UUID **del cliente** (UUIDv7 generado en la tablet).
  El servidor no lo genera para ellas.
- El UUID es un identificador, **no una credencial**: toda operación verifica que el registro
  pertenezca al adulto mayor del usuario autenticado.
- Si llega un `id` existente: si es del mismo dueño, la operación es idempotente
  (devuelve el registro existente); si es de otro dueño, responde `409` con `ID_CONFLICT`.

### Entidades base (`shared/persistence`)

Como el ID viene asignado, la entidad implementa `Persistable<UUID>` para que Spring Data haga
`persist` y no un `merge` con `SELECT` previo:

```java
@MappedSuperclass
@Getter
public abstract class BaseEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Version
    private long rowVersion;                 // bloqueo optimista

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Transient
    private boolean isNew = true;

    protected BaseEntity() { }

    protected BaseEntity(UUID id) { this.id = Objects.requireNonNull(id); }

    @Override
    public boolean isNew() { return isNew; }

    @PostLoad
    @PostPersist
    void markNotNew() { this.isNew = false; }
}
```

`SyncableEntity extends BaseEntity` agrega:
- `syncVersion` (`bigint`): asignado por un trigger de PostgreSQL desde la secuencia global
  `sync_seq` en cada INSERT/UPDATE; mapeado con `@Generated(event = {INSERT, UPDATE})`.
  Es el cursor de `GET /sync/pull`. No confundir con `rowVersion`.
- `deletedAt` (`timestamptz`): borrado lógico. Las entidades sincronizables **nunca** se borran físicamente.

### Reglas JPA

- `spring.jpa.open-in-view: false`.
- `spring.jpa.hibernate.ddl-auto: validate`. El esquema lo manda Flyway, nunca Hibernate.
- Relaciones `@ManyToOne(fetch = LAZY)` siempre. Evita `@OneToMany` bidireccional salvo necesidad real.
- Para listas usa consultas con proyección o `@EntityGraph`; vigila N+1.
- Nada de lógica de negocio en entidades más allá de invariantes simples.

### Fechas y zonas horarias

- Instantes: `Instant` en Java, `timestamptz` en PostgreSQL. JVM y Hibernate en UTC
  (`hibernate.jdbc.time_zone: UTC`).
- Horas de calendario (ej. "recordar a las 8:00"): `LocalTime` / `LocalDate` + la zona horaria del
  adulto mayor (`care_recipient.time_zone`).
- Inyecta un `Clock` (bean en `shared/config`) en lugar de `Instant.now()`, para poder probar.

### Flyway

- Archivos `V{n}__{descripcion_en_snake_case}.sql`. Nunca editar una migración ya aplicada; crear una nueva.
- Tablas y columnas en `snake_case`, en inglés. Nombres de tabla en singular (`agenda_item`).
- Toda FK con índice. `NOT NULL` por defecto; nullable solo con razón.

## Capa de presentación

- Prefijo `/api/v1`. Recursos en plural y kebab-case: `/api/v1/agenda-items`.
- Controllers delgados: validan (`@Valid`), llaman al servicio y devuelven `ResponseEntity` con el código
  correcto (`201` al crear, `204` sin cuerpo, etc.).
- Nunca reciban el `recipientId` del cuerpo como fuente de verdad; se toma del usuario o dispositivo
  autenticado, o se valida contra su membresía.
- Paginación con `Pageable` y respuesta `PageResponse<T>` propia (no exponer `Page` de Spring directamente).

## Errores

- Formato **RFC 9457** con `ProblemDetail` desde un único `@RestControllerAdvice` en `shared/error`.
- `ErrorCode` es un enum con código estable y `HttpStatus` (ej. `RECIPIENT_NOT_FOUND`, `ID_CONFLICT`,
  `PAIRING_CODE_EXPIRED`). El cliente Flutter se guía por el código, no por el mensaje.
- El servicio lanza `ApiException(ErrorCode, mensaje)`; no lances `ResponseStatusException` desde servicios.
- Nunca devolver trazas de pila ni mensajes internos al cliente.

## Seguridad y datos personales (LFPDPPP)

- **No registrar en logs** teléfonos, correos, nombres, tokens, códigos OTP ni de vinculación. Usa IDs.
- Tokens de dispositivo y códigos de vinculación se guardan **como hash**, nunca en claro.
- Secretos solo por variables de entorno; nada de credenciales en `application*.yml` versionados.
- Toda lectura o cambio de datos personales relevantes pasa por `audit`.

## Convenciones de código

- Código, tablas y endpoints en **inglés**; comentarios, documentación y mensajes de commit en **español**.
- Inyección **solo por constructor** (`@RequiredArgsConstructor` + campos `final`). Nunca `@Autowired` en campos.
- DTOs y eventos como `record`.
- Lombok en entidades: `@Getter`, y `@Setter` solo donde se modifique. **Nunca `@Data`** ni
  `@EqualsAndHashCode` generado en entidades (rompe con proxies y colecciones); `equals/hashCode` por `id`.
- `@Transactional` en métodos públicos de servicio; `readOnly = true` en consultas. Nunca en controllers.
- Sin `Optional` como parámetro ni como campo; solo como retorno.
- Métodos cortos; si un servicio pasa de ~300 líneas, divídelo por caso de uso.

## Pruebas

- Servicios: unitarias con JUnit 5 + Mockito, sin contexto de Spring.
- Controllers: `@WebMvcTest` con el servicio simulado.
- Repositories y migraciones: `@DataJpaTest` contra **PostgreSQL real con Testcontainers**.
  No usar H2: no se comporta igual con `uuid`, `jsonb`, `timestamptz` ni triggers.
- Nombres: `metodo_condicion_resultadoEsperado`.
- Cada bug corregido lleva una prueba que lo reproduce.

## Qué no hacer

- No agregar datos de salud al servidor (ver Regla de oro).
- No saltarse capas ni importar `data` de otro módulo.
- No exponer entidades JPA en respuestas.
- No usar `ddl-auto: update`.
- No agregar dependencias nuevas sin mencionarlo y explicar por qué.
- No inventar versiones de librerías: si no conoces la compatible con Boot 4, dilo.
