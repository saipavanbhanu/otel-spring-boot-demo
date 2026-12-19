# OpenTelemetry Full Observability Stack Demo

This sample demonstrates end-to-end telemetry collection using **OpenTelemetry SDK** in Spring Boot alongside an **OpenTelemetry Collector Contrib** instance.

## Pipeline Architecture

- **Spring Boot App**:
  - Automatically captures spans, logs, and application metrics via `opentelemetry-spring-boot-starter`.
  - Injects `trace_id` and `span_id` into SLF4J MDC using `opentelemetry-logback-appender-1.0`.
  - Pushes telemetry via OTLP (HTTP/protobuf) to the OpenTelemetry Collector on port `4318`.
- **OpenTelemetry Collector Contrib**:
  - `otlp` receiver collects logs, spans, and metrics from Spring Boot.
  - `hostmetrics` receiver collects host CPU, RAM, storage, network, and disk metrics.
  - Routes **Traces** to **Grafana Tempo** (`tempo:4317` gRPC).
  - Routes **Logs** to **Grafana Loki** (`http://loki:3100/loki/api/v1/push`).
  - Exposes **Metrics** on port `8889` for **Prometheus**.
- **Grafana**:
  - Visualizes traces from Tempo, logs from Loki, and metrics from Prometheus in one unified UI.
  - Automatically provisioned with all data sources via `grafana-datasources.yaml`.

---

## Quickstart

### 1. Start the Observability Stack
```bash
docker compose up -d
```
*(If the stack is already running, apply the data source provisioning with: `docker compose up -d --force-recreate grafana`)*

### 2. Run the Spring Boot Application
```bash
mvn spring-boot:run
```

### 3. Generate Telemetry Data
Send sample orders to trigger spans, logs, and metrics:
```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{"item": "Laptop", "amount": 1200}'
```

The response includes the generated `traceId`:
```json
{
  "orderId": "c5f590db-3b56-42d4-ba5f-14cf1b6a2f3a",
  "status": "CONFIRMED",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

---

## Verifying Telemetry in Grafana

Access Grafana at [http://localhost:3000](http://localhost:3000) (Credentials: `admin` / `admin`).

Navigate to **Explore** (compass icon on the left sidebar) to verify each data source:

### 1. Verify Metrics (Prometheus)
- Select **Prometheus** from the data source dropdown.
- Query Spring Boot metrics:
  ```promql
  http_server_requests_seconds_count
  ```
- Query host metrics captured by the OTel collector:
  ```promql
  host_and_app_system_cpu_utilization
  ```

### 2. Verify Logs (Loki)
- Select **Loki** from the data source dropdown.
- Run a query to view logs from the application:
  ```logql
  {exporter="OTLP"}
  ```
- Expand any log row. You will see a clickable **TraceID** badge next to `trace_id`. Clicking it opens the associated trace directly in Tempo.

### 3. Verify Distributed Tracing (Tempo)
- Select **Tempo** from the data source dropdown.
- Select the **TraceQL** or **Search** tab, or paste the `traceId` from the curl response into the search field.
- You will see the waterfall trace showing:
  - Root HTTP span: `POST /orders`
  - Custom programmatic span: `calculate-discount`
  - Custom `@WithSpan` span: `process-payment-step`
