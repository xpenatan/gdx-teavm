package com.github.xpenatan.gdx.teavm.examples.runner;

import static com.github.xpenatan.gdx.teavm.examples.runner.ExampleWebServer.send;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** The browser polls a local control page. Each game gets a new origin for isolated browser storage. */
final class BrowserChecks implements AutoCloseable {
    private final HttpServer control;
    private final Path browser;
    private final Path profile;
    private final Path logs;
    private final Set<Integer> usedGamePorts = new HashSet<>();
    private volatile String current = "";
    private Process process;

    BrowserChecks(String executable, Path logs) throws IOException {
        this.browser = findBrowser(executable);
        this.logs = logs;
        profile = Files.createTempDirectory("gdx-teavm-browser-");
        control = localServer();
        control.createContext("/current", e -> send(e, "text/plain", current));
        control.createContext("/", e -> resource(e, "controller.html", "text/html"));
        control.start();
    }

    void check(Path webapp, String id, Path dir, int timeout) throws Exception {
        Path log = Files.createFile(dir.resolve("console.log"));
        CompletableFuture<String> result = new CompletableFuture<>();
        HttpServer game = newGameServer();
        game.createContext("/__suite/capture.js", e -> resource(e, "capture.js", "text/javascript"));
        game.createContext("/__suite/log", e -> {
            byte[] text = e.getRequestBody().readNBytes(64 * 1024);
            if(Files.size(log) < 2 * 1024 * 1024) Files.write(log, text, StandardOpenOption.APPEND);
            send(e, "text/plain", "");
        });
        game.createContext("/__suite/screenshot", e -> {
            Files.write(dir.resolve("failure.png"), e.getRequestBody().readNBytes(8 * 1024 * 1024));
            send(e, "text/plain", "");
        });
        game.createContext("/__suite/result", e -> {
            String payload = new String(e.getRequestBody().readNBytes(64 * 1024), StandardCharsets.UTF_8);
            send(e, "text/plain", "");
            result.complete(payload);
        });
        game.createContext("/", e -> ExampleWebServer.serve(e, webapp, true));
        game.start();
        try {
            current = url(game) + "?example=" + URLEncoder.encode(id, StandardCharsets.UTF_8) + "&check=1";
            if(process == null || !process.isAlive()) launchBrowser();
            // A browser crash must wake the host even if the game never reports a result.
            Object value = CompletableFuture.anyOf(result, process.onExit()).get(timeout, TimeUnit.SECONDS);
            if(!(value instanceof String response)) throw new IOException("Browser exited before reporting " + id);
            if(!response.equals("PASS " + id)) throw new IOException(response + " (see " + log + ")");
        } catch(TimeoutException e) {
            stopBrowser();
            throw new IOException("Timed out after " + timeout + "s; see " + log);
        } finally {
            current = "";
            game.stop(0);
        }
    }

    private void launchBrowser() throws IOException {
        List<String> args = List.of(browser.toString(), "--headless=new",
                "--user-data-dir=" + profile, "--window-size=960,640", "--no-first-run", "--no-default-browser-check",
                "--disable-background-timer-throttling", "--disable-renderer-backgrounding", "--enable-unsafe-swiftshader",
                url(control));
        process = new ProcessBuilder(args).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(logs.resolve("browser.log").toFile())).start();
    }

    private static Path findBrowser(String explicit) throws IOException {
        if(!explicit.isBlank()) {
            Path path = Path.of(explicit).toAbsolutePath();
            if(Files.isRegularFile(path)) return path;
            throw new IOException("exampleBrowser executable does not exist: " + path);
        }
        List<Path> candidates = new ArrayList<>();
        for(String variable : List.of("ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA")) {
            String root = System.getenv(variable);
            if(root == null) continue;
            candidates.add(Path.of(root, "Google/Chrome/Application/chrome.exe"));
            candidates.add(Path.of(root, "Microsoft/Edge/Application/msedge.exe"));
        }
        candidates.add(Path.of("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"));
        candidates.add(Path.of("/Applications/Chromium.app/Contents/MacOS/Chromium"));
        candidates.add(Path.of("/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge"));
        for(String dir : System.getenv().getOrDefault("PATH", "").split(java.io.File.pathSeparator)) {
            for(String name : List.of("chromium", "chromium-browser", "google-chrome", "microsoft-edge"))
                candidates.add(Path.of(dir, name));
        }
        return candidates.stream().filter(Files::isRegularFile).findFirst()
                .orElseThrow(() -> new IOException("Install Chrome, Chromium or Edge, or set -PexampleBrowser=/path/to/browser"));
    }

    private HttpServer newGameServer() throws IOException {
        while(true) {
            HttpServer server = localServer();
            if(usedGamePorts.add(server.getAddress().getPort())) return server;
            server.start();
            server.stop(0);
        }
    }

    private static HttpServer localServer() throws IOException {
        return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    private static void resource(HttpExchange e, String name, String mime) throws IOException {
        try(var in = BrowserChecks.class.getResourceAsStream("/" + name)) {
            if(in == null) throw new IOException("Missing verifier resource " + name);
            send(e, mime, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private void stopBrowser() {
        if(process == null || !process.isAlive()) return;
        var children = process.descendants().toList();
        process.destroy();
        try {
            if(!process.waitFor(2, TimeUnit.SECONDS)) process.destroyForcibly().waitFor();
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            children.forEach(p -> { if(p.isAlive()) p.destroyForcibly(); });
        }
    }

    @Override public void close() throws IOException {
        stopBrowser();
        control.stop(0);
        try(var paths = Files.walk(profile)) {
            for(Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        } catch(IOException e) {
            System.err.println("Browser profile cleanup: " + e.getMessage());
        }
    }
}
