package usecase.addtowatchlist;

/**
 * A test double that records what the controller passes to the Add To Watchlist interactor. It
 * lives in this package so it can read the input data's package-private getters.
 */
public class RecordingAddToWatchlistInteractor implements AddToWatchlistInputBoundary {
  private String searchedQuery;
  private String addedTicker;

  @Override
  public void search(AddToWatchlistSearchInputData inputData) {
    searchedQuery = inputData.getQuery();
  }

  @Override
  public void addToWatchlist(AddToWatchlistInputData inputData) {
    addedTicker = inputData.getTicker();
  }

  public String getSearchedQuery() {
    return searchedQuery;
  }

  public String getAddedTicker() {
    return addedTicker;
  }
}
