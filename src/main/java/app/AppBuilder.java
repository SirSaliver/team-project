package app;

import dataaccess.ApiStockDataAccessObject;
import dataaccess.CachedStockHistoryDataAccessObject;
import dataaccess.CompareTwoStocksDataAccessObject;
import dataaccess.EstimateRoiDataAccessObject;
import dataaccess.FileRiskProfileSettingsDataAccessObject;
import dataaccess.FileWatchlistDataAccessObject;
import interfaceadapter.addtowatchlist.AddToWatchlistController;
import interfaceadapter.addtowatchlist.AddToWatchlistPresenter;
import interfaceadapter.addtowatchlist.AddToWatchlistViewModel;
import interfaceadapter.comparetwostocks.CompareTwoStocksController;
import interfaceadapter.comparetwostocks.CompareTwoStocksPresenter;
import interfaceadapter.comparetwostocks.CompareTwoStocksViewModel;
import interfaceadapter.estimateroi.EstimateRoiController;
import interfaceadapter.estimateroi.EstimateRoiPresenter;
import interfaceadapter.estimateroi.EstimateRoiViewModel;
import interfaceadapter.pricechange.PriceChangeController;
import interfaceadapter.pricechange.PriceChangePresenter;
import interfaceadapter.pricechange.PriceChangeViewModel;
import interfaceadapter.removefromwatchlist.RemoveFromWatchlistController;
import interfaceadapter.removefromwatchlist.RemoveFromWatchlistPresenter;
import interfaceadapter.removefromwatchlist.RemoveFromWatchlistViewModel;
import interfaceadapter.setriskprofile.SetRiskProfileController;
import interfaceadapter.setriskprofile.SetRiskProfilePresenter;
import interfaceadapter.setriskprofile.SetRiskProfileViewModel;
import interfaceadapter.viewstockinfo.ViewStockInfoController;
import interfaceadapter.viewstockinfo.ViewStockInfoPresenter;
import interfaceadapter.viewstockinfo.ViewStockInfoViewModel;
import java.awt.BorderLayout;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import usecase.addtowatchlist.AddToWatchlistInputBoundary;
import usecase.addtowatchlist.AddToWatchlistInteractor;
import usecase.comparetwostocks.CompareTwoStocksInputBoundary;
import usecase.comparetwostocks.CompareTwoStocksInteractor;
import usecase.estimateroi.EstimateRoiInputBoundary;
import usecase.estimateroi.EstimateRoiInteractor;
import usecase.estimateroi.EstimateRoiOutputData;
import usecase.pricechange.PriceChangeInputBoundary;
import usecase.pricechange.PriceChangeInteractor;
import usecase.removefromwatchlist.RemoveFromWatchlistInputBoundary;
import usecase.removefromwatchlist.RemoveFromWatchlistInteractor;
import usecase.setriskprofile.SetRiskProfileInputBoundary;
import usecase.setriskprofile.SetRiskProfileInteractor;
import usecase.shared.projection.SellProjector;
import usecase.shared.projection.TargetGainSellStrategy;
import usecase.viewstockinfo.ViewStockInfoInputBoundary;
import usecase.viewstockinfo.ViewStockInfoInteractor;
import usecase.viewstockinfo.ViewStockInfoOutputData;
import view.AddToWatchlistView;
import view.CompareTwoStocksView;
import view.EstimateRoiView;
import view.PriceChangeView;
import view.SetRiskProfileView;
import view.ViewStockInfoView;

/**
 * Builds the application by wiring together the views, view models, presenters, interactors,
 * and data access objects.
 */
public class AppBuilder {
  private static final String RISK_PROFILE_SETTINGS_FILE = "risk_profile.json";
  private static final String WATCHLIST_FILE = "watchlist.json";

  private final JTabbedPane tabs = new JTabbedPane();

  private final ApiStockDataAccessObject stockDataAccessObject;
  private final FileRiskProfileSettingsDataAccessObject riskProfileSettingsDataAccessObject;
  private final FileWatchlistDataAccessObject watchlistDataAccessObject;

  private SetRiskProfileViewModel setRiskProfileViewModel;
  private SetRiskProfileView setRiskProfileView;
  private SetRiskProfileController setRiskProfileController;

  private ViewStockInfoView viewStockInfoView;
  private PriceChangeViewModel priceChangeViewModel;
  private PriceChangeView priceChangeView;

  /**
   * Creates a new AppBuilder.
   *
   * @param apiKey Massive.com API key
   * @throws IOException If the configuration directory could not be created
   */
  public AppBuilder(String apiKey) throws IOException {
    stockDataAccessObject = new ApiStockDataAccessObject(apiKey);
    riskProfileSettingsDataAccessObject =
            new FileRiskProfileSettingsDataAccessObject(RISK_PROFILE_SETTINGS_FILE);
    watchlistDataAccessObject = new FileWatchlistDataAccessObject(WATCHLIST_FILE);
  }

