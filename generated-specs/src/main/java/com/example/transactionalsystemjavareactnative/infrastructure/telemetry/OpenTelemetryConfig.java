package com.example.transactionalsystemjavareactnative.infrastructure.telemetry;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.propagation.ContextPropagators;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * With OTEL_EXPORTER_OTLP_ENDPOINT set, registers an OTLP/HTTP exporter (service.name from OTEL_SERVICE_NAME) as the
 * global OpenTelemetry the runtime kernel traces with, unless one is already registered (the OpenTelemetry Java agent,
 * or a test harness). Without it nothing is exported and nothing connects.
 */
@Configuration
public class OpenTelemetryConfig {

    @Bean
    public OpenTelemetry openTelemetry() {
        String endpoint = System.getenv("OTEL_EXPORTER_OTLP_ENDPOINT");
        if (endpoint == null || endpoint.isBlank()) {
            return GlobalOpenTelemetry.get();
        }
        String service = System.getenv().getOrDefault("OTEL_SERVICE_NAME", "transactional-system-java-reactnative");
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .setResource(Resource.getDefault().merge(Resource.create(Attributes.of(AttributeKey.stringKey("service.name"), service))))
                .addSpanProcessor(BatchSpanProcessor.builder(
                        OtlpHttpSpanExporter.builder().setEndpoint(endpoint.replaceAll("/+$", "") + "/v1/traces").build()).build())
                .build();
        // The RED metrics of the commands (ghk.commands, ghk.command.duration), every OTEL_METRIC_EXPORT_INTERVAL ms (60 s).
        io.opentelemetry.sdk.metrics.SdkMeterProvider meterProvider = io.opentelemetry.sdk.metrics.SdkMeterProvider.builder()
            .setResource(Resource.getDefault().merge(Resource.create(Attributes.of(AttributeKey.stringKey("service.name"), service))))
            .registerMetricReader(io.opentelemetry.sdk.metrics.export.PeriodicMetricReader.builder(
                io.opentelemetry.exporter.otlp.http.metrics.OtlpHttpMetricExporter.builder().setEndpoint(endpoint.replaceAll("/+$", "") + "/v1/metrics").build())
                .setInterval(java.time.Duration.ofMillis(Long.parseLong(System.getenv().getOrDefault("OTEL_METRIC_EXPORT_INTERVAL", "60000")))).build())
            .build();
        try {
            return OpenTelemetrySdk.builder()
                    .setTracerProvider(tracerProvider)
                    .setMeterProvider(meterProvider)
                    .setPropagators(ContextPropagators.create(W3CTraceContextPropagator.getInstance()))
                    .buildAndRegisterGlobal();
        } catch (IllegalStateException alreadyRegistered) {
            tracerProvider.close();
            meterProvider.close();
            return GlobalOpenTelemetry.get();
        }
    }

    @Bean
    public Tracer tracer(OpenTelemetry openTelemetry) {
        return openTelemetry.getTracer("com.example.transactionalsystemjavareactnative", "1.0.0");
    }
}
