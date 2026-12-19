package com.example.demo;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final Tracer tracer;

    public OrderController(Tracer tracer) {
        this.tracer = tracer;
    }

    @PostMapping
    public Map<String, Object> createOrder(@RequestBody Map<String, Object> orderRequest) {
        String orderId = UUID.randomUUID().toString();

        // 1. Automatic context correlation: SLF4J logs automatically bind active traceId & spanId
        log.info("Processing order request: {}", orderRequest);

        // 2. Programmatic Span creation with OpenTelemetry Tracer API
        Span span = tracer.spanBuilder("calculate-discount")
                .setAttribute("order.id", orderId)
                .startSpan();

        try {
            log.info("Calculating discount for order: {}", orderId);
            processPayment(orderId);
        } finally {
            span.end();
        }

        log.info("Order successfully completed: {}", orderId);

        return Map.of(
                "orderId", orderId,
                "status", "CONFIRMED",
                "traceId", Span.current().getSpanContext().getTraceId()
        );
    }

    // 3. Declarative custom span using @WithSpan annotation
    @WithSpan("process-payment-step")
    public void processPayment(String orderId) {
        log.info("Executing payment for order {}", orderId);
        Span.current().setAttribute("payment.gateway", "stripe");
    }
}
