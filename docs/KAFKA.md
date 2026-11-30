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