  /**
   * Adds the Set Risk Profile view to the application.
   *
   * @return This builder
   */
  public AppBuilder addSetRiskProfileView() {
    setRiskProfileViewModel = new SetRiskProfileViewModel();
    setRiskProfileView = new SetRiskProfileView(setRiskProfileViewModel);
    tabs.addTab("Risk Profile", null, setRiskProfileView,
            "Set an investment risk profile to estimate sell date/price of a stock");
    return this;
  }

  /**
   * Adds the Price Change view to the application, as an optional next step after a Set Risk
   * Profile estimate. Its tab stays disabled until an estimate is available. Must be called after
   * {@link #addSetRiskProfileView()} and before {@link #addSetRiskProfileUseCase()}.
   *
   * @return This builder
   */
  public AppBuilder addPriceChangeView() {
    priceChangeViewModel = new PriceChangeViewModel();
    priceChangeView = new PriceChangeView(priceChangeViewModel);
    tabs.addTab("Price Change", null, priceChangeView,
            "Estimate new sell date/price with a hypothetical price change"
            + " (can be used after setting a risk profile)");
    int tabIndex = tabs.indexOfComponent(priceChangeView);
    tabs.setEnabledAt(tabIndex, false);

    priceChangeViewModel.addPropertyChangeListener(event -> {
      if (PriceChangeViewModel.SCENARIO_PROPERTY.equals(event.getPropertyName())) {
        // Look the index up when enabling, in case other tabs were added after this one.
        SwingUtilities.invokeLater(() ->
                tabs.setEnabledAt(tabs.indexOfComponent(priceChangeView), true));
      }
    });
    setRiskProfileView.setPriceChangeNavigation(() -> tabs.setSelectedComponent(priceChangeView));
    return this;
  }

  /**
   * Adds the Price Change use case to the application. Must be called after
   * {@link #addPriceChangeView()}.
   *
   * @return This builder
   */
  public AppBuilder addPriceChangeUseCase() {
    PriceChangePresenter presenter = new PriceChangePresenter(priceChangeViewModel);
    PriceChangeInputBoundary interactor = new PriceChangeInteractor(stockDataAccessObject,
            presenter, new SellProjector(new TargetGainSellStrategy()));
    priceChangeView.setController(new PriceChangeController(interactor));
    return this;
  }

  /**
   * Adds the Set Risk Profile use case to the application. Must be called after
   * {@link #addSetRiskProfileView()}, and after {@link #addPriceChangeView()} if the Price Change
   * use case is included.
   *
   * @return This builder
   */
  public AppBuilder addSetRiskProfileUseCase() {
    // priceChangeViewModel is null unless addPriceChangeView() was called first
    SetRiskProfilePresenter presenter = new SetRiskProfilePresenter(setRiskProfileViewModel,
            priceChangeViewModel);
    SetRiskProfileInputBoundary interactor = new SetRiskProfileInteractor(
            stockDataAccessObject, riskProfileSettingsDataAccessObject,
            watchlistDataAccessObject, presenter,
            new SellProjector(new TargetGainSellStrategy()));
    setRiskProfileController = new SetRiskProfileController(interactor);
    setRiskProfileView.setController(setRiskProfileController);
    // Refresh the ticker choices whenever the tab is opened, since stocks may have been added to
    // or removed from the watchlist on another tab.
    tabs.addChangeListener(event -> {
      if (tabs.getSelectedComponent() == setRiskProfileView) {
        setRiskProfileController.loadWatchlist();
      }
    });
    return this;
  }

  /**
   * Adds and wires the Add Stocks tab, where the user searches for stocks to add to the watchlist.
   *
   * @return This builder
   */
  public AppBuilder addAddToWatchlistUseCase() {
    AddToWatchlistViewModel viewModel = new AddToWatchlistViewModel();
    AddToWatchlistPresenter presenter = new AddToWatchlistPresenter(viewModel);
    AddToWatchlistInputBoundary interactor = new AddToWatchlistInteractor(
            watchlistDataAccessObject, stockDataAccessObject, presenter);
    AddToWatchlistController controller = new AddToWatchlistController(interactor);
    tabs.addTab("Add Stocks", null, new AddToWatchlistView(viewModel, controller),
            "Add stocks to your watchlist");
    return this;
  }

