package com.logwars.engine.cli;

import com.logwars.engine.alg.QueryEngine;
import com.logwars.engine.build.CsvIndexer;
import com.logwars.engine.index.IndexContext;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

@CommandLine.Command(name = "engine", mixinStandardHelpOptions = true, subcommands = {
        EngineApp.BuildCommand.class,
        EngineApp.Q1Command.class,
        EngineApp.Q2Command.class,
        EngineApp.Q3Command.class,
        EngineApp.NaiveQ1Command.class,
        EngineApp.NaiveQ2Command.class,
        EngineApp.NaiveQ3Command.class
})
public class EngineApp implements Callable<Integer> {

    public static void main(String[] args) {
        int exit = new CommandLine(new EngineApp()).execute(args);
        System.exit(exit);
    }

    @Override
    public Integer call() {
        System.err.println("Log Wars Engine CLI - specify a subcommand");
        return 0;
    }

    @CommandLine.Command(name = "build", description = "Build the index from CSV")
    static class BuildCommand implements Callable<Integer> {
        @CommandLine.Option(names = "--data", required = true)
        Path data;
        @CommandLine.Option(names = "--index", required = true)
        Path index;
        @CommandLine.Option(names = "--block-size", defaultValue = "100000")
        int blockSize;
        @CommandLine.Option(names = "--hll-precision", defaultValue = "14")
        int hllPrecision;

        @Override
        public Integer call() {
            try {
                CsvIndexer indexer = new CsvIndexer(data, index, blockSize, hllPrecision);
                indexer.build();
                return 0;
            } catch (IOException e) {
                System.err.println("Failed to build index: " + e.getMessage());
                return 1;
            }
        }
    }

    @CommandLine.Command(name = "q1", description = "Distinct user count")
    static class Q1Command implements Callable<Integer> {
        @CommandLine.Option(names = "--index", required = true)
        Path index;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;

        @Override
        public Integer call() {
            try {
                IndexContext context = new IndexContext(index);
                QueryEngine engine = new QueryEngine(context);
                long result = engine.countDistinctUsers(t1, t2);
                System.out.println(result);
                return 0;
            } catch (IOException e) {
                System.err.println("Query failed: " + e.getMessage());
                return 1;
            }
        }
    }

    @CommandLine.Command(name = "q2", description = "Top K actions")
    static class Q2Command implements Callable<Integer> {
        @CommandLine.Option(names = "--index", required = true)
        Path index;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;
        @CommandLine.Option(names = "--k", required = true)
        int k;

        @Override
        public Integer call() {
            try {
                IndexContext context = new IndexContext(index);
                QueryEngine engine = new QueryEngine(context);
                String json = engine.topKActions(t1, t2, k);
                System.out.println(json);
                return 0;
            } catch (IOException e) {
                System.err.println("Query failed: " + e.getMessage());
                return 1;
            }
        }
    }

    @CommandLine.Command(name = "q3", description = "Count user-action occurrences")
    static class Q3Command implements Callable<Integer> {
        @CommandLine.Option(names = "--index", required = true)
        Path index;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;
        @CommandLine.Option(names = "--user", required = true)
        String user;
        @CommandLine.Option(names = "--action", required = true)
        String action;

        @Override
        public Integer call() {
            try {
                IndexContext context = new IndexContext(index);
                QueryEngine engine = new QueryEngine(context);
                long result = engine.countUserAction(user, action, t1, t2);
                System.out.println(result);
                return 0;
            } catch (IOException e) {
                System.err.println("Query failed: " + e.getMessage());
                return 1;
            }
        }
    }

    private static class CsvRow {
        long timestamp;
        String user;
        String action;
    }

    private static CsvRow parseCsvRow(String line) throws IOException {
        String[] parts = line.split(",");
        if (parts.length != 3) {
            throw new IOException("Invalid CSV row: " + line);
        }
        CsvRow row = new CsvRow();
        row.timestamp = Long.parseLong(parts[0].trim());
        row.user = parts[1].trim();
        row.action = parts[2].trim();
        return row;
    }

    private static Map<String, Map<String, Integer>> naiveCounts(Path csv, long t1, long t2) throws IOException {
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(csv)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                if (firstLine && line.startsWith("timestamp,")) {
                    firstLine = false;
                    continue;
                }
                firstLine = false;
                CsvRow row = parseCsvRow(line);
                if (row.timestamp < t1 || row.timestamp > t2) {
                    continue;
                }
                counts.computeIfAbsent(row.user, u -> new HashMap<>())
                        .merge(row.action, 1, Integer::sum);
            }
        }
        return counts;
    }

    @CommandLine.Command(name = "naive-q1", description = "Naive scan distinct users")
    static class NaiveQ1Command implements Callable<Integer> {
        @CommandLine.Option(names = "--data", required = true)
        Path data;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;

        @Override
        public Integer call() {
            try {
                Map<String, Map<String, Integer>> counts = naiveCounts(data, t1, t2);
                System.out.println(counts.keySet().size());
                return 0;
            } catch (IOException e) {
                System.err.println("Naive query failed: " + e.getMessage());
                return 1;
            }
        }
    }

    @CommandLine.Command(name = "naive-q2", description = "Naive scan topK")
    static class NaiveQ2Command implements Callable<Integer> {
        @CommandLine.Option(names = "--data", required = true)
        Path data;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;
        @CommandLine.Option(names = "--k", required = true)
        int k;

        @Override
        public Integer call() {
            try {
                Map<String, Map<String, Integer>> counts = naiveCounts(data, t1, t2);
                Map<String, Integer> actionTotals = new HashMap<>();
                for (Map<String, Integer> actions : counts.values()) {
                    for (Map.Entry<String, Integer> entry : actions.entrySet()) {
                        actionTotals.merge(entry.getKey(), entry.getValue(), Integer::sum);
                    }
                }
                var sorted = actionTotals.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                                .thenComparing(Map.Entry.comparingByKey()))
                        .limit(k)
                        .map(e -> Map.of("actionId", e.getKey(), "count", e.getValue()))
                        .toList();
                System.out.println(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(sorted));
                return 0;
            } catch (IOException e) {
                System.err.println("Naive query failed: " + e.getMessage());
                return 1;
            }
        }
    }

    @CommandLine.Command(name = "naive-q3", description = "Naive scan user-action count")
    static class NaiveQ3Command implements Callable<Integer> {
        @CommandLine.Option(names = "--data", required = true)
        Path data;
        @CommandLine.Option(names = "--t1", required = true)
        long t1;
        @CommandLine.Option(names = "--t2", required = true)
        long t2;
        @CommandLine.Option(names = "--user", required = true)
        String user;
        @CommandLine.Option(names = "--action", required = true)
        String action;

        @Override
        public Integer call() {
            try {
                Map<String, Map<String, Integer>> counts = naiveCounts(data, t1, t2);
                int result = counts.getOrDefault(user, Map.of()).getOrDefault(action, 0);
                System.out.println(result);
                return 0;
            } catch (IOException e) {
                System.err.println("Naive query failed: " + e.getMessage());
                return 1;
            }
        }
    }
}
