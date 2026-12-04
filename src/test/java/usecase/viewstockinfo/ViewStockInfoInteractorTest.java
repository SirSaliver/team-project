package usecase.viewstockinfo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.DailyAggregate;
import entities.Stock;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.viewstockinfo.ViewStockInfoStockDataAccessInterface.CachedHistory;

/** Tests the watchlist, stock lookup, and cache fallback for View Stock Info. */
class ViewStockInfoInteractorTest {
  private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-17T02:00:00Z"),
          ZoneOffset.UTC);
  private static final ZoneId MARKET_ZONE = ZoneId.of("America/New_York");
  private static final LocalDate FROM = LocalDate.of(2025, 6, 16);
  private static final LocalDate TO = LocalDate.of(2026, 6, 15);
  private static final LocalDate PREVIOUS_TRADING_DAY = LocalDate.of(2026, 6, 12);
  private static final double DELTA = 1e-9;

  private StubStockDao stockDao;
  private StubWatchlistDao watchlistDao;
  private RecordingPresenter presenter;
  private ViewStockInfoInputBoundary interactor;

  @BeforeEach
  void setUp() {
    stockDao = new StubStockDao();
    watchlistDao = new StubWatchlistDao();
    presenter = new RecordingPresenter();
    interactor = new ViewStockInfoInteractor(stockDao, watchlistDao, presenter, CLOCK);
  }

  /** Checks that watchlist tickers are trimmed, uppercased, and deduplicated in order. */
  @Test
  void loadWatchlistNormalizesTickersAndKeepsTheirOrder() {
    watchlistDao.stocks = List.of(new Stock(" msft "), new Stock("aapl"), new Stock("MSFT"));

    interactor.loadWatchlist();

    assertEquals(List.of("MSFT", "AAPL"), presenter.watchlistTickers);
    assertNull(presenter.watchlistError);
  }

  /** Checks that an empty watchlist is returned successfully as an empty list. */
  @Test
  void loadEmptyWatchlistReturnsAnEmptyList() {
    watchlistDao.stocks = List.of();

    interactor.loadWatchlist();

    assertEquals(List.of(), presenter.watchlistTickers);
    assertNull(presenter.watchlistError);
  }

  /** Checks that a watchlist read failure is reported to the presenter. */
  @Test
  void loadUnreadableWatchlistReportsAnError() {
    watchlistDao.readFails = true;

    interactor.loadWatchlist();

    assertEquals("Could not load your watchlist. Please try again.", presenter.watchlistError);
    assertNull(presenter.watchlistTickers);
  }

  /** Checks that blank and null tickers are rejected before any data access. */
  @Test
  void blankOrMissingTickerFailsBeforeAccessingData() {
    for (String ticker : new String[] {"  ", null}) {
      execute(ticker);

      assertEquals("Select a stock from your watchlist.", presenter.lookupError);
      assertNull(presenter.result);
    }
    assertEquals(0, watchlistDao.reads);
    assertNull(stockDao.requestedTicker);
    assertTrue(stockDao.cacheReads.isEmpty());
  }

  /** Checks that a stock outside the watchlist cannot be viewed even if it is cached. */
  @Test
  void tickerOutsideWatchlistCannotBeViewedEvenWhenCached() {
    stockDao.cache.put("MSFT", new CachedHistory(TO,
            List.of(day(TO, 100))));

    execute("msft");

    assertEquals("MSFT is not in your watchlist.", presenter.lookupError);
    assertNull(presenter.result);
    assertNull(stockDao.requestedTicker);
    assertTrue(stockDao.cacheReads.isEmpty());
  }

  /** Checks that a watchlist read failure prevents the stock lookup. */
  @Test
  void unreadableWatchlistPreventsStockLookup() {
    watchlistDao.readFails = true;

    execute("AAPL");

    assertEquals("Could not load your watchlist. Please try again.", presenter.lookupError);
    assertNull(presenter.result);
    assertNull(stockDao.requestedTicker);
  }

  /** Checks the market-date window, price ordering, daily change, and cache update. */
  @Test
  void freshHistoryUsesMarketDatesAndCalculatesChangeFromPreviousTradingDay() {
    DailyAggregate first = day(FROM, 80);
    DailyAggregate previous = day(PREVIOUS_TRADING_DAY, 125);
    DailyAggregate latest = day(TO, 120);
    stockDao.history = List.of(latest, day(TO.plusDays(1), 200), first,
            day(FROM.minusDays(1), 70), previous);

    execute(" aapl ");

    assertEquals("AAPL", stockDao.requestedTicker);
    assertEquals(FROM, stockDao.requestedFrom);
    assertEquals(TO, stockDao.requestedTo);
    assertNull(presenter.lookupError);
    ViewStockInfoOutputData result = presenter.result;
    assertNotNull(result);
    assertEquals("AAPL", result.getTicker());
    assertEquals(FROM, result.getFrom());
    assertEquals(TO, result.getTo());
    assertFalse(result.isFromCache());
    assertEquals(List.of(first, previous, latest), result.getDailyAggregates());
    List<PricePoint> priceHistory = result.getPriceHistory();
    assertEquals(List.of(FROM, PREVIOUS_TRADING_DAY, TO),
            priceHistory.stream().map(PricePoint::getDate).collect(Collectors.toList()));
    assertEquals(List.of(80.0, 125.0, 120.0),
            priceHistory.stream().map(PricePoint::getClose).collect(Collectors.toList()));
    assertEquals(-5.0, result.getDailyChange(), DELTA);
    assertEquals(-4.0, result.getDailyChangePercent(), DELTA);
    assertTrue(stockDao.cacheReads.isEmpty());
    assertEquals(List.of("AAPL"), stockDao.cacheWrites);
    assertEquals(TO, stockDao.cache.get("AAPL").getEndDate());
    assertEquals(List.of(first, previous, latest),
            stockDao.cache.get("AAPL").getDailyAggregates());
  }

  /** Checks that both daily change values are unavailable with only one trading day. */
  @Test
  void singleTradingDayHasNoDailyChange() {
    stockDao.history = List.of(day(TO, 100));

    execute("AAPL");

    assertNotNull(presenter.result);
    assertEquals(1, presenter.result.getPriceHistory().size());
    assertNull(presenter.result.getDailyChange());
    assertNull(presenter.result.getDailyChangePercent());
  }

  /** Checks that a zero previous close allows a price change but no percentage change. */
  @Test
  void zeroPreviousCloseLeavesPercentageUnavailable() {
    stockDao.history = List.of(day(PREVIOUS_TRADING_DAY, 0), day(TO, 100));

    execute("AAPL");

    assertNotNull(presenter.result);
    assertEquals(100.0, presenter.result.getDailyChange(), DELTA);
    assertNull(presenter.result.getDailyChangePercent());
  }

  /** Checks that a failed fetch uses the requested stock's original cached date range. */
  @Test
  void failedFetchUsesOnlyTheRequestedStocksCachedWindow() {
    LocalDate cachedTo = TO.minusWeeks(2);
    DailyAggregate previous = day(cachedTo.minusDays(3), 100);
    DailyAggregate latest = day(cachedTo, 110);
    stockDao.cache.put("AAPL", new CachedHistory(cachedTo, List.of(previous, latest)));
    stockDao.cache.put("MSFT", new CachedHistory(TO, List.of(day(TO, 400))));
    stockDao.fetchFails = true;

    execute("AAPL");

    assertNull(presenter.lookupError);
    ViewStockInfoOutputData result = presenter.result;
    assertNotNull(result);
    assertTrue(result.isFromCache());
    assertEquals("AAPL", result.getTicker());
    assertEquals(FROM.minusWeeks(2), result.getFrom());
    assertEquals(cachedTo, result.getTo());
    assertEquals(List.of(previous, latest), result.getDailyAggregates());
    assertEquals(10.0, result.getDailyChangePercent(), DELTA);
    assertEquals(List.of("AAPL"), stockDao.cacheReads);
    assertTrue(stockDao.cacheWrites.isEmpty());
  }

  /** Checks that an empty fetch displays the existing cache without replacing it. */
  @Test
  void emptyFetchUsesCacheWithoutReplacingIt() {
    DailyAggregate cachedDay = day(TO, 100);
    stockDao.cache.put("AAPL", new CachedHistory(TO, List.of(cachedDay)));

    execute("AAPL");

    assertNotNull(presenter.result);
    assertTrue(presenter.result.isFromCache());
    assertEquals(List.of(cachedDay), presenter.result.getDailyAggregates());
    assertTrue(stockDao.cacheWrites.isEmpty());
  }

  /** Checks that another stock's cache cannot be used for a failed lookup. */
  @Test
  void cacheForAnotherTickerCannotSatisfyFailedLookup() {
    stockDao.cache.put("MSFT", new CachedHistory(TO, List.of(day(TO, 400))));
    stockDao.fetchFails = true;

    execute("AAPL");

    assertLookupFailed();
    assertEquals(List.of("AAPL"), stockDao.cacheReads);
  }

  /** Checks that a cache entry with no daily prices produces a lookup error. */
  @Test
  void cacheWithNoDailyDataReportsLookupFailure() {
    stockDao.cache.put("AAPL", new CachedHistory(TO, List.of()));

    execute("AAPL");

    assertLookupFailed();
    assertTrue(stockDao.cacheWrites.isEmpty());
  }

  /** Checks that a cache read failure produces a lookup error. */
  @Test
  void unreadableCacheReportsLookupFailure() {
    stockDao.cacheReadFails = true;

    execute("AAPL");

    assertLookupFailed();
  }

  /** Checks that fresh prices are still shown when saving them to the cache fails. */
  @Test
  void cacheWriteFailureStillShowsFreshHistory() {
    DailyAggregate latest = day(TO, 100);
    stockDao.history = List.of(latest);
    stockDao.cacheWriteFails = true;

    execute("AAPL");

    assertNull(presenter.lookupError);
    assertNotNull(presenter.result);
    assertFalse(presenter.result.isFromCache());
    assertEquals(List.of(latest), presenter.result.getDailyAggregates());
    assertEquals(List.of("AAPL"), stockDao.cacheWrites);
  }

  private void execute(String ticker) {
    interactor.execute(new ViewStockInfoInputData(ticker));
  }

  private void assertLookupFailed() {
    assertEquals("Could not load end-of-day data for AAPL. Please try again.",
            presenter.lookupError);
    assertNull(presenter.result);
  }

  private static DailyAggregate day(LocalDate date, double close) {
    return new DailyAggregate(close, close, close, close, 1000, close,
            date.atTime(21, 0).atZone(MARKET_ZONE).toInstant());
  }

  private static class StubStockDao implements ViewStockInfoStockDataAccessInterface {
    private final Map<String, CachedHistory> cache = new HashMap<>();
    private final List<String> cacheReads = new ArrayList<>();
    private final List<String> cacheWrites = new ArrayList<>();
    private List<DailyAggregate> history = List.of();
    private String requestedTicker;
    private LocalDate requestedFrom;
    private LocalDate requestedTo;
    private boolean fetchFails;
    private boolean cacheReadFails;
    private boolean cacheWriteFails;

    @Override
    public List<DailyAggregate> getDailyAggregates(Stock stock, LocalDate from, LocalDate to) {
      requestedTicker = stock.getTicker();
      requestedFrom = from;
      requestedTo = to;
      if (fetchFails) {
        throw new IllegalStateException("API unavailable");
      }
      return history;
    }

    @Override
    public Optional<CachedHistory> getCachedDailyAggregates(Stock stock) throws IOException {
      cacheReads.add(stock.getTicker());
      if (cacheReadFails) {
        throw new IOException("Cache unreadable");
      }
      return Optional.ofNullable(cache.get(stock.getTicker()));
    }

    @Override
    public void saveCachedDailyAggregates(Stock stock, CachedHistory history) throws IOException {
      cacheWrites.add(stock.getTicker());
      if (cacheWriteFails) {
        throw new IOException("Cache unwritable");
      }
      cache.put(stock.getTicker(), history);
    }
  }

  private static class StubWatchlistDao implements ViewStockInfoWatchlistDataAccessInterface {
    private List<Stock> stocks = List.of(new Stock("AAPL"));
    private int reads;
    private boolean readFails;

    @Override
    public List<Stock> getWatchlistStocks() throws IOException {
      reads++;
      if (readFails) {
        throw new IOException("Watchlist unreadable");
      }
      return stocks;
    }
  }

  private static class RecordingPresenter implements ViewStockInfoOutputBoundary {
    private List<String> watchlistTickers;
    private String watchlistError;
    private ViewStockInfoOutputData result;
    private String lookupError;

    @Override
    public void prepareWatchlistView(List<String> tickers) {
      watchlistTickers = tickers;
    }

    @Override
    public void prepareWatchlistFailView(String errorMessage) {
      watchlistError = errorMessage;
    }

    @Override
    public void prepareSuccessView(ViewStockInfoOutputData outputData) {
      result = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      lookupError = errorMessage;
    }
  }
}
