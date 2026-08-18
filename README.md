Rate Limiter (Spring Boot + Redis)

This project implements a distributed token-bucket rate limiter keyed by API key.

Features:
- Spring Boot (Maven, Java 17)
- Redis-backed token bucket (atomic Lua script)
- Example endpoint: GET /api/test
- Send API key in header: X-API-KEY

Defaults:
- 100 requests per minute
- Burst capacity: 20

Run locally (using Docker + mvnw wrapper):
1. Ensure Docker is installed and running.
2. Make mvnw executable on Unix: chmod +x ./mvnw
3. Start services: docker-compose up --build
4. Call the endpoint: curl -H "X-API-KEY: my-key" http://localhost:8080/api/test

Convenience:
- Use ./mvnw <maven-args> to run Maven via Docker if you don't have mvn installed locally (Windows: mvnw.cmd).
- Docker Compose starts Redis (redis:6379) and builds/runs the Spring Boot app.

Run without Docker (if you have mvn):
1. Start Redis on localhost:6379
2. mvn -DskipTests package
3. mvn spring-boot:run

Adjust capacity/refill in ApiKeyRateLimitFilter.java
