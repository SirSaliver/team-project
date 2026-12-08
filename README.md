# Project Name: Stock Tracker

## Team Information

### Team Members

- Vichaya (Angie) Trakulkajornsak
- Aidan Sun
- Franziska von Janson
- Yunda (Rydan) Qu

## Project Description

Stock Tracker is a Java desktop application for following stocks and exploring hypothetical investment outcomes. Users can search for U.S. stocks, save a watchlist, see the latest completed trading day's data, and review a year of price history. They can also estimate and compare one-year returns, set a risk profile to estimate a sell date and price, and explore how a price change would affect that estimate.

## User Stories

- As a potential buyer, I want to search for a stock by ticker symbol or company name and add it to my watchlist, so that I can keep track of the stocks I'm interested in.
- As a potential buyer, I want to remove a stock from my watchlist, so that it only contains stocks I still care about.
- As a potential buyer, I want to view the current information and one-year price history of a stock on my watchlist, so that I can judge how it has been performing.
- As a potential buyer, I want to enter a dollar amount and see its estimated value after one year, so that I can see how much I could gain or lose.
- As a potential buyer, I want to compare the estimated return of the stock I'm viewing with another stock on my watchlist, so that I can choose the better use of the same amount of money.
- As a potential buyer, I want to choose a risk profile and see the estimated date and price at which to sell, so that I know when to take my profit.
- As a potential buyer, I want to see how my estimated sell date, price and profit change if the stock's price rises or falls by a percentage, so that I can plan for different outcomes.

## Use Cases

### Use Case 1: Adding stocks to the watchlist by searching (AddToWatchlist) - Angie

**Primary actor:** Potential buyer

**Preconditions:**

* The application is open.
* The device is connected to the internet.

**Trigger:** The user asks to search for a stock by ticker symbol or company name.

**Success outcome:** A list of matching stocks is shown, each with its symbol, company name and exchange. If the user requests to add a stock to the watchlist, it is added successfully.

**Main success scenario:**

1. The user enters a ticker symbol or company name and asks to search.
2. The system finds stocks that match the text entered.
3. The system shows the matching stocks.
4. The user asks to add a stock to their watchlist.
5. The system checks that the stock can be added, then saves the stock to the watchlist.
6. The system confirms that the stock has been added.

Steps 4-6 are optional. If there are multiple search results, they can be repeated multiple times.

**Extensions:**

* 1a. The user submits an empty search.
  1. The system asks the user to enter a symbol or name, and the use case ends.
* 2a. No stock matches the text entered.
  1. The system tells the user that no stocks were found.
  2. The use case ends with no results shown.
* 2b. The system cannot reach the market data provider.
  1. The system explains that the search could not be completed and that the user may try again.
  2. The use case ends with no results shown.
* 5a. The system cannot save the watchlist.
  1. The system explains that the stock was not added and that the user may try again.
  2. The use case ends with the watchlist unchanged.

### Use Case 2: Remove a stock from the watchlist (RemoveFromWatchlist) - Angie

**Primary actor:** Potential buyer

**Preconditions:**

* The user is viewing their watchlist, which contains at least one stock.

**Trigger:** The user asks to remove a stock from the watchlist.

**Success outcome:** The stock no longer appears on the watchlist, including after the application is reopened.

**Main success scenario:**

1. The user asks to remove a stock from the watchlist.
2. The system saves the watchlist without that stock.
3. The system shows the updated watchlist.

**Extensions:**

* 2a. The system cannot save the change.
  1. The system explains that the stock was not removed and that the user may try again.
  2. The use case ends with the watchlist unchanged.

### Use Case 3: View stock information (ViewStockInfo) - Rydan

**Primary actor:** Potential buyer

**Preconditions:**

* The user is viewing their watchlist.

**Trigger:** The user asks to view the details of one stock in the watchlist.

**Success outcome:** The stock's current information and price history are displayed.

