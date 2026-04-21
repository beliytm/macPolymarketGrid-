package com.alex.andreiev.bn.gridbot.polymarket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Runs {@code polymarket-bridge/clob-bridge.mjs} via Node (install deps with {@code npm install} there).
 */
public final class PolymarketBridgeProcess {
    private static final ObjectMapper JSON = new ObjectMapper();
    /** Кэш пути к node после первого успешного разрешения. */
    private static volatile String cachedNodeExecutable;

    /**
     * Полный путь к {@code node}: переменная {@code POLYMARKET_NODE}, затем типичные пути (Homebrew на Apple
     * Silicon / Intel), затем {@code ~/.nvm/...}. Для JavaFX без PATH из shell часто нужен Homebrew или env.
     */
    public static String resolveNodeExecutable() throws IOException {
        if (cachedNodeExecutable != null) {
            Path p = Path.of(cachedNodeExecutable);
            if (Files.isExecutable(p)) {
                return cachedNodeExecutable;
            }
            cachedNodeExecutable = null;
        }
        String fromEnv = firstNonBlank(System.getenv("POLYMARKET_NODE"), System.getenv("NODE_BINARY"));
        if (fromEnv != null) {
            Path p = Path.of(fromEnv.trim()).toAbsolutePath().normalize();
            if (Files.isExecutable(p)) {
                cachedNodeExecutable = p.toString();
                return cachedNodeExecutable;
            }
            throw new IOException("POLYMARKET_NODE / NODE_BINARY задан, но файл не исполняемый: " + p);
        }
        String[] fixed = {
            "/opt/homebrew/bin/node",
            "/usr/local/bin/node",
            "/usr/bin/node"
        };
        for (String candidate : fixed) {
            Path p = Path.of(candidate);
            if (Files.isExecutable(p)) {
                cachedNodeExecutable = p.toAbsolutePath().toString();
                return cachedNodeExecutable;
            }
        }
        Optional<Path> nvmNode = findLatestNvmNode();
        if (nvmNode.isPresent()) {
            cachedNodeExecutable = nvmNode.get().toAbsolutePath().toString();
            return cachedNodeExecutable;
        }
        throw new IOException(
            "Не найден исполняемый Node (\"node\"). Установите Node.js (https://nodejs.org) или добавьте в PATH, "
                + "либо задайте полный путь: переменная окружения POLYMARKET_NODE "
                + "(например /opt/homebrew/bin/node на Mac с Homebrew).");
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        if (b != null && !b.isBlank()) {
            return b;
        }
        return null;
    }

    private static Optional<Path> findLatestNvmNode() throws IOException {
        String home = System.getProperty("user.home");
        if (home == null || home.isBlank()) {
            return Optional.empty();
        }
        Path base = Path.of(home, ".nvm", "versions", "node");
        if (!Files.isDirectory(base)) {
            return Optional.empty();
        }
        try (Stream<Path> stream = Files.list(base)) {
            return stream
                .filter(Files::isDirectory)
                .filter(dir -> Files.isExecutable(dir.resolve("bin").resolve("node")))
                .max(Comparator.comparingLong(dir -> {
                    try {
                        return Files.getLastModifiedTime(dir).toMillis();
                    } catch (IOException e) {
                        return 0L;
                    }
                }))
                .map(dir -> dir.resolve("bin").resolve("node"));
        }
    }

    public static Path resolveBridgeDirectory() {
        Path cwd = Path.of("").toAbsolutePath();
        Path a = cwd.resolve("polymarket-bridge");
        if (Files.isDirectory(a) && Files.exists(a.resolve("clob-bridge.mjs"))) {
            return a;
        }
        Path b = cwd.getParent() != null ? cwd.getParent().resolve("polymarket-bridge") : null;
        if (b != null && Files.isDirectory(b) && Files.exists(b.resolve("clob-bridge.mjs"))) {
            return b;
        }
        return a;
    }

    public static void ensureNodeModulesPresent() throws IOException {
        Path dir = resolveBridgeDirectory();
        if (!Files.isDirectory(dir.resolve("node_modules"))) {
            throw new IOException(
                "Polymarket bridge is not installed. Run: cd " + dir.toAbsolutePath() + " && npm install");
        }
    }

    public static JsonNode run(JsonNode request) throws IOException, InterruptedException {
        ensureNodeModulesPresent();
        Path dir = resolveBridgeDirectory();
        Path script = dir.resolve("clob-bridge.mjs");
        List<String> cmd = new ArrayList<>();
        cmd.add(resolveNodeExecutable());
        cmd.add(script.toAbsolutePath().toString());
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(dir.toFile());
        // Не смешивать stderr с stdout: предупреждения Node/библиотек в stderr ломали JSON.parse в Java.
        pb.redirectErrorStream(false);
        Process p = pb.start();
        byte[] body = JSON.writeValueAsBytes(request);
        p.getOutputStream().write(body);
        p.getOutputStream().close();
        boolean done = p.waitFor(120, TimeUnit.SECONDS);
        if (!done) {
            p.destroyForcibly();
            throw new IOException("polymarket bridge timeout");
        }
        String stdout = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        String stderr = new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (p.exitValue() != 0) {
            String msg = "polymarket bridge exit " + p.exitValue() + ": " + stdout;
            if (!stderr.isEmpty()) {
                msg += " | stderr: " + stderr;
            }
            throw new IOException(msg);
        }
        JsonNode root;
        try {
            root = JSON.readTree(stdout);
        } catch (JsonProcessingException e) {
            String hint = stdout.length() > 400 ? stdout.substring(0, 400) + "…" : stdout;
            String tail = !stderr.isEmpty() ? " stderr: " + stderr : "";
            throw new IOException("polymarket bridge stdout is not valid JSON: " + hint + tail, e);
        }
        if (!root.path("ok").asBoolean(false)) {
            throw new IOException("polymarket bridge: " + root.path("error").asText(stdout));
        }
        return root;
    }
}
