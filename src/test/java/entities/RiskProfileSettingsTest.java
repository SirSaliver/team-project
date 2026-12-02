package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Tests for {@link RiskProfileSettings}. */
class RiskProfileSettingsTest {
  private final RiskProfile profile = new RiskProfile(0.1, 252);

  @Test
  void gettersReturnConstructorValues() {
    RiskProfileSettings settings = new RiskProfileSettings(profile, 12);

    assertSame(profile, settings.getRiskProfile());
    assertEquals(12, settings.getPriceWindowMonths());
  }

  @Test
  void rejectsNullRiskProfile() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfileSettings(null, 12));
  }

  @Test
  void rejectsZeroPriceWindow() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfileSettings(profile, 0));
  }

  @Test
  void rejectsNegativePriceWindow() {
    assertThrows(IllegalArgumentException.class, () -> new RiskProfileSettings(profile, -3));
  }
}
