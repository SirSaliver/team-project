package interfaceadapter.pricechange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.pricechange.PriceChangeOutputData;
import usecase.shared.projection.SellEstimate;
import usecase.shared.projection.SellProjection;

/**
 * Tests for {@link PriceChangePresenter}, {@link PriceChangeViewModel} and
 * {@link PriceChangeState}.
 */
class PriceChangePresenterTest {
  private static final double DELTA = 1e-9;

  private final PriceChangeViewModel viewModel = new PriceChangeViewModel();
  private final PriceChangePresenter presenter = new PriceChangePresenter(viewModel);
  private final List<String> firedProperties = new ArrayList<>();

  @BeforeEach
  void listen() {
    viewModel.addPropertyChangeListener(event -> firedProperties.add(event.getPropertyName()));
  }

  private static PriceChangeOutputData output(int holdPeriod, boolean targetReached,
                                              boolean holdingBetter,
                                              boolean holdingBetterAtLow) {
    SellEstimate estimate = new SellEstimate(holdPeriod, 0.1, 110.0, 10, 100.0, targetReached);
    SellProjection projection = new SellProjection(100.0, 90.0, LocalDate.of(2026, 1, 15),
            80.0, 120.0, estimate);
    return new PriceChangeOutputData("AAPL", projection, -50.0, holdingBetter,
            holdingBetterAtLow);
  }

  @Test
  void viewModelStartsWithEmptyState() {
    PriceChangeState state = viewModel.getState();

    assertEquals("price change", viewModel.getViewName());
    assertNotNull(state);
    assertFalse(state.isScenarioAvailable());
    assertEquals("", state.getScenarioTicker());
    assertEquals("", state.getScenarioSummary());
    assertEquals("", state.getResultTicker());
    assertEquals("", state.getRecommendation());
    assertNull(state.getErrorMessage());
  }

  @Test
  void successShowsFormattedResult() {
    viewModel.getState().setErrorMessage("old error");

    presenter.prepareSuccessView(output(5, true, true, true));

    PriceChangeState state = viewModel.getState();
    assertEquals("AAPL", state.getResultTicker());
    assertEquals("$100.00 (latest close)", state.getBuyPrice());
    assertEquals("$90.00", state.getChangedPrice());
    assertEquals("Jan 15, 2026 (5 trading days)", state.getSellDate());
    assertEquals("$110.00", state.getSellPrice());
    assertEquals("-$50.00", state.getSellNowReturns());
    assertEquals("$80.00 - $120.00", state.getPriceRange());
    assertEquals("+$100.00", state.getReturns());
    assertTrue(state.isTargetReached());
    assertEquals("Target gain is reached within your maximum holding period.",
            state.getTargetMessage());
    assertNull(state.getErrorMessage());
    assertEquals(List.of(PriceChangeViewModel.RESULT_PROPERTY), firedProperties);
  }

  @Test
  void recommendsSellingNowWhenTargetAlreadyReached() {
    presenter.prepareSuccessView(output(0, true, false, false));

    assertEquals("Sell now; your target gain is already reached at this price.",
            viewModel.getState().getRecommendation());
  }

  @Test
  void recommendsSellingNowWhenHoldingIsWorse() {
    presenter.prepareSuccessView(output(5, false, false, false));

    PriceChangeState state = viewModel.getState();
    assertFalse(state.isTargetReached());
    assertEquals("Target gain is not reached within your maximum holding period; "
            + "this estimate sells at the end of it.", state.getTargetMessage());
    assertEquals("Selling now would provide a higher return than holding.",
            state.getRecommendation());
  }

  @Test
  void recommendsHoldingWhenBetterEvenAtLowEnd() {
    presenter.prepareSuccessView(output(5, true, true, true));

    assertEquals("Holding is expected to beat selling now, even at the low end of the price "
            + "range.", viewModel.getState().getRecommendation());
  }

  @Test
  void recommendsHoldingWhenBetterButNotAtLowEnd() {
    presenter.prepareSuccessView(output(5, false, true, false));

    assertEquals("Holding is expected to beat selling now, but not at the low end of the price "
            + "range.", viewModel.getState().getRecommendation());
  }

  @Test
  void failureShowsErrorAndKeepsPreviousResult() {
    presenter.prepareSuccessView(output(5, true, true, true));
    firedProperties.clear();

    presenter.prepareFailView("Unable to retrieve stock data.");

    PriceChangeState state = viewModel.getState();
    assertEquals("Unable to retrieve stock data.", state.getErrorMessage());
    assertEquals("AAPL", state.getResultTicker());
    assertEquals(List.of(PriceChangeViewModel.ERROR_PROPERTY), firedProperties);
  }

  @Test
  void stateStoresScenario() {
    PriceChangeState state = new PriceChangeState();
    state.setScenarioAvailable(true);
    state.setScenarioTicker("NVDA");
    state.setScenarioAmount(500.0);
    state.setScenarioTargetGainPercent(12.5);
    state.setScenarioMaxHoldingPeriod(21);
    state.setScenarioWindowMonths(3);
    state.setScenarioSummary("summary");

    assertTrue(state.isScenarioAvailable());
    assertEquals("NVDA", state.getScenarioTicker());
    assertEquals(500.0, state.getScenarioAmount(), DELTA);
    assertEquals(12.5, state.getScenarioTargetGainPercent(), DELTA);
    assertEquals(21, state.getScenarioMaxHoldingPeriod());
    assertEquals(3, state.getScenarioWindowMonths());
    assertEquals("summary", state.getScenarioSummary());
  }
}
