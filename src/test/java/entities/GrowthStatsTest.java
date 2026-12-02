package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for {@link GrowthStats}. */
class GrowthStatsTest {
  private static final double DELTA = 1e-9;

  private static List<DailyAggregate> closes(double... prices) {
    List<DailyAggregate> history = new ArrayList<>();
    Instant start = Instant.parse("2024-01-01T00:00:00Z");
    for (int i = 0; i < prices.length; i++) {
      history.add(new DailyAggregate(prices[i], prices[i], prices[i], prices[i], 0, prices[i],
              start.plusSeconds(86400L * i)));
    }
    return history;
  }

  @Test
  void computesAverageReturnAndSampleVolatility() {
    GrowthStats stats = new GrowthStats(closes(100, 110, 99));

    double r1 = Math.log(110.0 / 100.0);
    double r2 = Math.log(99.0 / 110.0);
    double mean = (r1 + r2) / 2;
    double volatility = Math.sqrt((Math.pow(r1 - mean, 2) + Math.pow(r2 - mean, 2)) / 1);

    assertEquals(mean, stats.getAverageDailyReturn(), DELTA);
    assertEquals(volatility, stats.getVolatility(), DELTA);
  }

  @Test
  void constantPricesGiveZeroReturnAndVolatility() {
    GrowthStats stats = new GrowthStats(closes(50, 50, 50, 50));

    assertEquals(0.0, stats.getAverageDailyReturn(), DELTA);
    assertEquals(0.0, stats.getVolatility(), DELTA);
  }

  @Test
  void rejectsEmptyHistory() {
    assertThrows(IllegalArgumentException.class, () -> new GrowthStats(closes()));
  }

  @Test
  void rejectsSingleDayHistory() {
    assertThrows(IllegalArgumentException.class, () -> new GrowthStats(closes(100)));
  }

  @Test
  void rejectsZeroClosingPrice() {
    List<DailyAggregate> history = closes(100, 0, 100);
    assertThrows(IllegalArgumentException.class, () -> new GrowthStats(history));
  }
}
