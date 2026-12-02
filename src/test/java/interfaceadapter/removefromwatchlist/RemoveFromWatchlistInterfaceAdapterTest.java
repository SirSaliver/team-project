package interfaceadapter.removefromwatchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.removefromwatchlist.RecordingRemoveFromWatchlistInteractor;
import usecase.removefromwatchlist.RemoveFromWatchlistOutputData;

/**
 * Tests for the Remove From Watchlist controller, presenter, state and view model.
 */
class RemoveFromWatchlistInterfaceAdapterTest {
  private final RemoveFromWatchlistViewModel viewModel = new RemoveFromWatchlistViewModel();
  private final RemoveFromWatchlistPresenter presenter =
          new RemoveFromWatchlistPresenter(viewModel);
  private final List<String> firedProperties = new ArrayList<>();

  @BeforeEach
  void recordEvents() {
    viewModel.addPropertyChangeListener(event -> firedProperties.add(event.getPropertyName()));
  }

  private RemoveFromWatchlistState state() {
    return viewModel.getState();
  }

  @Test
  void controllerPassesTickerToInteractor() {
    RecordingRemoveFromWatchlistInteractor interactor =
            new RecordingRemoveFromWatchlistInteractor();
    new RemoveFromWatchlistController(interactor).execute("AAPL");

    assertEquals("AAPL", interactor.getRemovedTicker());
  }

  @Test
  void viewModelStartsWithNoRemoval() {
    assertEquals("remove from watchlist", viewModel.getViewName());
    assertNull(state().getRemovedTicker());
    assertNull(state().getWatchlistTickers());
    assertNull(state().getMessage());
    assertFalse(state().isError());
  }

  @Test
  void successShowsRemovedTickerAndRemainingWatchlist() {
    presenter.prepareSuccessView(new RemoveFromWatchlistOutputData("AAPL", List.of("MSFT")));

    assertEquals("AAPL", state().getRemovedTicker());
    assertEquals(List.of("MSFT"), state().getWatchlistTickers());
    assertEquals("AAPL was removed from your watchlist.", state().getMessage());
    assertFalse(state().isError());
    assertEquals(List.of(RemoveFromWatchlistViewModel.REMOVE_PROPERTY), firedProperties);
  }

  @Test
  void failureShowsErrorWithoutChangingWatchlist() {
    presenter.prepareFailView("AAPL is not in your watchlist.");

    assertNull(state().getRemovedTicker());
    assertNull(state().getWatchlistTickers());
    assertEquals("AAPL is not in your watchlist.", state().getMessage());
    assertTrue(state().isError());
    assertEquals(List.of(RemoveFromWatchlistViewModel.REMOVE_PROPERTY), firedProperties);
  }
}
