package ru.itmo.profiler;

import java.lang.instrument.Instrumentation;
import java.lang.instrument.ClassFileTransformer;

public class ProfilingAgent {
    private static volatile ProfilingData data;

    public static void premain(String agentArgs, Instrumentation inst) {
        data = new ProfilingData();

        ClassFileTransformer transformer = new ProfilingTransformer();
        inst.addTransformer(transformer, true);

        // Добавляем shutdown hook для вывода отчета
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            data.printReport();
        }));

        System.out.println("Profiling agent loaded successfully!");
    }

    public static ProfilingData getData() {
        return data;
    }
}