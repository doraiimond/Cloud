# Cloud

Aplicación web (usuarios, testers y eventos) con arquitectura de mensajería: el backend registra cada acción como un evento y lo publica en **RabbitMQ** (colas de procesamiento y notificaciones) y en **Kafka** (historial y analítica).

## Estructura

| Carpeta | Contenido |
|---|---|
| `spring/spring/` | Backend Spring Boot (JPA + MySQL, RabbitMQ, Kafka) |
| `spring/frontend/` | Frontend React + Vite con login Azure (MSAL) |
| `kafka/` | `docker-compose.yml`: 3 nodos Zookeeper, 3 brokers Kafka y Kafka UI |
| `rabbitmq/` | `docker-compose.yml`: clúster RabbitMQ de 3 nodos |
| `docs/` | Guías de Docker y de Kafka |

## Cómo levantar la mensajería

```bash
cp kafka/.env.example kafka/.env
cp rabbitmq/.env.example rabbitmq/.env     # completar clave y cookie
docker compose up -d                       # raíz: levanta Kafka + RabbitMQ
```

Detalle y comprobaciones en [docs/DOCKER.md](docs/DOCKER.md). Tópicos y consumer groups en [docs/KAFKA.md](docs/KAFKA.md).

## Configuración del backend

Los parámetros de conexión (MySQL, RabbitMQ y Kafka) están en `spring/spring/src/main/resources/application.yml`. Las claves se entregan por variables de entorno: copiar `spring/.env.example` como `spring/.env`.
