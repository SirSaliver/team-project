package usecase.removefromwatchlist;

/**
 * A test double that records what the controller passes to the Remove From Watchlist interactor.
 * It lives in this package so it can read the input data's package-private getter.
 */
public class RecordingRemoveFromWatchlistInteractor implements RemoveFromWatchlistInputBoundary {
  private String removedTicker;

  @Override
  public void execute(RemoveFromWatchlistInputData inputData) {
    removedTicker = inputData.getTicker();
  }

  public String getRemovedTicker() {
    return removedTicker;
  }
}