**Main success scenario:**

1. The user clicks **View** next to a stock on the watchlist.
2. The system retrieves the stock's latest price, daily change (amount and percentage), daily high and low, and trading volume.
3. The system shows this information in a data table with the stock's price history for 1 year in a chart.

**Extensions:**

* 2a. The system cannot retrieve current data.
  1. The system explains that the data is unavailable and that the user may try again.
  2. If earlier data for this stock is available, the system shows it and clearly marks it as out of date. Otherwise, the use case ends.

### Use Case 4: Estimate a future return on an investment (EstimateROI) - Frannie

**Primary actor:** Potential buyer

**Preconditions:**

* The user is viewing the details of a stock.

**Trigger:** The user asks for an estimated future return on a dollar amount.

**Success outcome:** The user sees the estimated value of the investment after the specified time period, with the estimated profit or loss in dollars and as a percentage, and a notice that the estimate is based on past performance and is not financial advice.

**Main success scenario:**

1. The user enters an amount to invest and asks for an estimate.
2. The system checks that the amount is valid.
3. The system estimates the stock's future performance (by default after 1 year) from its recent price history, using a default history length.
4. The system shows the estimated value, profit or loss (amount and percentage), the history length the estimate is based on, and the notice.
5. The user chooses a different history length from the available options.
6. The system produces a new estimate for the same stock and amount, based on the chosen length.
7. The system shows the updated estimate and states the history length it is based on.

Steps 5-7 may repeat or be skipped.

**Extensions:**

* 2a. The amount is not a positive number.
  1. The system explains what is expected and asks the user to enter the amount again.
* 3a, 5a. The stock does not have enough history to produce an estimate.
  1. The system explains this, and the estimate shown, if any, is unchanged.
* 3b. The system cannot retrieve price history.
  1. The system explains that the estimate could not be produced and that the user may try again.
  2. The use case ends with no estimate shown.

### Use Case 5: Compare the future return of two stocks (CompareTwoStocks) - Frannie

**Primary actor:** Potential buyer

**Preconditions:**

* The watchlist contains at least two stocks.
* The user is viewing the predicted future return of one stock.

**Trigger:** The user asks to compare the currently-viewed stock with another from their watchlist.

**Success outcome:** The two stocks' predicted future performance from the same dollar amount are shown side by side.

**Main success scenario:**

1. The user chooses another stock from a dropdown, populated from the watchlist but without the currently-viewed stock, and asks to compare it with the one currently viewed.
2. The system estimates the future performance of the new stock using the same parameters (such as dollar amount, future performance range, and past data range).
3. The system shows the two stocks side by side, including each one's current price and percentage return over the range.

**Extensions:**

* 2a. Data cannot be retrieved for the new stock.
  1. The system explains the stock's data is unavailable and that the user may try again.
  2. The use case ends with no comparison shown.
* 2b. One stock has less history than the requested range.
  1. The system tells the user, and compares the two over the longest period both have.

### Use Case 6: Set a risk profile and view the estimated sell date and price (SetRiskProfile) - Aidan

**Primary actor:** Potential buyer

**Preconditions:**

* The user is viewing the details of a stock and has entered an investment amount.

**Trigger:** The user asks to see an estimated sell date and price, or changes their risk profile.

**Success outcome:** The user sees an estimated sell date and price that match the chosen risk profile. The risk profile is remembered the next time the application is opened.

**Main success scenario:**

1. The user chooses a risk profile (for example, conservative, moderate or aggressive) or a custom one with user-supplied parameters.
2. The system saves the user's risk profile.
3. The system estimates a sell date and sell price for the investment that fit the chosen profile.
4. The system shows the estimated sell date, sell price and resulting profit or loss, with the notice that this is an estimate based on past performance.
5. The user chooses a different risk profile.
6. The system shows an updated estimated sell date and price.

Steps 5-6 may repeat or be skipped.

**Extensions:**

