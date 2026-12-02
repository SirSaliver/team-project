package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Tests for {@link RiskProfile}. */
class RiskProfileTest {
  private static final double DELTA = 1e-9;

  @Test
  void gettersReturnConstructorValues() {
    RiskProfile profile = new RiskProfile(0.2, 30);

    assertEquals(0.2, profile.getTargetGain(), DELTA);
    assertEquals(30, profile.getMaxHoldingPeriod());
  }

  @Test
  void rejectsZeroTargetGain() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfile(0, 30));
  }

  @Test
  void rejectsNegativeTargetGain() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfile(-0.1, 30));
  }

  @Test
  void rejectsZeroHoldingPeriod() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfile(0.2, 0));
  }

  @Test
  void rejectsNegativeHoldingPeriod() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfile(0.2, -5));
  }
}
