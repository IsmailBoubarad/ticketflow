package com.ticketflow.bookingservice;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** Minimal stand-in for event-service: event 1 exists, every other id answers 404. */
public final class FakeEventService {

    private final HttpServer server;
    public final AtomicInteger hits = new AtomicInteger();

    public FakeEventService() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/events/", exchange -> {
            hits.incrementAndGet();
            String id = exchange.getRequestURI().getPath().substring("/api/events/".length());
            byte[] body;
            int status;
            if ("1".equals(id)) {
                status = 200;
                body = """
                        {"id":1,"title":"Concert Gnawa","venue":"Casablanca Arena","date":"2030-01-01T20:00:00","capacity":500}
                        """.getBytes(StandardCharsets.UTF_8);
            } else {
                status = 404;
                body = ("{\"status\":404,\"detail\":\"Event " + id + " not found\"}").getBytes(StandardCharsets.UTF_8);
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }
}
