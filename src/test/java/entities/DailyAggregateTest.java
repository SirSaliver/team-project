package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Tests for {@link DailyAggregate}. */
class DailyAggregateTest {
  private static final double DELTA = 1e-9;

  @Test
  void gettersReturnConstructorValues() {
    Instant time = Instant.parse("2024-01-02T00:00:00Z");
    DailyAggregate aggregate = new DailyAggregate(10.0, 12.0, 13.5, 9.5, 1000.0, 11.25, time);

    assertEquals(10.0, aggregate.getOpen(), DELTA);
    assertEquals(12.0, aggregate.getClose(), DELTA);
    assertEquals(13.5, aggregate.getHigh(), DELTA);
    assertEquals(9.5, aggregate.getLow(), DELTA);
    assertEquals(1000.0, aggregate.getVolume(), DELTA);
    assertEquals(11.25, aggregate.getVolumeWeightedAveragePrice(), DELTA);
    assertEquals(time, aggregate.getTime());
  }
}
