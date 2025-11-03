package application.movie_app;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.util.Duration;

import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class MovieController {
    @FXML private VBox mainContainer;
    @FXML private ScrollPane cardcontainer;
    @FXML private HBox themeToggleBox;
    @FXML private Button watchLaterButton;
    @FXML private TilePane moviesGrid;
    @FXML private TextField searchField;
    @FXML private Button searchButton;
    @FXML private Button filterButton;
    @FXML private ListView<String> suggestionListView;
    @FXML private Button themeButton;
    @FXML private Label result;

    private boolean isDarkMode = false; // Start with light mode
    private DatabaseManager dbManager;
    private List<DatabaseManager.Movie> allMovies = new ArrayList<>();
    private List<DatabaseManager.Movie> filteredMovies = new ArrayList<>();
    private List<String> selectedGenres = new ArrayList<>();
    private final String currentUserId = "user1";
    private boolean isViewingWatchlist = false;

    // Theme color constants
    private static final String DARK_BACKGROUND = "#1a1a1a";
    private static final String DARK_CARD_BACKGROUND = "#2d2d2d";
    private static final String DARK_CARD_HOVER = "#3d3d3d";
    private static final String DARK_TEXT = "#ffffff";
    private static final String DARK_SECONDARY_TEXT = "#b0b0b0";
    private static final String DARK_ACCENT = "#4a9eff";

    private static final String LIGHT_BACKGROUND = "#f5f5f5";
    private static final String LIGHT_CARD_BACKGROUND = "#ffffff";
    private static final String LIGHT_CARD_HOVER = "#f0f0f0";
    private static final String LIGHT_TEXT = "#212121";
    private static final String LIGHT_SECONDARY_TEXT = "#757575";
    private static final String LIGHT_ACCENT = "#1976d2";

    @FXML
    public void initialize() {
        try {
            dbManager = new DatabaseManager();
            if (!dbManager.testConnection()) {
                showError("Database Error", "Could not connect to database");
                return;
            }

            loadMoviesFromDB();
            setupAutoSuggestion();
            setupThemeButton();
            applyTheme(); // Apply initial theme
            searchField.setMaxWidth(Double.MAX_VALUE);
            moviesGrid.setHgap(15);
            moviesGrid.setVgap(30);
            moviesGrid.setPrefTileWidth(200);
            moviesGrid.setPrefTileHeight(320);

            Platform.runLater(() -> {
                moviesGrid.getScene().getWindow().widthProperty().addListener((obs, oldVal, newVal) -> {
                    adjustTilePaneColumns();
                });
                adjustTilePaneColumns();
            });

            setupSearchField();

        } catch (Exception e) {
            showError("Initialization Error", e.getMessage());
            e.printStackTrace();
        }
    }

    private void setupSearchField() {
        // Make sure searchField does not get focus or show cursor until clicked
        searchField.setFocusTraversable(false);
        searchField.setEditable(false);

        // Show cursor and allow input only when clicked
        searchField.setOnMouseClicked(event -> {
            searchField.setEditable(true);
            searchField.setFocusTraversable(true);
            searchField.requestFocus();
        });

        // Hide suggestionListView if user clicks outside searchField or suggestionListView
        Platform.runLater(() -> {
            Scene scene = searchField.getScene();
            scene.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                if (!searchField.isHover() && !suggestionListView.isHover()) {
                    suggestionListView.setVisible(false);
                    suggestionListView.setManaged(false);
                    suggestionListView.setMouseTransparent(true);
                    searchField.setEditable(false);
                    searchField.setFocusTraversable(false);
                }
            });
        });
    }

    private void adjustTilePaneColumns() {
        double cardWidth = 220;
        double horizontalgap = 15;
        double padding = 30;

        double availableWidth = moviesGrid.getWidth() - padding;
        if (availableWidth > 0) {
            int columns = (int) ((availableWidth + horizontalgap) / (cardWidth + horizontalgap));
            columns = Math.max(1, columns);
            moviesGrid.setPrefColumns(columns);
        }
    }

    private void loadMoviesFromDB() {
        try {
            moviesGrid.getChildren().clear();
            DatabaseManager.Movie[] movies = dbManager.getMovies();

            if (movies == null || movies.length == 0) {
                showAlert("Info", "No movies found in database");
                return;
            }

            allMovies = Arrays.asList(movies);
            filteredMovies = new ArrayList<>(allMovies);
            isViewingWatchlist = false;
            result.setText("Top Rated Movies");
            displayMovies(filteredMovies);

        } catch (Exception e) {
            showError("Database Error", "Failed to load movies: " + e.getMessage());
        }
    }

    private void setupAutoSuggestion() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.length() >= 2) {
                ObservableList<String> suggestions = FXCollections.observableArrayList(
                        allMovies.stream()
                                .filter(movie -> movie.title.toLowerCase().contains(newValue.toLowerCase()))
                                .map(movie -> movie.title)
                                .collect(Collectors.toList())
                );

                boolean hasSuggestions = !suggestions.isEmpty();
                suggestionListView.setItems(suggestions);
                suggestionListView.setVisible(hasSuggestions);
                suggestionListView.setManaged(hasSuggestions);
                suggestionListView.setMouseTransparent(!hasSuggestions);

                // Apply theme to suggestion list
                applySuggestionListTheme();

            } else {
                suggestionListView.setVisible(false);
                suggestionListView.setManaged(false);
                suggestionListView.setMouseTransparent(true);
            }
        });

        suggestionListView.setOnMouseClicked(event -> {
            String selected = suggestionListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                searchField.setText(selected);
                searchField.positionCaret(selected.length());
                suggestionListView.setVisible(false);
                suggestionListView.setManaged(false);
                suggestionListView.setMouseTransparent(true);
                performSearch();
            }
        });
    }

    private void setupThemeButton() {
        updateThemeButtonText();
        // Style the theme button

    }

    private void updateThemeButtonText() {
        themeButton.setText(isDarkMode ? "☀" : "\uD83C\uDF19");
    }


    private void applyTheme() {
        // Apply theme to main container and scene
        Platform.runLater(() -> {
            Scene scene = mainContainer.getScene();
            if (scene != null) {
                Parent root = scene.getRoot();
                if (isDarkMode) {
                    root.setStyle("-fx-background-color: " + DARK_BACKGROUND + ";");
                } else {
                    root.setStyle("-fx-background-color: " + LIGHT_BACKGROUND + ";");
                }
            }

            // Apply theme to main container
            applyMainContainerTheme();

            // Apply theme to controls
            applyControlsTheme();

            // Apply theme to result label
            applyResultLabelTheme();

            // Refresh movie cards
            displayMovies(filteredMovies);
        });
    }

    private void applyMainContainerTheme() {
        if (isDarkMode) {
            mainContainer.setStyle("-fx-background-color: " + DARK_BACKGROUND + ";");
        } else {
            mainContainer.setStyle("-fx-background-color: " + LIGHT_BACKGROUND + ";");
        }
    }

    private void applyControlsTheme() {
        String buttonStyle, textFieldStyle;

        if (isDarkMode) {
            buttonStyle =
                    "-fx-background-color: " + DARK_CARD_BACKGROUND + "; " +
                            "-fx-text-fill: " + DARK_TEXT + "; " +
                            "-fx-background-radius: 8px; " +
                            "-fx-border-color: " + DARK_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-padding: 8px 10px; " +
                            "-fx-font-weight: bold;";

            textFieldStyle =
                    "-fx-background-color: " + DARK_CARD_BACKGROUND + "; " +
                            "-fx-text-fill: " + DARK_TEXT + "; " +
                            "-fx-prompt-text-fill: " + DARK_SECONDARY_TEXT + "; " +
                            "-fx-background-radius: 8px; " +
                            "-fx-border-color: " + DARK_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-padding: 8px;";
        } else {
            buttonStyle =
                    "-fx-background-color: " + LIGHT_CARD_BACKGROUND + "; " +
                            "-fx-text-fill: " + LIGHT_TEXT + "; " +
                            "-fx-background-radius: 8px; " +
                            "-fx-border-color: " + LIGHT_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-padding: 8px 10px; " +
                            "-fx-font-weight: bold;";

            textFieldStyle =
                    "-fx-background-color: " + LIGHT_CARD_BACKGROUND + "; " +
                            "-fx-text-fill: " + LIGHT_TEXT + "; " +
                            "-fx-prompt-text-fill: " + LIGHT_SECONDARY_TEXT + "; " +
                            "-fx-background-radius: 8px; " +
                            "-fx-border-color: " + LIGHT_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-padding: 8px;";
        }

        // Apply styles to buttons
        searchButton.setStyle(buttonStyle);
        filterButton.setStyle(buttonStyle);
        watchLaterButton.setStyle(buttonStyle);

        // Apply style to search field
        searchField.setStyle(textFieldStyle);

        // Apply theme button style

    }

    private void applyResultLabelTheme() {
        if (isDarkMode) {
            result.setStyle(
                    "-fx-text-fill: " + DARK_TEXT + "; " +
                            "-fx-font-size: 18px; " +
                            "-fx-font-weight: bold;"
            );
        } else {
            result.setStyle(
                    "-fx-text-fill: " + LIGHT_TEXT + "; " +
                            "-fx-font-size: 18px; " +
                            "-fx-font-weight: bold;"
            );
        }
    }

    private void applySuggestionListTheme() {
        if (isDarkMode) {
            suggestionListView.setStyle(
                    "-fx-background-color: " + DARK_CARD_BACKGROUND + "; " +
                            "-fx-border-color: " + DARK_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-background-radius: 8px;"
            );
        } else {
            suggestionListView.setStyle(
                    "-fx-background-color: " + LIGHT_CARD_BACKGROUND + "; " +
                            "-fx-border-color: " + LIGHT_ACCENT + "; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-background-radius: 8px;"
            );
        }
    }

    @FXML
    private void onSearchClicked(ActionEvent event) {
        performSearch();
    }

    @FXML
    private void onSearchKeyPressed(javafx.scene.input.KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            performSearch();
        }
    }

    private void performSearch() {
        String searchText = searchField.getText().trim().toLowerCase();
        suggestionListView.setVisible(false);
        suggestionListView.setManaged(false);
        suggestionListView.setMouseTransparent(true);

        filteredMovies = allMovies.stream()
                .filter(movie -> searchText.isEmpty() || movie.title.toLowerCase().contains(searchText))
                .filter(movie -> selectedGenres.isEmpty() ||
                        dbManager.getGenresForMovie(movie.id).stream()
                                .anyMatch(selectedGenres::contains))
                .collect(Collectors.toList());

        isViewingWatchlist = false;
        result.setText(searchText.isEmpty() ? "Top Rated Movies" : "Search Results");
        displayMovies(filteredMovies);
    }

    private void displayMovies(List<DatabaseManager.Movie> movies) {
        moviesGrid.getChildren().clear();

        for (DatabaseManager.Movie movie : movies) {
            VBox card = createMovieCard(movie);
            moviesGrid.getChildren().add(card);
        }
    }

    private VBox createMovieCard(DatabaseManager.Movie movie) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(15));

        // Apply theme-specific card styling
        String cardStyle = getCardStyle(false);
        card.setStyle(cardStyle);

        ImageView poster = new ImageView();
        poster.setFitWidth(180);
        poster.setFitHeight(240);
        poster.setPreserveRatio(true);
        poster.setStyle("-fx-background-radius: 8px;");

        try {
            Image image;
            if (movie.posterUrl != null && !movie.posterUrl.isEmpty()) {
                image = new Image(movie.posterUrl, 180, 240, true, true);
            } else {
                image = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/placeholder.png")), 180, 240, true, true);
            }
            poster.setImage(image);
        } catch (Exception e) {
            Image placeholder = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/placeholder.png")), 180, 240, true, true);
            poster.setImage(placeholder);
            e.printStackTrace();
        }

        Label title = new Label(movie.title);
        title.setWrapText(true);
        title.setMaxWidth(180);
        title.setStyle(getTitleStyle());

        Label details = new Label(String.format("Year: %d • %s • ⭐ %.1f",
                movie.releaseYear,
                formatDuration(movie.durationMin),
                movie.imdbRating
        ));
        details.setWrapText(true);
        details.setMaxWidth(180);
        details.setStyle(getDetailsStyle());

        card.getChildren().addAll(poster, title, details);

        // Add hover effects
        card.setOnMouseClicked(e -> showMovieDetails(movie));
        card.setOnMouseEntered(e -> card.setStyle(getCardStyle(true)));
        card.setOnMouseExited(e -> card.setStyle(getCardStyle(false)));

        return card;
    }

    private String getCardStyle(boolean isHovered) {
        String backgroundColor = isHovered ?
                (isDarkMode ? DARK_CARD_HOVER : LIGHT_CARD_HOVER) :
                (isDarkMode ? DARK_CARD_BACKGROUND : LIGHT_CARD_BACKGROUND);

        String shadowIntensity = isHovered ? "0.4" : "0.2";
        String shadowBlur = isHovered ? "8" : "6";
        String shadowOffset = isHovered ? "3" : "2";

        return String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 12px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,%s), %s, 0, 0, %s); " +
                        "-fx-cursor: hand;",
                backgroundColor, shadowIntensity, shadowBlur, shadowOffset
        );
    }

    private String getTitleStyle() {
        return String.format(
                "-fx-font-weight: bold; " +
                        "-fx-font-size: 14px; " +
                        "-fx-text-fill: %s;",
                isDarkMode ? DARK_TEXT : LIGHT_TEXT
        );
    }

    private String getDetailsStyle() {
        return String.format(
                "-fx-font-size: 12px; " +
                        "-fx-text-fill: %s;",
                isDarkMode ? DARK_SECONDARY_TEXT : LIGHT_SECONDARY_TEXT
        );
    }

    private void showMovieDetails(DatabaseManager.Movie movie) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/application/movie_app/movie-details.fxml"));
            Parent root = loader.load();

            MovieDetailsController controller = loader.getController();
            controller.setMovie(movie);
            controller.setUserId(currentUserId);
            controller.setDbManager(dbManager);
            controller.setWatchlistUpdatedCallback(() -> {
                if (result.getText().equals("Watchlist")) {
                    viewWatchLater(null);
                }
            });
            controller.loadMovieDetails();

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.setTitle(movie.title);
            stage.show();

        } catch (IOException e) {
            showError("Error", "Could not load movie details: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onFilterClicked(ActionEvent event) {
        try {
            List<String> allGenres = dbManager.getAllGenres();
            if (allGenres.isEmpty()) {
                showAlert("Info", "No genres available");
                return;
            }

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Filter by Genre");

            // Apply theme to dialog
            DialogPane dialogPane = dialog.getDialogPane();
            if (isDarkMode) {
                dialogPane.setStyle("-fx-background-color: " + DARK_BACKGROUND + ";");
            } else {
                dialogPane.setStyle("-fx-background-color: " + LIGHT_BACKGROUND + ";");
            }

            VBox content = new VBox(10);
            content.setPadding(new Insets(10));

            for (String genre : allGenres) {
                CheckBox cb = new CheckBox(genre);
                cb.setSelected(selectedGenres.contains(genre));

                // Apply theme to checkbox
                if (isDarkMode) {
                    cb.setStyle("-fx-text-fill: " + DARK_TEXT + ";");
                } else {
                    cb.setStyle("-fx-text-fill: " + LIGHT_TEXT + ";");
                }

                cb.setOnAction(e -> {
                    if (cb.isSelected()) {
                        if (!selectedGenres.contains(genre))
                            selectedGenres.add(genre);
                    } else {
                        selectedGenres.remove(genre);
                    }
                });
                content.getChildren().add(cb);
            }

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            Optional<ButtonType> resultDialog = dialog.showAndWait();
            if (resultDialog.isPresent() && resultDialog.get() == ButtonType.OK) {
                performSearch();
            }
        } catch (Exception e) {
            showError("Filter Error", "Failed to open genre filter: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onThemeChanged(ActionEvent event) {
        isDarkMode = !isDarkMode;
        updateThemeButtonText();
        applyTheme();

        // Dark mode: ScrollPane black + white borders
        if (isDarkMode) {
            // ScrollPane background
            cardcontainer.setStyle(
                    "-fx-background: black;" +
                            "-fx-background-color: black;"
            );

            // ScrollPane viewport background
            Node viewport = cardcontainer.lookup(".viewport");
            if (viewport != null) {
                viewport.setStyle("-fx-background-color: black;");
            }

            // Movie cards border + background
            for (Node card : moviesGrid.getChildren()) {
                card.setStyle(
                        "-fx-border-color: white;" +
                                "-fx-border-width: 2;" +
                                "-fx-background-color: black;"
                );
            }

        } else { // Light mode: reset styles
            cardcontainer.setStyle("");
            Node viewport = cardcontainer.lookup(".viewport");
            if (viewport != null) {
                viewport.setStyle("");
            }
            for (Node card : moviesGrid.getChildren()) {
                card.setStyle("");
            }
        }

        // Add a subtle animation effect
        Platform.runLater(() -> {
            themeButton.setScaleX(0.9);
            themeButton.setScaleY(0.9);
            Timeline timeline = new Timeline(
                    new KeyFrame(Duration.millis(100), e -> {
                        themeButton.setScaleX(1.0);
                        themeButton.setScaleY(1.0);
                    })
            );
            timeline.play();
        });
    }


    @FXML
    private void viewWatchLater(ActionEvent event) {
        try {
            DatabaseManager.Movie[] watchlist = dbManager.getWatchlistMovies(currentUserId);

            if (watchlist == null || watchlist.length == 0) {
                showAlert("Watchlist", "Your watchlist is empty");
                isViewingWatchlist = false;
                result.setText("Top Rated Movies");
                loadMoviesFromDB();
                return;
            }

            isViewingWatchlist = true;
            result.setText("Watchlist");
            filteredMovies = new ArrayList<>(List.of(watchlist));
            displayMovies(filteredMovies);

        } catch (Exception e) {
            showError("Error", "Failed to load watchlist: " + e.getMessage());
            isViewingWatchlist = false;
            result.setText("Top Rated Movies");
            loadMoviesFromDB();
        }
    }

    private String formatDuration(int totalMinutes) {
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        } else {
            return minutes + "m";
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Apply theme to alert
        DialogPane dialogPane = alert.getDialogPane();
        if (isDarkMode) {
            dialogPane.setStyle("-fx-background-color: " + DARK_BACKGROUND + "; -fx-text-fill: " + DARK_TEXT + ";");
        } else {
            dialogPane.setStyle("-fx-background-color: " + LIGHT_BACKGROUND + "; -fx-text-fill: " + LIGHT_TEXT + ";");
        }

        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Apply theme to error alert
        DialogPane dialogPane = alert.getDialogPane();
        if (isDarkMode) {
            dialogPane.setStyle("-fx-background-color: " + DARK_BACKGROUND + "; -fx-text-fill: " + DARK_TEXT + ";");
        } else {
            dialogPane.setStyle("-fx-background-color: " + LIGHT_BACKGROUND + "; -fx-text-fill: " + LIGHT_TEXT + ";");
        }

        alert.showAndWait();
    }
}