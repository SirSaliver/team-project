package interfaceadapter.addtowatchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.addtowatchlist.AddToWatchlistOutputData;
import usecase.addtowatchlist.AddToWatchlistSearchOutputData;
import usecase.addtowatchlist.RecordingAddToWatchlistInteractor;
import usecase.addtowatchlist.StockSearchResult;

/**
 * Tests for the Add To Watchlist controller, presenter, state and view model.
 */
class AddToWatchlistInterfaceAdapterTest {
  private static final String MISSING = "—";

  private final AddToWatchlistViewModel viewModel = new AddToWatchlistViewModel();
  private final AddToWatchlistPresenter presenter = new AddToWatchlistPresenter(viewModel);
  private final List<String> firedProperties = new ArrayList<>();

  @BeforeEach
  void recordEvents() {
    viewModel.addPropertyChangeListener(event -> firedProperties.add(event.getPropertyName()));
  }

  private AddToWatchlistState state() {
    return viewModel.getState();
  }

  private void searchShowing(List<StockSearchResult> results, List<String> watchlist) {
    presenter.prepareSearchSuccessView(
            new AddToWatchlistSearchOutputData("app", results, watchlist));
  }

  // Controller

  @Test
  void controllerPassesSearchQueryToInteractor() {
    RecordingAddToWatchlistInteractor interactor = new RecordingAddToWatchlistInteractor();
    new AddToWatchlistController(interactor).search("apple");

    assertEquals("apple", interactor.getSearchedQuery());
  }

  @Test
  void controllerPassesTickerToInteractor() {
    RecordingAddToWatchlistInteractor interactor = new RecordingAddToWatchlistInteractor();
    new AddToWatchlistController(interactor).addToWatchlist("AAPL");

    assertEquals("AAPL", interactor.getAddedTicker());
  }

  // View model

  @Test
  void viewModelStartsEmpty() {
    assertEquals("add to watchlist", viewModel.getViewName());
    assertTrue(state().getRows().isEmpty());
    assertTrue(state().getWatchlistTickers().isEmpty());
    assertNull(state().getMessage());
    assertFalse(state().isError());
  }

  // Search

  @Test
  void searchSuccessShowsFormattedRows() {
    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS")), List.of("AAPL"));

    AddToWatchlistState.Row row = state().getRows().get(0);
    assertEquals("AAPL", row.getTicker());
    assertEquals("Apple Inc.", row.getCompanyName());
    assertEquals("NASDAQ", row.getExchange());
    assertTrue(state().isInWatchlist("AAPL"));
    assertFalse(state().isInWatchlist("MSFT"));
    assertFalse(state().isError());
    assertEquals(List.of(AddToWatchlistViewModel.SEARCH_PROPERTY), firedProperties);
  }

  @Test
  void searchSuccessUsesSingularMessageForOneMatch() {
    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS")), List.of());

    assertEquals("1 stock matches \"app\".", state().getMessage());
  }

  @Test
  void searchSuccessUsesPluralMessageForOtherCounts() {
    searchShowing(List.of(), List.of());
    assertEquals("0 stocks match \"app\".", state().getMessage());

    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS"),
            new StockSearchResult("APP", "AppLovin", "XNAS")), List.of());
    assertEquals("2 stocks match \"app\".", state().getMessage());
  }

  @Test
  void searchSuccessShowsDashForMissingNameAndExchange() {
    searchShowing(List.of(new StockSearchResult("NUL", null, null),
            new StockSearchResult("BLK", "  ", "")), List.of());

    for (AddToWatchlistState.Row row : state().getRows()) {
      assertEquals(MISSING, row.getCompanyName());
      assertEquals(MISSING, row.getExchange());
    }
  }

  @Test
  void searchSuccessTranslatesKnownExchangesAndKeepsUnknownOnes() {
    searchShowing(List.of(new StockSearchResult("A", "A", "XNYS"),
            new StockSearchResult("B", "B", "ARCX"),
            new StockSearchResult("C", "C", "XASE"),
            new StockSearchResult("D", "D", "BATS"),
            new StockSearchResult("E", "E", "OTCM")), List.of());

    List<String> exchanges = state().getRows().stream()
            .map(AddToWatchlistState.Row::getExchange).toList();
    assertEquals(List.of("NYSE", "NYSE Arca", "NYSE American", "Cboe BZX", "OTCM"), exchanges);
  }

  @Test
  void searchFailureClearsRowsButKeepsWatchlist() {
    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS")), List.of("AAPL"));
    presenter.prepareSearchFailView("Stock search failed.");

    assertTrue(state().getRows().isEmpty());
    assertTrue(state().isInWatchlist("AAPL"));
    assertEquals("Stock search failed.", state().getMessage());
    assertTrue(state().isError());
    assertEquals(AddToWatchlistViewModel.SEARCH_PROPERTY, firedProperties.get(1));
  }

  // Add

  @Test
  void addSuccessKeepsRowsAndUpdatesWatchlist() {
    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS")), List.of());
    presenter.prepareAddSuccessView(new AddToWatchlistOutputData("AAPL", List.of("AAPL")));

    assertEquals(1, state().getRows().size());
    assertTrue(state().isInWatchlist("AAPL"));
    assertEquals("AAPL was added to your watchlist.", state().getMessage());
    assertFalse(state().isError());
    assertEquals(AddToWatchlistViewModel.ADD_PROPERTY, firedProperties.get(1));
  }

  @Test
  void addFailureKeepsRowsAndWatchlist() {
    searchShowing(List.of(new StockSearchResult("AAPL", "Apple Inc.", "XNAS")), List.of("MSFT"));
    presenter.prepareAddFailView("Could not save your watchlist.");

    assertEquals(1, state().getRows().size());
    assertEquals(Set.of("MSFT"), state().getWatchlistTickers());
    assertEquals("Could not save your watchlist.", state().getMessage());
    assertTrue(state().isError());
    assertEquals(AddToWatchlistViewModel.ADD_PROPERTY, firedProperties.get(1));
  }
}