* 1a. The user enters an invalid parameter (such as a negative max holding period).
  1. The system explains which parameter is invalid, and the use case does not continue.
* 2a. The system cannot save the risk profile.
  1. The system continues with the chosen profile for this session and tells the user it will not be remembered.
* 3a. The stock does not have enough history to produce an estimate.
  1. The system explains this, and the use case ends with no estimate shown.
* 3b. The system cannot retrieve price history.
  1. The system explains that the estimate could not be produced and that the user may try again.
  2. The use case ends with no estimate shown.

### Use Case 7: Explore a "what if the price changes" scenario (ExplorePriceChangeScenario) - Aidan

**Primary actor:** Potential buyer

**Preconditions:**

* An estimated sell date and price is displayed for a stock, investment amount, and risk profile.

**Trigger:** The user asks to see what would happen if the stock's price rose or fell by a given percentage.

**Success outcome:** The user sees how the profit or loss and the estimated sell date and price differ under the chosen scenario, alongside the original estimate.

**Main success scenario:**

1. The user chooses whether the price rises or falls and enters a percentage change.
2. The system checks that the percentage is valid.
3. The system recalculates the profit or loss, and the estimated sell date and price, assuming the change happens.
4. The system shows the scenario result next to the original estimate.

**Extensions:**

* 2a. The percentage is not a valid number, or a fall would take the price below zero.
  1. The system explains what is allowed and asks the user to enter it again.

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| Angie | Use Case 1, 2 |
| Aidan | Use Case 6, 7 |
| Franziska | Use Case 4, 5 |
| Rydan | Use Case 3 |

## Entities

| Entity | Role |
| --- | --- |
| `Stock` | Identifies a stock by its ticker symbol. |
| `Watchlist` | Holds the stocks the user is following. |
| `DailyAggregate` | Stores a trading day's open, high, low, close, volume, volume-weighted average price, and timestamp. |
| `GrowthStats` | Calculates average daily log return and volatility from historical prices. |
| `RiskProfile` | Holds the target gain and maximum holding period in trading days. |
| `RiskProfilePreset` | Provides Conservative, Moderate, and Aggressive profiles. |
| `RiskProfileSettings` | Stores the selected risk profile and the historical price window. |

## API Usage

**API Name: Massive**

