package usecase.viewstockinfo;

import entities.DailyAggregate;
import entities.Stock;
import java.time.LocalDate;
import java.util.List;

/**
 * Supplies completed trading history for View Stock Info.
 */
public interface ViewStockInfoStockDataAccessInterface {
  /**
   * Loads completed end-of-day aggregates. A fallback may cover an earlier window.
   *
   * @param stock The stock to look up
   * @param from Start date of the requested window, inclusive
   * @param to End date of the requested window, inclusive
   * @return The history and its original window end, with no rows if no history is available
   */
  StockHistory getStockHistory(Stock stock, LocalDate from, LocalDate to);

  /** The returned history, including the metadata needed to display its date range and source. */
  final class StockHistory {
    private final LocalDate endDate;
    private final List<DailyAggregate> dailyAggregates;
    private final boolean fromCache;

    /**
     * Creates a result for the history query.
     *
     * @param endDate The last date of the original query window
     * @param dailyAggregates The daily aggregates in that window
     * @param fromCache Whether the result was loaded from a stored snapshot
     */
    public StockHistory(LocalDate endDate, List<DailyAggregate> dailyAggregates,
                        boolean fromCache) {
      this.endDate = endDate;
      this.dailyAggregates = List.copyOf(dailyAggregates);
      this.fromCache = fromCache;
    }

    public LocalDate getEndDate() {
      return endDate;
    }

    public List<DailyAggregate> getDailyAggregates() {
      return dailyAggregates;
    }

    public boolean isFromCache() {
      return fromCache;
    }
  }
}
