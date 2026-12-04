package com.github.xpenatan.gdx.teavm.examples.runner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public final class ExampleVerifier {
    record Result(String target, String id, String coverage, String status, String detail, double seconds) {}

    public static void main(String[] args) throws Exception {
        Path reports = Files.createDirectories(Path.of(args[0]));
        Path run = Files.createTempDirectory(reports, "run-");
        int timeout = Integer.parseInt(args[1]);
        if(timeout < 1) throw new IllegalArgumentException("exampleTimeout must be positive (seconds)");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            // Gradle can interrupt a sweep while its browser or native application is still running.
            for(ProcessHandle child : ProcessHandle.current().descendants().toList()) child.destroyForcibly();
        }, "gdx-example-process-cleanup"));
        List<Result> results = new ArrayList<>();
        System.out.println("Example reports: " + run);
        for(int i = 3; i < args.length; i += 3) {
            String target = args[i];
            Path manifest = Path.of(args[i + 1]);
            Path app = Path.of(args[i + 2]);
            Path targetDir = Files.createDirectories(run.resolve(target));
            List<String[]> cases = Files.readAllLines(manifest).stream().map(line -> line.split("\\|", 3)).toList();
            boolean checkWeb = (target.equals("js") || target.equals("wasm")) && cases.stream().anyMatch(fields ->
                    fields[1].equals("check") || fields[1].equals("smoke"));
            try(BrowserChecks browser = checkWeb ? new BrowserChecks(args[2], targetDir) : null) {
                for(String[] fields : cases) {
                    String id = fields[0], coverage = fields[1], note = fields[2];
                    long start = System.nanoTime();
                    String status = "PASS", detail = note;
                    if(coverage.equals("manual") || coverage.equals("skip")) {
                        status = "SKIP";
                    } else {
                        Path dir = Files.createDirectories(targetDir.resolve(id));
                        try {
                            if(browser == null) checkNative(app, id, dir, timeout);
                            else browser.check(app, id, dir, timeout);
                        } catch(Exception e) {
                            status = "FAIL";
                            detail = e.toString();
                        }
                    }
                    Result result = new Result(target, id, coverage, status, detail, (System.nanoTime() - start) / 1e9);
                    results.add(result);
                    System.out.printf("%s  %s  %s  [%s] %s%n", status, target, id, coverage, detail);
                }
            } catch(Exception e) {
                results.add(new Result(target, "suite-setup", "setup", "FAIL", e.toString(), 0));
                System.err.println(target + " setup failed: " + e);
            }
        }
        writeReport(results, run.resolve("TEST-examples.xml"));
        long failures = results.stream().filter(r -> r.status.equals("FAIL")).count();
        long skipped = results.stream().filter(r -> r.status.equals("SKIP")).count();
        System.out.printf("Examples: %d passed, %d failed, %d skipped. Report: %s%n",
                results.size() - failures - skipped, failures, skipped, run.resolve("TEST-examples.xml"));
        if(failures > 0 || results.isEmpty()) throw new IllegalStateException("Example verification failed");
    }

    private static void checkNative(Path app, String id, Path dir, int timeout) throws Exception {
        Path log = dir.resolve("console.log");
        Process process = new ProcessBuilder(app.toString(), "--check", id).directory(app.getParent().toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            if(!process.waitFor(timeout, TimeUnit.SECONDS)) throw new IOException("Timed out after " + timeout + "s; see " + log);
            if(process.exitValue() != 0) throw new IOException("Native exit " + process.exitValue() + "; see " + log);
            boolean passed = false;
            try(var reader = Files.newBufferedReader(log)) {
                String line;
                while((line = reader.readLine()) != null) {
                    if(line.startsWith("GDX-EXAMPLE FAIL " + id + " ")) throw new IOException(line + "; see " + log);
                    if(line.equals("GDX-EXAMPLE PASS " + id)) passed = true;
                }
            }
            if(!passed) throw new IOException("Process exited without a PASS for " + id + "; see " + log);
        } finally {
            if(process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    private static void writeReport(List<Result> results, Path path) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element suite = doc.createElement("testsuite");
        doc.appendChild(suite);
        suite.setAttribute("name", "gdx-teavm examples");
        suite.setAttribute("tests", String.valueOf(results.size()));
        suite.setAttribute("failures", String.valueOf(results.stream().filter(r -> r.status.equals("FAIL")).count()));
        suite.setAttribute("skipped", String.valueOf(results.stream().filter(r -> r.status.equals("SKIP")).count()));
        for(Result result : results) {
            Element test = doc.createElement("testcase");
            suite.appendChild(test);
            test.setAttribute("classname", result.target);
            test.setAttribute("name", result.id + " [" + result.coverage + "]");
            test.setAttribute("time", String.valueOf(result.seconds));
            if(!result.status.equals("PASS") || !result.detail.isEmpty()) {
                String tag = result.status.equals("FAIL") ? "failure" : result.status.equals("SKIP") ? "skipped" : "system-out";
                Element message = doc.createElement(tag);
                message.setTextContent(result.detail.replaceAll("[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f]", ""));
                test.appendChild(message);
            }
        }
        var transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.transform(new DOMSource(doc), new StreamResult(path.toFile()));
    }
}
