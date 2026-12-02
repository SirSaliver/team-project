package interfaceadapter.pricechange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import usecase.pricechange.PriceChangeInputData;

/**
 * Tests for {@link PriceChangeController}.
 */
class PriceChangeControllerTest {
  private static final double DELTA = 1e-9;

  @Test
  void executeConvertsPercentagesToFractions() {
    PriceChangeInputData[] received = new PriceChangeInputData[1];
    PriceChangeController controller = new PriceChangeController(input -> received[0] = input);

    controller.execute("AAPL", 1000.0, 25.0, 63, 6, -10.0);

    PriceChangeInputData input = received[0];
    assertNotNull(input);
    assertEquals("AAPL", input.getTicker());
    assertEquals(1000.0, input.getAmount(), DELTA);
    assertEquals(0.25, input.getTargetGain(), DELTA);
    assertEquals(63, input.getMaxHoldingPeriod());
    assertEquals(6, input.getWindow());
    assertEquals(-0.1, input.getPriceChange(), DELTA);
  }
}
