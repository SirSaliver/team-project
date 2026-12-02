package interfaceadapter.setriskprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.setriskprofile.SetRiskProfileInputBoundary;
import usecase.setriskprofile.SetRiskProfileInputData;

/**
 * Tests for {@link SetRiskProfileController}.
 */
class SetRiskProfileControllerTest {
  private static final double DELTA = 1e-9;

  private final RecordingInteractor interactor = new RecordingInteractor();
  private final SetRiskProfileController controller = new SetRiskProfileController(interactor);

  @Test
  void executeConvertsTargetGainToFraction() {
    controller.execute("AAPL", 1000.0, 25.0, 63, 6);

    SetRiskProfileInputData input = interactor.input;
    assertNotNull(input);
    assertEquals("AAPL", input.getTicker());
    assertEquals(1000.0, input.getAmount(), DELTA);
    assertEquals(0.25, input.getTargetGain(), DELTA);
    assertEquals(63, input.getMaxHoldingPeriod());
    assertEquals(6, input.getWindow());
    assertEquals(List.of("execute"), interactor.calls);
  }

  @Test
  void loadSettingsDelegatesToInteractor() {
    controller.loadSettings();

    assertEquals(List.of("loadSettings"), interactor.calls);
  }

  @Test
  void loadWatchlistDelegatesToInteractor() {
    controller.loadWatchlist();

    assertEquals(List.of("loadWatchlist"), interactor.calls);
  }

  private static class RecordingInteractor implements SetRiskProfileInputBoundary {
    private final List<String> calls = new ArrayList<>();
    private SetRiskProfileInputData input;

    @Override
    public void execute(SetRiskProfileInputData inputData) {
      calls.add("execute");
      input = inputData;
    }

    @Override
    public void loadSettings() {
      calls.add("loadSettings");
    }

    @Override
    public void loadWatchlist() {
      calls.add("loadWatchlist");
    }
  }
}
