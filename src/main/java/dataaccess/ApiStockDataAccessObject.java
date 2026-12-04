package dataaccess;

import entities.DailyAggregate;
import entities.Stock;
import io.polygon.kotlin.sdk.DefaultJvmHttpClientProvider;
import io.polygon.kotlin.sdk.rest.AggregateDTO;
import io.polygon.kotlin.sdk.rest.AggregatesDTO;
import io.polygon.kotlin.sdk.rest.AggregatesParametersBuilder;
import io.polygon.kotlin.sdk.rest.PolygonRestClient;
import io.polygon.kotlin.sdk.rest.reference.SupportedTickersParametersBuilder;
import io.polygon.kotlin.sdk.rest.reference.TickerDTO;
import io.polygon.kotlin.sdk.rest.reference.TickersDTO;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import usecase.addtowatchlist.AddToWatchlistStockDataAccessInterface;
import usecase.addtowatchlist.StockSearchResult;
import usecase.pricechange.PriceChangeStockDataAccessInterface;
import usecase.setriskprofile.SetRiskProfileStockDataAccessInterface;
import usecase.viewstockinfo.ViewStockInfoStockDataAccessInterface;

/**
 * Implementation of the Data Access Object (DAO) for accessing stock data that uses the Massive.com
 * API.
 */
public class ApiStockDataAccessObject implements SetRiskProfileStockDataAccessInterface,
        PriceChangeStockDataAccessInterface, AddToWatchlistStockDataAccessInterface,
        ViewStockInfoStockDataAccessInterface {
  private static final int SEARCH_RESULT_LIMIT = 20;

  private final PolygonRestClient client;

  /**
   * Constructs a new data access object.
   *
   * @param apiKey Massive.com API key
   */
  public ApiStockDataAccessObject(String apiKey) {
    if ("".equals(apiKey)) {
      throw new IllegalArgumentException("API key cannot be empty");
    }

    client = new PolygonRestClient(apiKey, new DefaultJvmHttpClientProvider(), "api.massive.com");
  }

  private <T extends Number> T getNullableSafe(T x, T fallback) {
    return Optional.ofNullable(x).orElse(fallback);
  }

  /**
   * Accesses the daily aggregates of a stock across a specified time period. In each aggregate
   * object returned in the list, if a data point is not returned by the API, it is set to zero.
   *
   * @param stock The stock to look up data for
   * @param from Start day of the time period
   * @param to End day of the time period
   * @return A list of aggregate objects for each day in the specified range
   */
  @Override
  public ArrayList<DailyAggregate> getDailyAggregates(Stock stock, LocalDate from, LocalDate to) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    AggregatesDTO aggs;
    try {
      aggs = client.getAggregatesBlocking(
              new AggregatesParametersBuilder()
                      .ticker(stock.getTicker())
                      .timespan("day")
                      .fromDate(from.format(formatter))
                      .toDate(to.format(formatter))
                      .build()
      );
    } catch (Exception e) {
      // The SDK is written in Kotlin, so it can throw checked exceptions such as
      // UnknownHostException (when offline) without declaring them. Rethrow them unchecked so
      // callers' RuntimeException handlers see every failure.
      throw new IllegalStateException("Could not load prices for " + stock.getTicker(), e);
    }

    ArrayList<DailyAggregate> result = new ArrayList<>();
    for (AggregateDTO dto : aggs.getResults()) {
      DailyAggregate aggregate = new DailyAggregate(
              getNullableSafe(dto.getOpen(), 0.0),
              getNullableSafe(dto.getClose(), 0.0),
              getNullableSafe(dto.getHigh(), 0.0),
              getNullableSafe(dto.getLow(), 0.0),
              getNullableSafe(dto.getVolume(), 0.0),
              getNullableSafe(dto.getVolumeWeightedAveragePrice(), 0.0),
              Instant.ofEpochMilli(getNullableSafe(dto.getTimestampMillis(), 0L))
      );
      result.add(aggregate);
    }
    return result;
  }

  @Override
  public StockHistory getStockHistory(Stock stock, LocalDate from, LocalDate to) {
    return new StockHistory(to, getDailyAggregates(stock, from, to), false);
  }

  /**
   * Searches active stock listings whose ticker symbol or company name contains the query.
   *
   * @param query The text to search for
   * @return Up to twenty matching stocks, sorted by ticker
   * @throws IOException If the API request fails
   */
  @Override
  public List<StockSearchResult> searchStocks(String query) throws IOException {
    TickersDTO response;
    try {
      response = client.getReferenceClient().getSupportedTickersBlocking(
              new SupportedTickersParametersBuilder()
                      .search(query)
                      .market("stocks")
                      .activeSymbolsOnly(true)
                      .limit(SEARCH_RESULT_LIMIT)
                      .build());
    } catch (Exception e) {
      // The SDK is written in Kotlin, so network failures can arrive as undeclared checked
      // exceptions (such as UnknownHostException) as well as unchecked ones.
      throw new IOException("Stock search failed", e);
    }

    List<StockSearchResult> results = new ArrayList<>();
    if (response.getResults() == null) {
      return results;
    }
    for (TickerDTO dto : response.getResults()) {
      if (dto.getTicker() != null && !dto.getTicker().isBlank()) {
        results.add(new StockSearchResult(dto.getTicker(), dto.getName(),
                dto.getPrimaryExchange()));
      }
    }
    return results;
  }
}
