package interfaceadapter.setriskprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interfaceadapter.pricechange.PriceChangeState;
import interfaceadapter.pricechange.PriceChangeViewModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.setriskprofile.SetRiskProfileOutputData;
import usecase.setriskprofile.SetRiskProfileSettingsOutputData;
import usecase.setriskprofile.SetRiskProfileSettingsOutputData.Preset;
import usecase.shared.projection.SellEstimate;
import usecase.shared.projection.SellProjection;

/**
 * Tests for {@link SetRiskProfilePresenter}, {@link SetRiskProfileViewModel} and
 * {@link SetRiskProfileState}.
 */
class SetRiskProfilePresenterTest {
  private static final double DELTA = 1e-9;

  private final SetRiskProfileViewModel viewModel = new SetRiskProfileViewModel();
  private final PriceChangeViewModel priceChangeViewModel = new PriceChangeViewModel();
  private final SetRiskProfilePresenter presenter =
          new SetRiskProfilePresenter(viewModel, priceChangeViewModel);
  private final List<String> firedProperties = new ArrayList<>();
  private final List<String> priceChangeFiredProperties = new ArrayList<>();

  @BeforeEach
  void listen() {
    viewModel.addPropertyChangeListener(event -> firedProperties.add(event.getPropertyName()));
    priceChangeViewModel.addPropertyChangeListener(
            event -> priceChangeFiredProperties.add(event.getPropertyName()));
  }

  private static SetRiskProfileOutputData output(double targetGain, boolean targetReached) {
    SellEstimate estimate = new SellEstimate(5, 0.1, 110.0, 10, -20.0, targetReached);
    SellProjection projection = new SellProjection(100.0, 100.0, LocalDate.of(2026, 1, 15),
            80.0, 120.0, estimate);
    return new SetRiskProfileOutputData("AAPL", projection, 1000.0, targetGain, 63, 6);
  }

  @Test
  void viewModelStartsWithEmptyState() {
    SetRiskProfileState state = viewModel.getState();

    assertEquals(SetRiskProfileViewModel.VIEW_NAME, viewModel.getViewName());
    assertNotNull(state);
    assertTrue(state.getWatchlistTickers().isEmpty());
    assertTrue(state.getPresets().isEmpty());
    assertEquals(-1, state.getSelectedPresetIndex());
    assertEquals("", state.getResultTicker());
    assertNull(state.getErrorMessage());
  }

  @Test
  void formatMonthsHandlesMonthsAndYears() {
    assertEquals("1 month", SetRiskProfileViewModel.formatMonths(1));
    assertEquals("6 months", SetRiskProfileViewModel.formatMonths(6));
    assertEquals("1 year", SetRiskProfileViewModel.formatMonths(12));
    assertEquals("2 years", SetRiskProfileViewModel.formatMonths(24));
  }

  @Test
  void successShowsFormattedResult() {
    viewModel.getState().setErrorMessage("old error");

    presenter.prepareSuccessView(output(0.25, true));

    SetRiskProfileState state = viewModel.getState();
    assertEquals("AAPL", state.getResultTicker());
    assertEquals("$100.00 (latest close)", state.getBuyPrice());
    assertEquals("Jan 15, 2026 (5 trading days)", state.getSellDate());
    assertEquals("$110.00", state.getSellPrice());
    assertEquals("$80.00 - $120.00", state.getPriceRange());
    assertEquals("-$20.00", state.getReturns());
    assertTrue(state.isTargetReached());
    assertEquals("Target gain is reached within your maximum holding period.",
            state.getTargetMessage());
    assertNull(state.getErrorMessage());
    assertEquals(List.of(SetRiskProfileViewModel.RESULT_PROPERTY), firedProperties);
  }

  @Test
  void successHandsScenarioToPriceChange() {
    priceChangeViewModel.getState().setErrorMessage("old error");

    presenter.prepareSuccessView(output(0.25, false));

    PriceChangeState scenario = priceChangeViewModel.getState();
    assertTrue(scenario.isScenarioAvailable());
    assertEquals("AAPL", scenario.getScenarioTicker());
    assertEquals(1000.0, scenario.getScenarioAmount(), DELTA);
    assertEquals(25.0, scenario.getScenarioTargetGainPercent(), DELTA);
    assertEquals(63, scenario.getScenarioMaxHoldingPeriod());
    assertEquals(6, scenario.getScenarioWindowMonths());
    assertEquals("AAPL · $1,000.00 invested · 25% target gain · up to 63 trading days · "
            + "estimated from the past 6 months", scenario.getScenarioSummary());
    assertNull(scenario.getErrorMessage());
    assertEquals(List.of(PriceChangeViewModel.SCENARIO_PROPERTY), priceChangeFiredProperties);
  }

