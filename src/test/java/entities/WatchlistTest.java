package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for {@link Watchlist}. */
class WatchlistTest {
  private final Stock aapl = new Stock("AAPL");
  private final Stock msft = new Stock("MSFT");

  @Test
  void constructorKeepsOrderAndDropsDuplicates() {
    Watchlist watchlist = new Watchlist(List.of(aapl, msft, new Stock("AAPL")));
    assertEquals(List.of(aapl, msft), watchlist.getStocks());
  }

  @Test
  void emptyWatchlistHasNoStocks() {
    Watchlist watchlist = new Watchlist(List.of());
    assertTrue(watchlist.getStocks().isEmpty());
    assertFalse(watchlist.containsStock(aapl));
  }

  @Test
  void addStockAddsNewStock() {
    Watchlist watchlist = new Watchlist(List.of());
    assertTrue(watchlist.addStock(aapl));
    assertTrue(watchlist.containsStock(aapl));
    assertEquals(List.of(aapl), watchlist.getStocks());
  }

  @Test
  void addStockRejectsDuplicate() {
    Watchlist watchlist = new Watchlist(List.of(aapl));
    assertFalse(watchlist.addStock(new Stock("AAPL")));
    assertEquals(1, watchlist.getStocks().size());
  }

  @Test
  void removeStockRemovesPresentStock() {
    Watchlist watchlist = new Watchlist(List.of(aapl, msft));
    assertTrue(watchlist.removeStock(new Stock("AAPL")));
    assertFalse(watchlist.containsStock(aapl));
    assertEquals(List.of(msft), watchlist.getStocks());
  }

  @Test
  void removeStockReturnsFalseWhenAbsent() {
    Watchlist watchlist = new Watchlist(List.of(aapl));
    assertFalse(watchlist.removeStock(msft));
    assertEquals(List.of(aapl), watchlist.getStocks());
  }

  @Test
  void getStocksIsUnmodifiable() {
    Watchlist watchlist = new Watchlist(List.of(aapl));
    assertThrows(UnsupportedOperationException.class, () -> watchlist.getStocks().add(msft));
  }
}
