
package realsystem;

import java.sql.SQLException;

public class ChargingAnalyticsTest {

    public static void main(String[] args) {

        try {

            ChargingAnalytics.comparePerformance();

        } catch (SQLException e) {

            System.out.println(
                    "Analytics test failed: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
