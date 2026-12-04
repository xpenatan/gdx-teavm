package com.github.xpenatan.gdx.teavm.examples.runner;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

public final class ExampleWebServer {
    public static void main(String[] args) throws Exception {
        Path webapp = Path.of(args[0]).toRealPath();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", Integer.parseInt(args[1])), 0);
        server.createContext("/", e -> serve(e, webapp, false));
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        System.out.println("Serving example picker at " + uri);
        if(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try { Desktop.getDesktop().browse(uri); }
            catch(IOException e) { System.err.println("Open " + uri + " in your browser."); }
        }
        new CountDownLatch(1).await();
    }

    static void serve(HttpExchange e, Path webapp, boolean checking) throws IOException {
        String requested = e.getRequestURI().getPath();
        Path file = webapp.resolve(requested.equals("/") ? "index.html" : requested.substring(1)).normalize();
        if(!file.startsWith(webapp) || !Files.isRegularFile(file)) {
            e.sendResponseHeaders(404, -1);
            e.close();
            return;
        }
        if(checking && file.equals(webapp.resolve("index.html"))) {
            String html = Files.readString(file);
            send(e, "text/html", html.replace("<head>", "<head><script src='/__suite/capture.js'></script>"));
            return;
        }
        String mime = requested.endsWith(".wasm") ? "application/wasm" : requested.endsWith(".js") ? "text/javascript"
                : Files.probeContentType(file);
        e.getResponseHeaders().set("Content-Type", mime == null ? "application/octet-stream" : mime);
        e.sendResponseHeaders(200, Files.size(file));
        try(var body = e.getResponseBody()) { Files.copy(file, body); }
    }

    static void send(HttpExchange e, String mime, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", mime + "; charset=utf-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.sendResponseHeaders(200, bytes.length);
        try(var out = e.getResponseBody()) { out.write(bytes); }
    }
}
