# Docker: Kafka, Kafka UI y RabbitMQ

## Archivos

| Archivo | Qué levanta |
|---|---|
| `kafka/docker-compose.yml` | 3 nodos Zookeeper, 3 brokers Kafka y Kafka UI |
| `rabbitmq/docker-compose.yml` | Clúster RabbitMQ de 3 nodos |
| `docker-compose.yml` (raíz) | Incluye los dos anteriores (requiere Docker Compose 2.20 o superior) |

## Variables

Cada carpeta tiene su `.env.example`. Se copia como `.env` (ignorado por git) y se completa.

| Variable | Dónde | Para qué |
|---|---|---|
| `KAFKA_ADVERTISED_HOST` | `kafka/.env` | Dirección que Kafka entrega a los clientes. En la EC2 va la **IP privada** |
| `KAFKA_UI_PORT` | `kafka/.env` | Puerto de Kafka UI (8081, el que usa el frontend) |
| `RABBITMQ_ERLANG_COOKIE` | `rabbitmq/.env` | Clave interna entre los nodos del clúster |
| `RABBITMQ_DEFAULT_PASS` | `rabbitmq/.env` | Clave del usuario de RabbitMQ |

## Arranque y detención

```bash
# Todo junto (desde la raíz)
docker compose up -d
docker compose down

# O por separado
cd kafka && docker compose up -d
cd rabbitmq && docker compose up -d
```

## Puertos

| Puerto | Servicio |
|---|---|
| 9092, 9093, 9094 | Brokers Kafka 1, 2 y 3 |
| 8081 | Kafka UI |
| 5673 | RabbitMQ (AMQP) |
| 15673 | RabbitMQ (panel de administración) |

Zookeeper (2181, 2888, 3888) no se publica: solo se usa dentro de la red `kafka-net`.

## En una EC2

- Usar `KAFKA_ADVERTISED_HOST` con la IP privada de la máquina. Si queda en `localhost`, los clientes conectan al primer broker y después fallan.
- La pila completa (3 Zookeeper, 3 brokers, Kafka UI y 3 nodos RabbitMQ) necesita al menos 8 GB de RAM.
- En el Security Group, abrir 9092-9094, 5673 y 15673 solo desde el Security Group del backend. No exponer Kafka UI a Internet.
- Si hay un RabbitMQ instalado sin Docker usando el puerto 5673, detenerlo antes de levantar el compose.

## Verificación

```bash
# Estado de los contenedores (todos deben quedar "healthy")
docker compose ps

# Zookeeper: debe haber un LEADER y dos FOLLOWER
docker logs zookeeper1 2>&1 | grep -iE "leading|following"
docker logs zookeeper2 2>&1 | grep -iE "leading|following"
docker logs zookeeper3 2>&1 | grep -iE "leading|following"

# Brokers registrados en Zookeeper: debe responder [1, 2, 3]
docker exec kafka1 zookeeper-shell zookeeper1:2181 ls /brokers/ids

# Tópicos (los crea el backend al arrancar)
docker exec kafka1 kafka-topics --bootstrap-server kafka1:29092 --describe

# RabbitMQ: deben aparecer rabbit1, rabbit2 y rabbit3 en Running Nodes
docker exec rabbit1 rabbitmqctl cluster_status
```

Paneles: Kafka UI en `http://IP:8081` y RabbitMQ en `http://IP:15673`.