  @Test
  void scenarioSummaryShowsFractionalTargetGain() {
    presenter.prepareSuccessView(output(0.125, false));

    assertTrue(priceChangeViewModel.getState().getScenarioSummary()
            .contains("12.50% target gain"));
  }

  @Test
  void successWithoutPriceChangeOnlyUpdatesOwnView() {
    SetRiskProfilePresenter standalone = new SetRiskProfilePresenter(viewModel, null);

    standalone.prepareSuccessView(output(0.25, false));

    assertFalse(viewModel.getState().isTargetReached());
    assertEquals("AAPL", viewModel.getState().getResultTicker());
    assertEquals(List.of(SetRiskProfileViewModel.RESULT_PROPERTY), firedProperties);
    assertTrue(priceChangeFiredProperties.isEmpty());
  }

  @Test
  void failureShowsError() {
    presenter.prepareFailView("Not enough historical data available.");

    assertEquals("Not enough historical data available.",
            viewModel.getState().getErrorMessage());
    assertEquals(List.of(SetRiskProfileViewModel.ERROR_PROPERTY), firedProperties);
  }

  @Test
  void settingsShowPresetsAndSelectedPreset() {
    List<Preset> presets = List.of(
            new Preset("CONSERVATIVE", 0.125, 252),
            new Preset("moderate", 0.25, 63),
            new Preset("aggressive", 0.5, 10));

    presenter.prepareSettingsView(
            new SetRiskProfileSettingsOutputData(presets, "moderate", 0.25, 63, 12));

    SetRiskProfileState state = viewModel.getState();
    List<SetRiskProfileState.PresetOption> options = state.getPresets();
    assertEquals(3, options.size());
    assertEquals("Conservative (+12.50%, 1 year)", options.get(0).getLabel());
    assertEquals(12.5, options.get(0).getTargetGainPercent(), DELTA);
    assertEquals(252, options.get(0).getMaxHoldingPeriod());
    assertEquals("Moderate (+25%, 3 months)", options.get(1).getLabel());
    assertEquals("Aggressive (+50%, 10 trading days)", options.get(2).getLabel());
    assertEquals(1, state.getSelectedPresetIndex());
    assertEquals(25.0, state.getTargetGainPercent(), DELTA);
    assertEquals(63, state.getMaxHoldingPeriod());
    assertEquals(12, state.getWindowMonths());
    assertEquals(List.of(SetRiskProfileViewModel.SETTINGS_PROPERTY), firedProperties);
  }

  @Test
  void settingsWithCustomProfileSelectNoPreset() {
    List<Preset> presets = List.of(new Preset("moderate", 0.25, 63));

    presenter.prepareSettingsView(
            new SetRiskProfileSettingsOutputData(presets, null, 0.5, 30, 3));

    assertEquals(-1, viewModel.getState().getSelectedPresetIndex());
  }

  @Test
  void watchlistShowsTickers() {
    presenter.prepareWatchlistView(List.of("AAPL", "NVDA"));

    SetRiskProfileState state = viewModel.getState();
    assertEquals(List.of("AAPL", "NVDA"), state.getWatchlistTickers());
    assertNull(state.getWatchlistErrorMessage());
    assertNull(state.getWatchlistEmptyMessage());
    assertEquals(List.of(SetRiskProfileViewModel.WATCHLIST_PROPERTY), firedProperties);
  }

  @Test
  void emptyWatchlistShowsEmptyMessage() {
    presenter.prepareWatchlistView(List.of());

    SetRiskProfileState state = viewModel.getState();
    assertTrue(state.getWatchlistTickers().isEmpty());
    assertNull(state.getWatchlistErrorMessage());
    assertEquals("Your watchlist is empty. Add stocks on the Add Stocks tab.",
            state.getWatchlistEmptyMessage());
  }

  @Test
  void watchlistFailureShowsErrorInsteadOfEmptyMessage() {
    presenter.prepareWatchlistView(List.of("AAPL"));
    presenter.prepareWatchlistFailView("Unable to load watchlist.");

    SetRiskProfileState state = viewModel.getState();
    assertTrue(state.getWatchlistTickers().isEmpty());
    assertEquals("Unable to load watchlist.", state.getWatchlistErrorMessage());
    assertNull(state.getWatchlistEmptyMessage());
  }
}
