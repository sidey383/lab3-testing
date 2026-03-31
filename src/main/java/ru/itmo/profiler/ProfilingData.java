package ru.itmo.profiler;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ProfilingData {

    private static final Map<String, MethodStats> stats = new ConcurrentHashMap<>();

    public static void recordMethodCall(String methodName, long durationNanos) {
        MethodStats methodStats = stats.computeIfAbsent(methodName,
                k -> new MethodStats());
        methodStats.addCall(durationNanos);
    }

    public void printReport() {
        String reportContent = buildReportContent();

        String fileName = getNextReportFileName("report", ".txt");
        Path filePath = Paths.get(fileName);

        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath.toFile()))) {
            writer.print(reportContent);
            System.out.println("Report saved to: " + filePath.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to save report: " + e.getMessage());
            System.out.println(reportContent);
        }
    }

    private String buildReportContent() {
        StringBuilder sb = new StringBuilder();

        sb.append("\n").append("=".repeat(100)).append("\n");
        sb.append("PROFILING REPORT\n");
        sb.append("=".repeat(100)).append("\n");

        if (stats.isEmpty()) {
            sb.append("No methods were profiled.\n");
            return sb.toString();
        }

        sb.append(String.format("%-60s | %10s | %15s | %12s\n",
                "Method", "Calls", "Total Time (ms)", "Avg Time (μs)"));
        sb.append("-".repeat(100)).append("\n");

        stats.entrySet().stream()
                .sorted((e1, e2) -> Long.compare(
                        e2.getValue().getTotalTime(),
                        e1.getValue().getTotalTime()))
                .forEach(entry -> {
                    String methodName = entry.getKey();
                    MethodStats methodStats = entry.getValue();

                    String displayName = methodName.length() > 58 ?
                            methodName.substring(0, 55) + "..." : methodName;

                    sb.append(String.format("%-60s | %,10d | %,15.2f | %,12.2f\n",
                            displayName,
                            methodStats.getCallCount(),
                            methodStats.getTotalTime() / 1_000_000.0,
                            methodStats.getAvgTime() / 1_000.0));
                });

        sb.append("=".repeat(100)).append("\n");
        sb.append("Total methods profiled: ").append(stats.size()).append("\n");

        MethodStats totalStats = calculateTotalStats();
        sb.append(String.format("Total time spent in profiled methods: %.2f ms\n",
                totalStats.getTotalTime() / 1_000_000.0));
        sb.append(String.format("Total method calls: %,d\n", totalStats.getCallCount()));
        sb.append("=".repeat(100)).append("\n");

        return sb.toString();
    }

    private String getNextReportFileName(String baseName, String extension) {
        String pattern = baseName + "-(\\d+)" + extension;
        Pattern p = Pattern.compile(pattern);

        int maxNumber = 0;

        Path currentDir = Paths.get(".");

        try (var stream = Files.list(currentDir)) {
            maxNumber = stream.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.matches(pattern.replace("\\", "\\\\")))
                    .mapToInt(name -> {
                        Matcher m = p.matcher(name);
                        if (m.matches()) {
                            return Integer.parseInt(m.group(1));
                        } else {
                            return 0;
                        }
                    })
                    .max().orElse(0);
        } catch (IOException e) {
            System.err.println("Warning: Could not scan directory for existing reports: " + e.getMessage());
        }

        return baseName + "-" + (maxNumber + 1) + extension;
    }

    private MethodStats calculateTotalStats() {
        MethodStats total = new MethodStats();
        stats.values().forEach(total::addStats);
        return total;
    }

    static class MethodStats {
        private final AtomicLong callCount = new AtomicLong(0);
        private final AtomicLong totalTime = new AtomicLong(0);

        void addCall(long durationNanos) {
            callCount.incrementAndGet();
            totalTime.addAndGet(durationNanos);
        }

        void addStats(MethodStats other) {
            callCount.addAndGet(other.callCount.get());
            totalTime.addAndGet(other.totalTime.get());
        }

        long getCallCount() {
            return callCount.get();
        }

        long getTotalTime() {
            return totalTime.get();
        }

        double getAvgTime() {
            return callCount.get() == 0 ? 0 :
                    (double) totalTime.get() / callCount.get();
        }
    }
}
