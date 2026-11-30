# Kafka en el proyecto

## Tópicos

Los crea el backend al arrancar (`KafkaTopicConfig`). Los valores se cambian en `application.yml` o con variables de entorno.

| Tópico | Para qué | Particiones | Réplicas | min.insync.replicas | Retención | cleanup.policy |
|---|---|---|---|---|---|---|
| `cloud.events.v1` | Historial de eventos del sistema | 3 | 3 | 2 | 7 días | delete |
| `cloud.notifications.v1` | Avisos transitorios | 3 | 3 | 2 | 1 día | delete |

**Por qué estos valores**

- **3 particiones:** permiten hasta 3 consumidores del mismo grupo leyendo en paralelo (coincide con `concurrency: 3`).
- **3 réplicas y min.insync.replicas 2:** cada partición tiene copia en los 3 brokers y una escritura solo se confirma cuando al menos 2 copias la tienen. El clúster tolera la caída de un broker sin perder datos.
- **Retención distinta:** el historial de eventos sirve para consultar y reprocesar durante una semana. Las notificaciones pierden valor rápido, así que 1 día basta.
- **cleanup.policy delete:** los mensajes se borran por antigüedad. `compact` se usaría si importara solo el último valor por clave.

El sufijo `v1` indica la versión del formato del mensaje.

## Consumer groups

| Grupo | Tópico | Hilos |
|---|---|---|
| `cloud-events-consumer` | `cloud.events.v1` | 3 |
| `cloud-notifications-consumer` | `cloud.notifications.v1` | 3 |

- Cada grupo lleva su propio marcador (offset) por partición.
- Con **dos copias del backend** en el mismo grupo, Kafka reparte las particiones entre ellas.
- Un grupo **nuevo** que lea el mismo tópico recibe todos los mensajes desde el principio (`auto-offset-reset: earliest`).

## Entrega de mensajes

- **Productor:** `acks: all`, `enable.idempotence: true` y 3 reintentos. La clave del mensaje es el `eventId`, así que los mensajes del mismo evento mantienen su orden dentro de una partición.
- **Consumidor:** `enable-auto-commit: false` y `ack-mode: record`. El offset se guarda después de procesar cada mensaje; si el backend se cae, el mensaje pendiente se vuelve a leer.

Los parámetros de conexión están en `spring/spring/src/main/resources/application.yml`, sección `spring.kafka`.