  /**
   * Adds and wires the Stock Info tab, including the Estimate ROI panel.
   *
   * @return This builder
   */
  public AppBuilder addViewStockInfoUseCase() {
    ViewStockInfoViewModel viewModel = new ViewStockInfoViewModel();
    ViewStockInfoPresenter presenter = new ViewStockInfoPresenter(viewModel);
    ViewStockInfoInputBoundary interactor = new ViewStockInfoInteractor(
            new CachedStockHistoryDataAccessObject(stockDataAccessObject),
            watchlistDataAccessObject, presenter);
    ViewStockInfoController controller = new ViewStockInfoController(interactor);
    final ViewStockInfoView view = new ViewStockInfoView(viewModel, controller);

    // Estimate ROI (Use Case 4)
    EstimateRoiViewModel roiViewModel = new EstimateRoiViewModel();
    EstimateRoiDataAccessObject roiDataAccessObject =
            new EstimateRoiDataAccessObject(stockDataAccessObject);
    EstimateRoiInputBoundary roiInteractor = new EstimateRoiInteractor(
            roiDataAccessObject,
            new EstimateRoiPresenter(roiViewModel));
    EstimateRoiView roiView = new EstimateRoiView(roiViewModel,
            new EstimateRoiController(roiInteractor));

    // Tell the ROI panel which stock the user is currently viewing
    viewModel.addPropertyChangeListener(evt -> {
      if (ViewStockInfoViewModel.RESULT_PROPERTY.equals(evt.getPropertyName())) {
        ViewStockInfoOutputData result = viewModel.getState().getResult();
        String ticker = result == null ? null : result.getTicker();
        SwingUtilities.invokeLater(() -> roiView.setTicker(ticker));
      }
    });

    // Compare Two Stocks (Use Case 5)
    CompareTwoStocksViewModel compareViewModel = new CompareTwoStocksViewModel();
    CompareTwoStocksInputBoundary compareInteractor = new CompareTwoStocksInteractor(
            new CompareTwoStocksDataAccessObject(stockDataAccessObject, watchlistDataAccessObject),
            new CompareTwoStocksPresenter(compareViewModel));
    CompareTwoStocksView compareView = new CompareTwoStocksView(compareViewModel,
            new CompareTwoStocksController(compareInteractor));

    // Comparing is possible once there is an estimate, using the same amount and history length.
    // They are taken from the estimate itself, so they always match the numbers on screen.
    roiViewModel.addPropertyChangeListener(evt -> SwingUtilities.invokeLater(() -> {
      EstimateRoiOutputData estimate = roiViewModel.getState().getResult();
      if (estimate == null) {
        compareView.setParameters(roiViewModel.getCurrentTicker(), null, null);
      } else {
        compareView.setParameters(estimate.getTicker(), estimate.getAmount(),
                estimate.getHistoryLength());
      }
    }));

    JPanel bottom = new JPanel(new BorderLayout());
    bottom.add(roiView, BorderLayout.NORTH);
    bottom.add(compareView, BorderLayout.CENTER);

    // Put the Stock Info view and the ROI panel together in one tab
    JPanel stockTab = new JPanel(new BorderLayout());
    stockTab.add(view, BorderLayout.CENTER);
    stockTab.add(bottom, BorderLayout.SOUTH);

    tabs.addChangeListener(event -> {
      if (tabs.getSelectedComponent() == stockTab) {
        controller.loadWatchlist();
      }
    });
    tabs.addTab("Stock Info", null, stockTab, "View and compare stocks in your watchlist");
    viewStockInfoView = view;
    return this;
  }

  /**
   * Adds the Remove button to each stock in the Stock Info tab's watchlist. Must be called after
   * {@link #addViewStockInfoUseCase()}.
   *
   * @return This builder
   * @throws IllegalStateException If {@link #addViewStockInfoUseCase()} has not been called yet
   */
  public AppBuilder addRemoveFromWatchlistUseCase() {
    if (viewStockInfoView == null) {
      throw new IllegalStateException(
              "addViewStockInfoUseCase() must be called before addRemoveFromWatchlistUseCase()");
    }
    RemoveFromWatchlistViewModel viewModel = new RemoveFromWatchlistViewModel();
    RemoveFromWatchlistPresenter presenter = new RemoveFromWatchlistPresenter(viewModel);
    RemoveFromWatchlistInputBoundary interactor = new RemoveFromWatchlistInteractor(
            watchlistDataAccessObject, presenter);
    RemoveFromWatchlistController controller = new RemoveFromWatchlistController(interactor);
    viewStockInfoView.setRemoveFromWatchlist(viewModel, controller);
    return this;
  }

  /**
   * Builds the application window.
   *
   * @return The application's main frame
   */
  public JFrame build() {
    JFrame application = new JFrame("Stock Tracker");
    application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    application.add(tabs);

    if (setRiskProfileController != null) {
      // Restore the user's saved risk profile settings from the previous run.
      setRiskProfileController.loadSettings();
      setRiskProfileController.loadWatchlist();
      tabs.setSelectedComponent(setRiskProfileView);
    }
    application.pack();
    application.setLocationRelativeTo(null);
    return application;
  }
}
