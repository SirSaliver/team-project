package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Tests for {@link Stock}. */
class StockTest {

  @Test
  void getTickerReturnsConstructorValue() {
    assertEquals("AAPL", new Stock("AAPL").getTicker());
  }

  @Test
  void rejectsNullTicker() {
    assertThrows(IllegalArgumentException.class, () -> new Stock(null));
  }

  @Test
  void rejectsEmptyTicker() {
    assertThrows(IllegalArgumentException.class, () -> new Stock(""));
  }

  @Test
  void rejectsBlankTicker() {
    assertThrows(IllegalArgumentException.class, () -> new Stock("   "));
  }

  @Test
  void equalsItself() {
    Stock stock = new Stock("AAPL");
    assertEquals(stock, stock);
  }

  @Test
  void stocksWithSameTickerAreEqualWithSameHashCode() {
    Stock a = new Stock("AAPL");
    Stock b = new Stock("AAPL");
    assertEquals(a, b);
    assertEquals(a.hashCode(), b.hashCode());
  }

  @Test
  void stocksWithDifferentTickersAreNotEqual() {
    assertNotEquals(new Stock("AAPL"), new Stock("MSFT"));
  }

  @Test
  void notEqualToNullOrOtherType() {
    Stock stock = new Stock("AAPL");
    assertFalse(stock.equals(null));
    assertFalse(stock.equals("AAPL"));
  }
}
