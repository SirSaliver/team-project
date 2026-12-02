package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Tests for {@link RiskProfilePreset}. */
class RiskProfilePresetTest {
  private static final double DELTA = 1e-9;

  @Test
  void presetsHaveExpectedValues() {
    assertEquals(0.05, RiskProfilePreset.CONSERVATIVE.getTargetGain(), DELTA);
    assertEquals(126, RiskProfilePreset.CONSERVATIVE.getMaxHoldingPeriod());
    assertEquals(0.10, RiskProfilePreset.MODERATE.getTargetGain(), DELTA);
    assertEquals(252, RiskProfilePreset.MODERATE.getMaxHoldingPeriod());
    assertEquals(0.25, RiskProfilePreset.AGGRESSIVE.getTargetGain(), DELTA);
    assertEquals(504, RiskProfilePreset.AGGRESSIVE.getMaxHoldingPeriod());
  }

  @Test
  void toRiskProfileCopiesValues() {
    for (RiskProfilePreset preset : RiskProfilePreset.values()) {
      RiskProfile profile = preset.toRiskProfile();
      assertEquals(preset.getTargetGain(), profile.getTargetGain(), DELTA);
      assertEquals(preset.getMaxHoldingPeriod(), profile.getMaxHoldingPeriod());
    }
  }

  @Test
  void matchingFindsEachPreset() {
    for (RiskProfilePreset preset : RiskProfilePreset.values()) {
      assertEquals(Optional.of(preset), RiskProfilePreset.matching(preset.toRiskProfile()));
    }
  }

  @Test
  void matchingToleratesFloatingPointError() {
    RiskProfile profile = new RiskProfile(0.1 + 1e-12, 252);
    assertEquals(Optional.of(RiskProfilePreset.MODERATE), RiskProfilePreset.matching(profile));
  }

  @Test
  void matchingReturnsEmptyForCustomGain() {
    assertTrue(RiskProfilePreset.matching(new RiskProfile(0.07, 126)).isEmpty());
  }

  @Test
  void matchingReturnsEmptyForCustomHoldingPeriod() {
    assertTrue(RiskProfilePreset.matching(new RiskProfile(0.05, 100)).isEmpty());
  }
}
