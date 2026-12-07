package dataaccess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.DailyAggregate;
import entities.Stock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import usecase.viewstockinfo.ViewStockInfoStockDataAccessInterface.StockHistory;

/** Tests the decorator with an isolated on-disk cache. */
class CachedStockHistoryDataAccessObjectTest {
  private static final Stock AAPL = new Stock("AAPL");
  private static final Stock MSFT = new Stock("MSFT");
  private static final LocalDate TO = LocalDate.of(2026, 6, 15);
  private static final LocalDate FROM = TO.minusYears(1).plusDays(1);
  private static final ZoneId MARKET_ZONE = ZoneId.of("America/New_York");

  @TempDir
  private Path cacheDirectory;

  /** Checks that fresh rows replace the snapshot and a later DAO can read it after API failure. */
  @Test
  void freshHistoryReplacesCacheAndPreservesItsOriginalEndDate() {
    CachedStockHistoryDataAccessObject first = historyDao(day(TO, 90));
    first.getStockHistory(AAPL, FROM, TO);
    DailyAggregate latest = day(TO, 100);
    CachedStockHistoryDataAccessObject next = historyDao(latest, day(TO.plusDays(1), 200));

    StockHistory fresh = next.getStockHistory(AAPL, FROM, TO);
    StockHistory cached = unavailableDao()
            .getStockHistory(AAPL, FROM.plusWeeks(2), TO.plusWeeks(2));

    assertFalse(fresh.isFromCache());
    assertEquals(List.of(latest), fresh.getDailyAggregates());
    assertTrue(cached.isFromCache());
    assertEquals(TO, cached.getEndDate());
    assertEquals(1, cached.getDailyAggregates().size());
    DailyAggregate restored = cached.getDailyAggregates().get(0);
    assertEquals(latest.getTime(), restored.getTime());
    assertEquals(99, restored.getOpen());
    assertEquals(102, restored.getHigh());
    assertEquals(97, restored.getLow());
    assertEquals(100, restored.getClose());
    assertEquals(1000, restored.getVolume());
    assertEquals(101, restored.getVolumeWeightedAveragePrice());
  }

  /** Checks that empty and out-of-window provider results preserve the existing snapshot. */
  @Test
  void unusableFreshHistoryFallsBackWithoutReplacingCache() throws IOException {
    historyDao(day(TO, 100)).getStockHistory(AAPL, FROM, TO);
    Path file = cacheDirectory.resolve("stock-AAPL.json");
    String original = Files.readString(file);

    assertTrue(historyDao().getStockHistory(AAPL, FROM, TO).isFromCache());
    assertTrue(historyDao(day(TO.plusDays(1), 200))
            .getStockHistory(AAPL, FROM, TO).isFromCache());
    assertEquals(original, Files.readString(file));
  }

  /** Checks that the cache for another ticker cannot satisfy a failed request. */
  @Test
  void historyForAnotherTickerCannotSatisfyFailedLookup() throws IOException {
    historyDao(day(TO, 400)).getStockHistory(MSFT, FROM, TO);
    CachedStockHistoryDataAccessObject unavailable = unavailableDao();

    assertThrows(IllegalStateException.class, () -> unavailable.getStockHistory(AAPL, FROM, TO));
    Files.copy(cacheDirectory.resolve("stock-MSFT.json"),
            cacheDirectory.resolve("stock-AAPL.json"));
    assertThrows(IllegalStateException.class, () -> unavailable.getStockHistory(AAPL, FROM, TO));
  }

  /** Checks that empty or corrupt snapshots cannot supply prices. */
  @Test
  void emptyOrCorruptSnapshotIsUnavailable() throws IOException {
    Path file = cacheDirectory.resolve("stock-AAPL.json");
    Files.writeString(file, "{\"ticker\":\"AAPL\",\"endDate\":\"2026-06-15\",\"days\":[]}");
    CachedStockHistoryDataAccessObject dao = historyDao();

    assertTrue(dao.getStockHistory(AAPL, FROM, TO).getDailyAggregates().isEmpty());
    Files.writeString(file, "{");
    assertTrue(dao.getStockHistory(AAPL, FROM, TO).getDailyAggregates().isEmpty());
  }

  /** Checks that failure to write the cache still returns fresh prices. */
  @Test
  void cacheWriteFailureStillReturnsFreshHistory() throws IOException {
    Path blockedDirectory = Files.createFile(cacheDirectory.resolve("blocked"));
    DailyAggregate latest = day(TO, 100);
    CachedStockHistoryDataAccessObject dao = new CachedStockHistoryDataAccessObject(
            (stock, from, to) -> new StockHistory(to, List.of(latest), false), blockedDirectory);

    StockHistory history = dao.getStockHistory(AAPL, FROM, TO);

    assertFalse(history.isFromCache());
    assertEquals(List.of(latest), history.getDailyAggregates());
  }

  private CachedStockHistoryDataAccessObject historyDao(DailyAggregate... rows) {
    return new CachedStockHistoryDataAccessObject(
            (stock, from, to) -> new StockHistory(to, List.of(rows), false), cacheDirectory);
  }

  private CachedStockHistoryDataAccessObject unavailableDao() {
    return new CachedStockHistoryDataAccessObject((stock, from, to) -> {
      throw new IllegalStateException("API unavailable");
    }, cacheDirectory);
  }

  private static DailyAggregate day(LocalDate date, double close) {
    return new DailyAggregate(close - 1, close, close + 2, close - 3, 1000, close + 1,
            date.atTime(21, 0).atZone(MARKET_ZONE).toInstant());
  }
}
