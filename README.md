# cybergrid-assignment
This document provides instructions on how to run and interact with the Product API application.

## Prerequisites

- Docker and Docker Compose
- Java 21 or newer (for local development)
- Maven (for local development)

## Getting Started with Docker Compose

The easiest way to run the application is using Docker Compose, which will set up all the required services:

1. Clone the repository
2. Navigate to the project root directory
3. Set .env JWT_SECRET environment variable (sent by email) 
3. Build the application using Docker Compose build
```bash
docker compose build
```
3. Run the application using Docker Compose:

```bash
docker compose up -d
```

## API Documentation with Swagger
http://localhost:8080/swagger-ui.html
 
## Stopping the Application
docker compose down
