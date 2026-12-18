package realsystem;

import java.sql.SQLException;
import java.util.List;

public class ChargingAnalyticsBenchmark {

    public static void main(String[] args) throws SQLException {

        // Retrieve actual charging history
        List<ChargingAnalytics.ChargingRecord> records =
                ChargingAnalytics.getChargingHistory();

        // Run the large dataset performance benchmark
        ChargingAnalytics.benchmarkWithLargerDataset(records);
    }
}