package dataaccess;

import entities.Stock;
import entities.Watchlist;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.json.JSONArray;
import org.json.JSONException;
import usecase.addtowatchlist.AddToWatchlistWatchlistDataAccessInterface;
import usecase.removefromwatchlist.RemoveFromWatchlistDataAccessInterface;
import usecase.setriskprofile.SetRiskProfileWatchlistDataAccessInterface;
import usecase.viewstockinfo.ViewStockInfoWatchlistDataAccessInterface;

/**
 * Implementation of the Data Access Object (DAO) for the watchlist that uses a JSON file to
 * persist the data.
 */
public class FileWatchlistDataAccessObject implements ViewStockInfoWatchlistDataAccessInterface,
        AddToWatchlistWatchlistDataAccessInterface, SetRiskProfileWatchlistDataAccessInterface,
        RemoveFromWatchlistDataAccessInterface {
  private final Path watchlistFile;
  /** Held by every write, so one read-modify-write can never overwrite another's change. */
  private final Object writeLock = new Object();

  /**
   * Creates a new data access object.
   *
   * @param fileName The name of the file to store the watchlist
   * @throws IOException If the directory to contain the watchlist file could not be created
   */
  public FileWatchlistDataAccessObject(String fileName) throws IOException {
    watchlistFile = AppConfigDirectory.resolve(fileName);
  }

  /**
   * Constructs a watchlist entity by reading the JSON file.
   *
   * @return A Watchlist object corresponding to the contents of the JSON file, or an empty
   *     watchlist if the file does not exist yet
   * @throws IOException If the file could not be read or does not contain valid watchlist data
   */
  @Override
  public Watchlist readWatchlist() throws IOException {
    String jsonString;
    try {
      jsonString = Files.readString(watchlistFile);
    } catch (NoSuchFileException e) {
      return new Watchlist(new ArrayList<>());
    }

    try {
      JSONArray array = new JSONArray(jsonString);
      ArrayList<Stock> stocksList = new ArrayList<>();
      for (int i = 0; i < array.length(); i++) {
        stocksList.add(new Stock(array.getString(i)));
      }
      return new Watchlist(stocksList);
    } catch (JSONException | IllegalArgumentException e) {
      throw new IOException("Invalid watchlist data", e);
    }
  }

  @Override
  public List<Stock> getWatchlistStocks() throws IOException {
    return readWatchlist().getStocks();
  }

  /**
   * Reads the watchlist, applies a change to it and saves it, all while holding the lock that
   * every other update and save also holds. Two updates that run at the same time (for example,
   * adding one stock while removing another) therefore happen one after the other, and the second
   * always starts from the watchlist the first one saved.
   *
   * @param change Changes the watchlist it is given and returns whether anything changed; the
   *     watchlist is saved only if it returns true
   * @return The watchlist after the change, which is what is now saved
   * @throws IOException If the watchlist could not be read or saved; a failed save leaves the
   *     previously saved watchlist intact
   */
  @Override
  public Watchlist updateWatchlist(Predicate<Watchlist> change) throws IOException {
    synchronized (writeLock) {
      Watchlist watchlist = readWatchlist();
      if (change.test(watchlist)) {
        saveWatchlist(watchlist);
      }
      return watchlist;
    }
  }

  /**
   * Writes a watchlist entity to the JSON file, replacing whatever was saved before. The data is
   * first written to a temporary file that then replaces the watchlist file, so a failed save
   * leaves the previous watchlist intact. To change the saved watchlist based on what it currently
   * holds, use {@link #updateWatchlist} instead, so that concurrent changes are not lost.
   *
   * @param watchlist The watchlist to save
   * @throws IOException If the file could not be written to
   */
  public void saveWatchlist(Watchlist watchlist) throws IOException {
    synchronized (writeLock) {
      writeWatchlistFile(watchlist);
    }
  }

  private void writeWatchlistFile(Watchlist watchlist) throws IOException {
    JSONArray array = new JSONArray(watchlist.getStocks().stream().map(Stock::getTicker).toArray());
    Path tempFile = Files.createTempFile(watchlistFile.getParent(), "watchlist", ".tmp");
    try {
      Files.writeString(tempFile, array.toString());
      try {
        Files.move(tempFile, watchlistFile, StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(tempFile, watchlistFile, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(tempFile);
    }
  }
}
