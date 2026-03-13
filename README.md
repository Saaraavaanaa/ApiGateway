## ApiGateway (Spring Cloud Gateway)

This project is a Spring Boot 3 / Spring Cloud Gateway service that sits in front of your backend microservices.  
Right now it mainly fronts the **LMS** service and will also front any future services you add.

### Tech stack

- **Language**: Java 17  
- **Frameworks**: Spring Boot 3.2.x, Spring Cloud Gateway, Spring Security  
- **Auth**: JWT validation in a global filter  

### Folder structure (important packages)

- **`src/main/java/org/apigateway`**
  - **`ApiGatewayApplication`**: Main Spring Boot entrypoint.
  - **`config`**
    - `SecurityConfig`: Configures Spring Security for the gateway (public vs secured routes).
    - `CorsConfig`: CORS configuration if you expose the gateway to browsers.
  - **`routes`**
    - `RouteConfig`: Defines the routing rules, e.g.:
      - `/users/**` → user-related service
      - `/api/v1/**` → LMS service at `http://localhost:8082`
  - **`filter`**
    - `LoggingFilter`: Logs incoming requests (HTTP method + URL).
    - `ResponseTimeFilter`: Measures how long each request takes and logs the duration.
    - `RateLimitFilter`: Simple in‑memory rate limiter based on client IP (blocks too many requests in a time window).
    - `JwtAuthenticationFilter`: Global filter that validates JWT tokens before forwarding to downstream services.
  - **`exception`**
    - `JwtErrorHandler`, `RateLimitErrorHandler`: Centralized error handling for gateway‑level failures.
  - **`util`**
    - `JwtUtil`, `RequestInfo`: Utility classes for parsing tokens and request metadata.

- **`src/main/resources`**
  - `application.yml`: Basic application config (e.g. `server.port=8080`, `spring.application.name=api-gateway`).

### Gateway filter pipeline and request flow

#### Filter responsibilities

When a request comes into the gateway, it passes through several filters before it is sent to the downstream application:

1. **`LoggingFilter`** – logs the HTTP method and URL of every incoming request.
2. **`RateLimitFilter`** – checks the number of requests coming from a client IP within a time window; if the limit is exceeded it returns HTTP 429 with a JSON error.
3. **`JwtAuthenticationFilter`** – for protected routes, validates the `Authorization: Bearer <token>` header; invalid or missing tokens result in HTTP 401 with a JSON error.
4. **`ResponseTimeFilter`** – wraps the downstream call and logs how long the request took.

If everything is valid, the request is routed to the correct backend service.

#### Flow: client → ApiGateway → LMS

```mermaid
flowchart LR
  client[Client] --> gateway[ApiGateway]

  subgraph gatewayFilters[ApiGateway Filters]
    logF[LoggingFilter]
    rateF[RateLimitFilter]
    jwtF[JwtAuthenticationFilter]
    timeF[ResponseTimeFilter]
  end

  gateway --> logF --> rateF --> jwtF --> timeF --> lmsService[LMS Service (8082)]
```

- The client sends HTTP requests to the **ApiGateway** (default: `http://localhost:8080`).
- For paths matching `/api/v1/**`, the gateway forwards the request to the **LMS** service running on `http://localhost:8082` (after passing the filters above).
- Some routes (for example `POST /api/v1/auth/login`) are configured as **public**; they bypass JWT validation but still go through logging, rate limiting and response‑time tracking.

### Example usage with LMS

1. **Login through LMS (public route through the gateway)**
   - URL: `POST http://localhost:8080/api/v1/auth/login`
   - Body (example):

     ```json
     {
       "username": "admin",
       "password": "admin123"
     }
     ```

   - Response: JSON containing a JWT token, for example:

     ```json
     {
       "token": "<JWT_TOKEN_HERE>"
     }
     ```

2. **Call a protected LMS endpoint through the gateway**
   - URL: `GET http://localhost:8080/api/v1/library`
   - Headers:

     ```text
     Authorization: Bearer <JWT_TOKEN_HERE>
     ```

   - The gateway validates the token and forwards the request to LMS (`GET http://localhost:8082/api/v1/library`).

### Running the ApiGateway

**Prerequisites**

- Java 17 installed  
- Maven installed  
- The LMS service running on `http://localhost:8082`

**Build**

```bash
mvn clean install
```

**Run (development)**

```bash
mvn spring-boot:run
```

**Run from JAR**

```bash
java -jar target/ApiGateWay-1.0-SNAPSHOT.jar
```

The gateway will start (by default) on `http://localhost:8080`.

### Upstream / downstream services

Today, the main downstream service is:

- **LMS**: Library Management microservice (REST API on port `8082`).

In the future, you can add more services by:

- Defining new routes in `RouteConfig`.
- Pointing them to the correct `uri` for each microservice.
- Reusing the same gateway‑level authentication, logging, and rate‑limiting filters.

