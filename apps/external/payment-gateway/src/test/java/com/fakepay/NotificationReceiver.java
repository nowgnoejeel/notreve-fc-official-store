package com.fakepay;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

/** 스토어 대신 알림을 받는 서버. */
class NotificationReceiver {

    private final List<Notification> received = new CopyOnWriteArrayList<>();
    private final Set<String> failing = ConcurrentHashMap.newKeySet();
    private final HttpServer server;

    NotificationReceiver() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes());
            received.add(new Notification(body, exchange.getRequestHeaders().getFirst("Fakepay-Signature")));
            boolean fail = failing.removeIf(body::contains);
            exchange.sendResponseHeaders(fail ? 500 : 204, -1);
            exchange.close();
        });
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/notifications";
    }

    /** 이 결제의 첫 알림만 실패로 응답한다. */
    void failFirst(String reference) {
        failing.add(reference);
    }

    List<Notification> of(String reference) {
        return received.stream().filter(notification -> notification.body().contains(reference)).toList();
    }

    record Notification(String body, String signature) {
    }
}
