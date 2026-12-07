package dataaccess;

import entities.DailyAggregate;
import entities.Stock;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import usecase.viewstockinfo.ViewStockInfoStockDataAccessInterface;

/** Decorates a stock history source with persistent, per-ticker caching. */
public class CachedStockHistoryDataAccessObject implements ViewStockInfoStockDataAccessInterface {
  private static final ZoneId MARKET_TIME_ZONE = ZoneId.of("America/New_York");
  private static final Logger LOGGER =
          Logger.getLogger(CachedStockHistoryDataAccessObject.class.getName());

  private final ViewStockInfoStockDataAccessInterface delegate;
  private final Path cacheDirectory;

  /**
   * Creates a stock history data access object that uses the app's configuration directory
   * for its cache.
   *
   * @param delegate The stock history source to decorate
   */
  public CachedStockHistoryDataAccessObject(ViewStockInfoStockDataAccessInterface delegate) {
    this(delegate, AppConfigDirectory.getPath().resolve("stock-history"));
  }

  CachedStockHistoryDataAccessObject(ViewStockInfoStockDataAccessInterface delegate,
                                    Path cacheDirectory) {
    this.delegate = delegate;
    this.cacheDirectory = cacheDirectory;
  }

  @Override
  public StockHistory getStockHistory(Stock stock, LocalDate from, LocalDate to) {
    StockHistory history;
    try {
      history = delegate.getStockHistory(stock, from, to);
    } catch (RuntimeException e) {
      return loadCachedHistory(stock).orElseThrow(() -> e);
    }
    if (history.isFromCache()) {
      return history;
    }

    List<DailyAggregate> rows = history.getDailyAggregates().stream()
            .filter(day -> {
              LocalDate date = day.getTime().atZone(MARKET_TIME_ZONE).toLocalDate();
              return !date.isBefore(from) && !date.isAfter(to);
            })
            .collect(Collectors.toList());
    StockHistory fresh = new StockHistory(history.getEndDate(), rows, false);
    if (rows.isEmpty()) {
      return loadCachedHistory(stock).orElse(fresh);
    }

    try {
      saveCachedDailyAggregates(stock, fresh);
    } catch (IOException | JSONException e) {
      LOGGER.log(Level.WARNING, "Could not save stock history to the cache", e);
    }
    return fresh;
  }

  private Optional<StockHistory> loadCachedHistory(Stock stock) {
    try {
      return getCachedDailyAggregates(stock)
              .filter(history -> !history.getDailyAggregates().isEmpty());
    } catch (IOException e) {
      LOGGER.log(Level.WARNING, "Could not read stock history from the cache", e);
      return Optional.empty();
    }
  }

  private Optional<StockHistory> getCachedDailyAggregates(Stock stock) throws IOException {
    try {
      JSONObject snapshot = new JSONObject(Files.readString(cacheFile(stock)));
      if (!stock.getTicker().equals(snapshot.getString("ticker"))) {
        throw new IOException("Cached ticker does not match the request");
      }

      LocalDate endDate = LocalDate.parse(snapshot.getString("endDate"));
      JSONArray days = snapshot.getJSONArray("days");
      List<DailyAggregate> history = new ArrayList<>();
      for (int i = 0; i < days.length(); i++) {
        JSONObject day = days.getJSONObject(i);
        history.add(new DailyAggregate(day.getDouble("open"), day.getDouble("close"),
                day.getDouble("high"), day.getDouble("low"), day.getDouble("volume"),
                day.getDouble("vwap"), Instant.parse(day.getString("time"))));
      }
      return Optional.of(new StockHistory(endDate, history, true));
    } catch (NoSuchFileException e) {
      return Optional.empty();
    } catch (JSONException | DateTimeException e) {
      throw new IOException("Invalid stock history cache", e);
    }
  }

  private void saveCachedDailyAggregates(Stock stock, StockHistory history) throws IOException {
    JSONArray days = new JSONArray();
    for (DailyAggregate day : history.getDailyAggregates()) {
      days.put(new JSONObject()
              .put("open", day.getOpen())
              .put("close", day.getClose())
              .put("high", day.getHigh())
              .put("low", day.getLow())
              .put("volume", day.getVolume())
              .put("vwap", day.getVolumeWeightedAveragePrice())
              .put("time", day.getTime().toString()));
    }
    JSONObject snapshot = new JSONObject()
            .put("ticker", stock.getTicker())
            .put("endDate", history.getEndDate().toString())
            .put("days", days);

    Files.createDirectories(cacheDirectory);
    Path temporary = Files.createTempFile(cacheDirectory, "stock-", ".tmp");
    Path destination = cacheFile(stock);
    try {
      Files.writeString(temporary, snapshot.toString());
      try {
        Files.move(temporary, destination,
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  private Path cacheFile(Stock stock) {
    String encodedTicker = URLEncoder.encode(stock.getTicker(), StandardCharsets.UTF_8);
    return cacheDirectory.resolve("stock-" + encodedTicker + ".json");
  }
}
