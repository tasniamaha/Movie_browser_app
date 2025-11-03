package application.movie_app;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.io.IOException;

public class WatchlistController {
    @FXML
    private FlowPane watchlistContainer;

    private String userId;

    public void setUserId(String userId) {
        this.userId = userId;
        loadWatchlist();
    }

    private void loadWatchlist() {
        watchlistContainer.getChildren().clear();

        DatabaseManager dbManager = new DatabaseManager();
        DatabaseManager.Movie[] movies = dbManager.getWatchlistMovies(userId);

        for (DatabaseManager.Movie movie : movies) {
            VBox card = createWatchlistCard(movie);
            watchlistContainer.getChildren().add(card);
        }
    }

    private VBox createWatchlistCard(DatabaseManager.Movie movie) {
        VBox card = new VBox();
        card.getStyleClass().add("movie-card");
        card.setPadding(new Insets(10));
        card.setSpacing(8);
        card.setPrefWidth(160);

        // Movie poster
        ImageView poster = new ImageView(new Image(movie.posterUrl, 150, 225, true, true));
        poster.getStyleClass().add("movie-poster");

        // Movie title
        Label titleLabel = new Label(movie.title);
        titleLabel.getStyleClass().add("movie-title");
        titleLabel.setWrapText(true);
        titleLabel.setMaxWidth(150);
        titleLabel.setFont(Font.font("Serif", FontWeight.BOLD, 14));

        // Remove button with red background
        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().add("remove-button");
        removeButton.setStyle("-fx-background-color: #e53935; -fx-text-fill: white; -fx-background-radius: 5px;");
        removeButton.setOnAction(e -> {
            DatabaseManager dbManager = new DatabaseManager();
            if (dbManager.removeFromWatchlist(userId, movie.id)) {
                loadWatchlist();
            }
        });

        card.getChildren().addAll(poster, titleLabel, removeButton);

        // Open movie details on card click (excluding remove button click)
        card.setOnMouseClicked(e -> {
            // Avoid triggering when clicking remove button
            if (e.getTarget() != removeButton) {
                openMovieDetails(movie);
            }
        });

        return card;
    }

    private void openMovieDetails(DatabaseManager.Movie movie) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("MovieDetails.fxml"));
            Parent root = loader.load();

            MovieDetailsController controller = loader.getController();
            controller.setUserId(userId);
            controller.setMovie(movie);

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.setTitle(movie.title);
            stage.show();

            // Refresh watchlist if modified in details window
            stage.setOnHidden(e -> {
                if (controller.wasWatchlistModified()) {
                    loadWatchlist();
                }
            });

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
