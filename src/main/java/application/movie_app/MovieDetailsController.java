package application.movie_app;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class MovieDetailsController {

    private DatabaseManager.Movie movie;
    private String userId;
    private DatabaseManager dbManager;
    private Runnable onWatchlistUpdated; // callback to refresh MovieController if needed
    private boolean watchlistModified = false;

    @FXML private Label titleLabel;
    @FXML private Label yearLabel;
    @FXML private Label durationLabel;
    @FXML private Label ratingLabel;
    @FXML private TextArea plotTextArea;
    @FXML private ImageView posterImage;
    @FXML private Button watchLaterButton;
    @FXML private FlowPane genreContainer;
    @FXML private VBox castContainer;

    public void setMovie(DatabaseManager.Movie movie) {
        this.movie = movie;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setDbManager(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void setWatchlistUpdatedCallback(Runnable callback) {
        this.onWatchlistUpdated = callback;
    }

    @FXML
    public void initialize() {
        // Will be called by FXMLLoader, but setters must be called first
        // So load data separately
    }

    public void loadMovieDetails() {
        if (movie == null || dbManager == null || userId == null) {
            showAlert("Error", "Movie or DB not initialized properly.");
            return;
        }

        // Load basic movie information
        titleLabel.setText(movie.title);
        yearLabel.setText("Release year : " + movie.releaseYear);
        durationLabel.setText("Duration : " + formatDuration(movie.durationMin));
        ratingLabel.setText("IMDB rating : " + String.format("%.1f", movie.imdbRating) + "/10");
        plotTextArea.setText(movie.plotSummary);

        // Load poster
        try {
            Image image;
            if (movie.posterUrl != null && !movie.posterUrl.isEmpty()) {
                image = new Image(movie.posterUrl, 200, 300, true, true);
            } else {
                image = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/placeholder.png")));
            }
            posterImage.setImage(image);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Load genres and cast from database
        try {
            loadGenres();
            loadCast();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Database Error", "Failed to load movie genres and cast.");
        }

        // Check watchlist status and set up button
        try {
            boolean isInWatchlist = dbManager.isInWatchlist(userId, movie.id);
            updateWatchlistButton(isInWatchlist);
        } catch (Exception e) {
            e.printStackTrace();
        }

        watchLaterButton.setOnAction(e -> handleWatchlistToggle());
    }

    private void loadGenres() throws SQLException {
        genreContainer.getChildren().clear();
        genreContainer.setHgap(8);
        genreContainer.setVgap(6);

        List<DatabaseManager.Genre> genres = dbManager.getMovieGenres(movie.id);

        if (genres != null && !genres.isEmpty()) {
            for (DatabaseManager.Genre genre : genres) {
                Label genreLabel = new Label(genre.name);
                genreLabel.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #2196f3, #1976d2); " +
                                "-fx-text-fill: white; " +
                                "-fx-padding: 6px 12px; " +
                                "-fx-background-radius: 20px; " +
                                "-fx-font-size: 11px; " +
                                "-fx-font-weight: bold; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 2, 0, 0, 1); " +
                                "-fx-cursor: hand;"
                );
                genreContainer.getChildren().add(genreLabel);
            }
        } else {
            Label noGenre = new Label("No genres available");
            noGenre.setStyle(
                    "-fx-text-fill: #999999; " +
                            "-fx-font-style: italic; " +
                            "-fx-font-size: 12px;"
            );
            genreContainer.getChildren().add(noGenre);
        }
    }

    private void loadCast() throws SQLException {
        castContainer.getChildren().clear();
        castContainer.setSpacing(8);

        List<DatabaseManager.CastMember> castMembers = dbManager.getMovieCast(movie.id);

        if (castMembers != null && !castMembers.isEmpty()) {
            // Limit to first 8 cast members for better UI
            int maxCast = Math.min(castMembers.size(), 8);

            for (int i = 0; i < maxCast; i++) {
                DatabaseManager.CastMember castMember = castMembers.get(i);

                // Create a horizontal container for each cast member
                javafx.scene.layout.HBox castItemContainer = new javafx.scene.layout.HBox();
                castItemContainer.setSpacing(5);
                castItemContainer.setStyle(
                        "-fx-padding: 4px 0px;"
                );

                // Actor name
                Label actorName = new Label(castMember.name);
                actorName.setStyle(
                        "-fx-font-size: 14px; " +
                                "-fx-font-weight: bold; " +
                                "-fx-text-fill: #333333;"
                );

                // "as" text
                Label asLabel = new Label("as");
                asLabel.setStyle(
                        "-fx-font-size: 14px; " +
                                "-fx-text-fill: #888888; " +
                                "-fx-font-style: italic;"
                );

                // Role
                Label actorRole = new Label(castMember.role);
                actorRole.setStyle(
                        "-fx-font-size: 14px; " +
                                "-fx-text-fill: #888888; " +
                                "-fx-font-style: italic;"
                );

                castItemContainer.getChildren().addAll(actorName, asLabel, actorRole);
                castContainer.getChildren().add(castItemContainer);
            }

            // Add "and more..." if there are more cast members
            if (castMembers.size() > 8) {
                Label moreLabel = new Label("+ " + (castMembers.size() - 8) + " more cast members");
                moreLabel.setStyle(
                        "-fx-font-size: 12px; " +
                                "-fx-text-fill: #2196f3; " +
                                "-fx-font-weight: bold; " +
                                "-fx-padding: 8px 0px; " +
                                "-fx-cursor: hand;"
                );
                castContainer.getChildren().add(moreLabel);
            }
        } else {
            Label noCast = new Label("Cast information not available");
            noCast.setStyle(
                    "-fx-text-fill: #999999; " +
                            "-fx-font-style: italic; " +
                            "-fx-font-size: 12px;"
            );
            castContainer.getChildren().add(noCast);
        }
    }

    private void handleWatchlistToggle() {
        try {
            boolean isInWatchlist = dbManager.isInWatchlist(userId, movie.id);

            if (isInWatchlist) {
                dbManager.removeFromWatchlist(userId, movie.id);
            } else {
                dbManager.addToWatchlist(userId, movie.id);
            }

            updateWatchlistButton(!isInWatchlist);
            watchlistModified = true; // 🔸 Mark modified

            if (onWatchlistUpdated != null) {
                onWatchlistUpdated.run();
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert("Error", "Failed to update watchlist.");
        }
    }

    private void updateWatchlistButton(boolean isInWatchlist) {
        if (isInWatchlist) {
            watchLaterButton.setText("– Remove from Watchlist");
            watchLaterButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        } else {
            watchLaterButton.setText("+ Add to Watchlist");
            watchLaterButton.setStyle("-fx-background-color: #2196f3; -fx-text-fill: white;");
        }
    }

    private String formatDuration(int totalMinutes) {
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        if (hours > 0) {
            return hours + "hrs " + minutes + " min";
        } else {
            return minutes + " min";
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public boolean wasWatchlistModified() {
        return watchlistModified; // 🔸 Return the flag
    }
}