- The app searches active stock listings by ticker or company name and shows the symbol, company name, and primary exchange. [All Tickers endpoint](https://massive.com/docs/rest/stocks/tickers/all-tickers)
- The app retrieves daily price and volume data for the Stock Info table and chart, the return estimates and comparisons, and the Risk Profile projections. [Custom Bars endpoint](https://massive.com/docs/rest/stocks/aggregates/custom-bars)

## Design Diagrams

### UML Class Diagram

The diagram shows the fields, constructors, methods, and relationships of the seven domain entities.
`+` marks public members, `-` marks private members, and `$` marks static members.

```mermaid
classDiagram
    class Stock {
        -String ticker
        +Stock(String ticker)
        +getTicker() String
        +equals(Object other) boolean
        +hashCode() int
    }
    class Watchlist {
        -List~Stock~ stocks
        +Watchlist(List~Stock~ stocks)
        +getStocks() List~Stock~
        +containsStock(Stock stock) boolean
        +addStock(Stock stock) boolean
        +removeStock(Stock stock) boolean
    }
    class DailyAggregate {
        -double open
        -double close
        -double high
        -double low
        -double volume
        -double volumeWeightedAveragePrice
        -Instant time
        +DailyAggregate(double open, double close, double high, double low, double volume, double volumeWeightedAveragePrice, Instant time)
        +getOpen() double
        +getClose() double
        +getHigh() double
        +getLow() double
        +getVolume() double
        +getVolumeWeightedAveragePrice() double
        +getTime() Instant
    }
    class GrowthStats {
        -double averageDailyReturn
        -double volatility
        +GrowthStats(List~DailyAggregate~ priceHistory)
        -isCloseToZero(double x) boolean
        -getLogReturns(List~DailyAggregate~ priceHistory) ArrayList~Double~
        +getAverageDailyReturn() double
        +getVolatility() double
    }
    class RiskProfile {
        -double targetGain
        -int maxHoldingPeriod
        +RiskProfile(double targetGain, int maxHoldingPeriod)
        +getTargetGain() double
        +getMaxHoldingPeriod() int
    }
    class RiskProfilePreset {
        <<enumeration>>
        CONSERVATIVE
        MODERATE
        AGGRESSIVE
        -double EPSILON$
        -double targetGain
        -int maxHoldingPeriod
        -RiskProfilePreset(double targetGain, int maxHoldingPeriod)
        +getTargetGain() double
        +getMaxHoldingPeriod() int
        +toRiskProfile() RiskProfile
        +matching(RiskProfile profile) Optional~RiskProfilePreset~$
    }
    class RiskProfileSettings {
        -RiskProfile riskProfile
        -int priceWindowMonths
        +RiskProfileSettings(RiskProfile riskProfile, int priceWindowMonths)
        +getRiskProfile() RiskProfile
        +getPriceWindowMonths() int
    }
    Watchlist --> "0..*" Stock : holds
    RiskProfileSettings --> "1" RiskProfile : stores
    RiskProfilePreset ..> RiskProfile : creates
    GrowthStats ..> DailyAggregate : analyzes
```

### Sequence Diagram

View Stock Info fetches current history and uses the ticker's saved history when fresh data is unavailable.

```mermaid
sequenceDiagram
    actor User
    participant View as Stock Info View
    participant Controller as ViewStockInfoController
    participant Interactor as ViewStockInfoInteractor
    participant DAO as CachedStockHistoryDataAccessObject
    participant API as ApiStockDataAccessObject
    participant JSON as Local history file
    participant Presenter as Presenter and ViewModel

    User->>View: Click View next to a ticker
    View->>Controller: Request stock details
    Controller->>Interactor: Execute stock lookup
    Interactor->>Interactor: Verify ticker is on the watchlist
    Interactor->>DAO: getStockHistory
    DAO->>API: Request daily price data
    alt Fresh history is available
        API-->>DAO: Daily aggregates
        DAO->>JSON: Save the ticker's history
    else Fresh history is unavailable
        API-->>DAO: Failed or empty request
        DAO->>JSON: Read the ticker's saved history
    end
    DAO-->>Interactor: History and source, or lookup failure
    Interactor->>Presenter: Prepare the result
    Presenter-->>View: Notify the view of the update
    View-->>User: Show chart and table or an error
```

## How to Run

1. Install a desktop JDK and Maven. Use **JDK 17 or newer** for the full test suite.
2. Open the repository in IntelliJ IDEA as a Maven project by opening `pom.xml`.
3. Create an **Application** run configuration with `app.Main` as the main class. In **Environment variables**, set `MASSIVE_API_KEY` to your Massive API key.
4. Run `app.Main`. Open **Add Stocks**, search for a ticker, select a result, and click **Add to watchlist**. Then open **Stock Info** and click **View** next to that ticker.

Run the tests from the repository root:

```sh
mvn test
```

The JaCoCo coverage report is generated at `target/site/jacoco/index.html`.

## Data Persistence

The app stores the watchlist and risk profile settings as JSON in the operating system's app configuration folder. These settings are restored when the app reopens. Stock Info also saves a separate JSON history for each ticker. If a fresh request fails or returns no usable history, the app can display saved data for that ticker with an out-of-date warning.

## Screenshot

**Stock Info** shows the watchlist, a one-year weekly candlestick chart, and the latest available end-of-day data.

![Stock Info showing AAPL and NVDA in the watchlist and AAPL's one-year chart and end-of-day table](docs/stock-info.png)

