# Kafka Admin - RutaExpress EFT
Java 21 / Spring Boot 4.0.8. API REST administrativa separada. Reutilizar Maven Wrapper de Audit.

## Compilar
En Windows: `.\mvnw.cmd clean package`. En Linux: `./mvnw clean package`.
Las pruebas unitarias protegen los nombres de los tópicos de negocio; no necesitan Kafka.

## Ejecutar
Configurar variables de entorno `KAFKA_ADMIN_USER`, `KAFKA_ADMIN_PASSWORD` (12 caracteres como mínimo), `KAFKA_BOOTSTRAP_SERVERS` (direcciones de brokers accesibles desde el proceso). No guardar credenciales en Git. `java -jar target/ms-rutaexpress-kafka-admin-0.0.1-SNAPSHOT.jar`.
Por defecto escucha en 127.0.0.1:8091. HTTP Basic para administración interna; no publicar el puerto en Internet. Usar túnel SSH o HTTPS y control de red para acceso remoto. El cliente Kafka supone listener PLAINTEXT interno; verificar la configuración de AWS antes de desplegar.

## API (requiere rol ADMIN)
- GET /api/topics
- GET /api/topics/{name}
- POST /api/topics: {"name":"eft.admin.prueba","partitions":1,"replicationFactor":3}
- PUT /api/topics/{name}/config: {"retentionMs":86400000,"cleanupPolicy":"delete"}; también admite retentionBytes.
- PUT /api/topics/{name}/partitions: {"total":3}
- DELETE /api/topics/{name}

Las escrituras solo se permiten para nombres eft.admin.*. No se modifican shipments.events ni audit.timeline. Las particiones solo pueden aumentar; el factor de replicación se establece al crear. Kafka debe permitir la eliminación de tópicos. Crear y eliminar pueden tardar en propagarse en el clúster.

## Docker
Después de compilar: `docker build -t rutaexpress-kafka-admin:eft .`. Para AWS, integrar como servicio interno sin exponerlo públicamente; verificar red, listeners anunciados, puerto y variables. Este paquete no modifica Compose ni servidores existentes.
