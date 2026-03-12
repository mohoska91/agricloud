# AgriCloud Sensor Application

## Notes
Dear readers, please use the following links to access the application:
- http://localhost:8080/swagger-ui/ for Swagger UI
- http://localhost:3000/ for Grafana (admin/admin)

A microservices-based application for receiving and querying weather sensor data. The system consists of two Spring Boot services that communicate via Apache Kafka and persist data to PostgreSQL.

## Architecture

- **API Module** (Port 8080): REST API for receiving sensor data and querying metrics
- **Writer Module** (Port 8081): Kafka consumer that persists data to PostgreSQL
- **PostgreSQL**: Database for storing sensor metrics
- **Apache Kafka**: Message queue for asynchronous data processing
- **Grafana**: (Port 3000): Dashboard for visualizing sensor metrics

## Prerequisites

- Docker and Docker Compose

## Quick Start

### 1. Start Infrastructure Services

```bash
docker-compose up -d
```

This starts PostgreSQL (port 5432) and Kafka (port 9092).


The API module will automatically create the database schema using Liquibase on startup.

## API Endpoints

### Submit Sensor Metric

**POST** `/api/sensors/metrics`

Submit a new sensor metric. The data is validated and queued to Kafka for asynchronous processing.

**Request Body:**
```json
{
  "sensorId": "sensor-001",
  "metricType": "temperature",
  "value": 25.5,
  "timestamp": "2026-03-10T10:30:00Z"
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/sensors/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "sensorId": "sensor-001",
    "metricType": "temperature",
    "value": 25.5,
    "timestamp": "2026-03-10T10:30:00Z"
  }'
```

**Response:** `202 Accepted`
```
Metric received and queued for processing
```

### Query Sensor Metrics

**GET** `/api/sensors/metrics`

Query aggregated sensor metrics with various filters.

**Query Parameters:**
- `sensorIds` (optional): Comma-separated list of sensor IDs. If omitted, queries all sensors.
- `metrics` (required): Comma-separated list of metric types (e.g., "temperature,humidity")
- `statistic` (required): Aggregation type - `MIN`, `MAX`, `SUM`, or `AVERAGE`
- `startDate` (optional): ISO-8601 timestamp. Defaults to 24 hours ago.
- `endDate` (optional): ISO-8601 timestamp. Defaults to now.

**Date Range Validation:**
- Must be between 1 and 31 days
- Dates must be in ISO-8601 format

**Example 1: Average temperature for sensor-001 in the last 7 days**
```bash
curl "http://localhost:8080/api/sensors/metrics?sensorIds=sensor-001&metrics=temperature&statistic=AVERAGE&startDate=2026-03-03T00:00:00Z&endDate=2026-03-10T23:59:59Z"
```

**Example 2: Max temperature and humidity for multiple sensors**
```bash
curl "http://localhost:8080/api/sensors/metrics?sensorIds=sensor-001,sensor-002&metrics=temperature,humidity&statistic=MAX&startDate=2026-03-09T00:00:00Z&endDate=2026-03-10T23:59:59Z"
```

**Example 3: Query all sensors (last 24 hours)**
```bash
curl "http://localhost:8080/api/sensors/metrics?metrics=temperature,humidity,wind_speed&statistic=AVERAGE"
```

**Response:** `200 OK`
```json
[
  {
    "sensorId": "sensor-001",
    "metrics": {
      "temperature": 25.5,
      "humidity": 65.3
    }
  },
  {
    "sensorId": "sensor-002",
    "metrics": {
      "temperature": 22.1,
      "humidity": 70.8
    }
  }
]
```

## Stopping the Application

1. Stop infrastructure services:
```bash
docker-compose down
```

To remove all data:
```bash
docker-compose down -v
```
