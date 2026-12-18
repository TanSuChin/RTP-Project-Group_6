
package realsystem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ChargingAnalytics {

    // Stores charging session information for analysis
    public static class ChargingRecord {

        private final int sessionId;
        private final String vehicleId;
        private final int portId;
        private final int chargingProgress;
        private final String sessionStatus;

        public ChargingRecord(
                int sessionId,
                String vehicleId,
                int portId,
                int chargingProgress,
                String sessionStatus
        ) {
            this.sessionId = sessionId;
            this.vehicleId = vehicleId;
            this.portId = portId;
            this.chargingProgress = chargingProgress;
            this.sessionStatus = sessionStatus;
        }

        public int getSessionId() {
            return sessionId;
        }

        public String getVehicleId() {
            return vehicleId;
        }

        public int getPortId() {
            return portId;
        }

        public int getChargingProgress() {
            return chargingProgress;
        }

        public String getSessionStatus() {
            return sessionStatus;
        }
    }


    public static class AnalyticsResult {

        private final long totalSessions;
        private final long completedSessions;
        private final long activeSessions;
        private final double averageProgress;
        private final long uniqueVehicles;
        private final double processingTimeMs;

        public AnalyticsResult(
                long totalSessions,
                long completedSessions,
                long activeSessions,
                double averageProgress,
                long uniqueVehicles,
                double processingTimeMs
        ) {
            this.totalSessions = totalSessions;
            this.completedSessions = completedSessions;
            this.activeSessions = activeSessions;
            this.averageProgress = averageProgress;
            this.uniqueVehicles = uniqueVehicles;
            this.processingTimeMs = processingTimeMs;
        }

        public long getTotalSessions() {
            return totalSessions;
        }

        public long getCompletedSessions() {
            return completedSessions;
        }

        public long getActiveSessions() {
            return activeSessions;
        }

        public double getAverageProgress() {
            return averageProgress;
        }

        public long getUniqueVehicles() {
            return uniqueVehicles;
        }

        public double getProcessingTimeMs() {
            return processingTimeMs;
        }
    }


    public static List<ChargingRecord> getChargingHistory()
            throws SQLException {

        List<ChargingRecord> records = new ArrayList<>();

        String sql = """
            SELECT
                session_id,
                vehicle_id,
                port_id,
                charging_progress,
                session_status
            FROM charging_sessions
            ORDER BY session_id
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            if (connection == null) {
                throw new SQLException("Database connection unavailable.");
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    ChargingRecord record = new ChargingRecord(
                            result.getInt("session_id"),
                            result.getString("vehicle_id"),
                            result.getInt("port_id"),
                            result.getInt("charging_progress"),
                            result.getString("session_status")
                    );

                    records.add(record);
                }
            }
        }

        System.out.println(
                "Charging history records retrieved: " + records.size()
        );

        return records;
    }


    public static AnalyticsResult analyzeSequential(
            List<ChargingRecord> records
    ) {

        long startTime = System.nanoTime();

        long totalSessions = records.stream()
                .count();

        long completedSessions = records.stream()
                .filter(record ->
                        "Completed".equalsIgnoreCase(record.getSessionStatus()))
                .count();

        long activeSessions = records.stream()
                .filter(record ->
                        "Charging".equalsIgnoreCase(record.getSessionStatus()))
                .count();

        double averageProgress = records.stream()
                .mapToInt(ChargingRecord::getChargingProgress)
                .average()
                .orElse(0.0);

        long uniqueVehicles = records.stream()
                .map(ChargingRecord::getVehicleId)
                .distinct()
                .count();

        long endTime = System.nanoTime();

        double processingTimeMs =
                (endTime - startTime) / 1_000_000.0;

        return new AnalyticsResult(
                totalSessions,
                completedSessions,
                activeSessions,
                averageProgress,
                uniqueVehicles,
                processingTimeMs
        );
    }


    public static AnalyticsResult analyzeParallel(
            List<ChargingRecord> records
    ) {

        long startTime = System.nanoTime();

        long totalSessions = records.parallelStream()
                .count();

        long completedSessions = records.parallelStream()
                .filter(record ->
                        "Completed".equalsIgnoreCase(record.getSessionStatus()))
                .count();

        long activeSessions = records.parallelStream()
                .filter(record ->
                        "Charging".equalsIgnoreCase(record.getSessionStatus()))
                .count();

        double averageProgress = records.parallelStream()
                .mapToInt(ChargingRecord::getChargingProgress)
                .average()
                .orElse(0.0);

        long uniqueVehicles = records.parallelStream()
                .map(ChargingRecord::getVehicleId)
                .distinct()
                .count();

        long endTime = System.nanoTime();

        double processingTimeMs =
                (endTime - startTime) / 1_000_000.0;

        return new AnalyticsResult(
                totalSessions,
                completedSessions,
                activeSessions,
                averageProgress,
                uniqueVehicles,
                processingTimeMs
        );
    }


    public static void comparePerformance() throws SQLException {

        // Retrieve charging history once
        List<ChargingRecord> records = getChargingHistory();

        System.out.println("\n========== CHARGING ANALYTICS ==========");

        System.out.println("Total records: " + records.size());

        // Sequential analysis
        AnalyticsResult sequentialResult = analyzeSequential(records);

        // Parallel analysis
        AnalyticsResult parallelResult = analyzeParallel(records);

        System.out.println("\n--- Sequential Stream Results ---");

        System.out.println("Total Sessions: "
                + sequentialResult.getTotalSessions());

        System.out.println("Completed Sessions: "
                + sequentialResult.getCompletedSessions());

        System.out.println("Active Sessions: "
                + sequentialResult.getActiveSessions());

        System.out.println("Average Progress: "
                + sequentialResult.getAverageProgress() + "%");

        System.out.println("Unique Vehicles: "
                + sequentialResult.getUniqueVehicles());

        System.out.println("Processing Time: "
                + sequentialResult.getProcessingTimeMs() + " ms");


        System.out.println("\n--- Parallel Stream Results ---");

        System.out.println("Total Sessions: "
                + parallelResult.getTotalSessions());

        System.out.println("Completed Sessions: "
                + parallelResult.getCompletedSessions());

        System.out.println("Active Sessions: "
                + parallelResult.getActiveSessions());

        System.out.println("Average Progress: "
                + parallelResult.getAverageProgress() + "%");

        System.out.println("Unique Vehicles: "
                + parallelResult.getUniqueVehicles());

        System.out.println("Processing Time: "
                + parallelResult.getProcessingTimeMs() + " ms");

        System.out.println("\n========================================");
    }

    // Analyse charging sessions using parallel processing
    public Map<String, Long> analyzeSessionsByStatusParallel(
            List<ChargingRecord> records) {

        return records.parallelStream()
                .collect(Collectors.groupingBy(
                        record -> record.getSessionStatus(),
                        Collectors.counting()
                ));
    }

    // Calculate total charging progress using Parallel Stream Reduction
    public int calculateTotalChargingProgressParallel(
            List<ChargingRecord> records) {

        return records.parallelStream()
                .mapToInt(record -> record.getChargingProgress())
                .sum();
    }

    // Analyse completed charging sessions using a Parallel Stream Pipeline
    public int calculateCompletedChargingProgressParallel(
            List<ChargingRecord> records) {

        return records.parallelStream()
                .filter(record ->
                        "Completed".equalsIgnoreCase(record.getSessionStatus()))
                .map(record -> record.getChargingProgress())
                .reduce(0, (total, progress) -> total + progress);
    }


    // Compare sequential and parallel performance using multiple rounds
    public static void benchmarkWithLargerDataset(
            List<ChargingRecord> records) {

        // Create a larger dataset using existing charging records
        List<ChargingRecord> benchmarkRecords = new ArrayList<>();

        for (int i = 0; i < 1000; i++) {
            benchmarkRecords.addAll(records);
        }

        System.out.println("\n========== LARGE DATASET PERFORMANCE TEST ==========");
        System.out.println("Original Records: " + records.size());
        System.out.println("Benchmark Records: " + benchmarkRecords.size());

        // Warm up both processing methods
        for (int i = 0; i < 3; i++) {
            analyzeSequential(benchmarkRecords);
            analyzeParallel(benchmarkRecords);
        }

        int rounds = 10;

        double sequentialTotal = 0;
        double parallelTotal = 0;

        // Run multiple rounds and alternate processing order
        for (int i = 0; i < rounds; i++) {

            AnalyticsResult sequential;
            AnalyticsResult parallel;

            if (i % 2 == 0) {

                sequential = analyzeSequential(benchmarkRecords);
                parallel = analyzeParallel(benchmarkRecords);

            } else {

                parallel = analyzeParallel(benchmarkRecords);
                sequential = analyzeSequential(benchmarkRecords);
            }

            sequentialTotal += sequential.getProcessingTimeMs();
            parallelTotal += parallel.getProcessingTimeMs();
        }

        // Calculate average processing time
        double sequentialAverage = sequentialTotal / rounds;
        double parallelAverage = parallelTotal / rounds;

        System.out.println("\nNumber of Rounds: " + rounds);

        System.out.println("\n--- Average Sequential Processing ---");
        System.out.println("Average Time: " + sequentialAverage + " ms");

        System.out.println("\n--- Average Parallel Processing ---");
        System.out.println("Average Time: " + parallelAverage + " ms");

        System.out.println("\n====================================================");
    }

}
