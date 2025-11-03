package application.movie_app;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/movie_browser";
    private static final String USER = "root";
    private static final String PASSWORD = "1234";
    private Connection connection;

    public DatabaseManager() {
        try {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to connect to database", e);
        }
    }

    public boolean testConnection() {
        try {
            return getConnection().isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to reconnect to database", e);
            }
        }
        return connection;
    }

    public void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to close database connection", e);
            }
        }
    }

    public Movie[] getMovies() {
        String sql = "SELECT * FROM movies ORDER BY imdb_rating DESC LIMIT 20";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            List<Movie> movies = new ArrayList<>();
            while (rs.next()) {
                movies.add(new Movie(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("poster_url"),
                        rs.getInt("duration_min"),
                        rs.getDouble("imdb_rating"),
                        rs.getString("plot_summary"),
                        rs.getInt("release_year")
                ));
            }
            return movies.toArray(new Movie[0]);
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return new Movie[0];
        }
    }

    // Added getAllMovies method for search functionality
    public List<Movie> getAllMovies() throws SQLException {
        List<Movie> movies = new ArrayList<>();
        String query = "SELECT * FROM movies ORDER BY imdb_rating DESC";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                movies.add(new Movie(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("poster_url"),
                        rs.getInt("duration_min"),
                        rs.getDouble("imdb_rating"),
                        rs.getString("plot_summary"),
                        rs.getInt("release_year")
                ));
            }
        }

        return movies;
    }

    public List<String> getAllGenres() {
        String sql = "SELECT name FROM genres ORDER BY name";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            List<String> genres = new ArrayList<>();
            while (rs.next()) {
                genres.add(rs.getString("name"));
            }
            return genres;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load genres", e);
        }
    }

    public List<String> getGenresForMovie(int movieId) {
        String sql = "SELECT g.name FROM genres g " +
                "JOIN movie_genres mg ON g.id = mg.genre_id " +
                "WHERE mg.movie_id = ?";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, movieId);
            ResultSet rs = stmt.executeQuery();

            List<String> genres = new ArrayList<>();
            while (rs.next()) {
                genres.add(rs.getString("name"));
            }
            return genres;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load genres for movie", e);
        }
    }

    public boolean addToWatchlist(String userId, int movieId) {
        String sql = "INSERT INTO watchlist (user_id, movie_id) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE movie_id = movie_id";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, userId);
            stmt.setInt(2, movieId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add to watchlist", e);
        }
    }

    public boolean removeFromWatchlist(String userId, int movieId) {
        String sql = "DELETE FROM watchlist WHERE user_id = ? AND movie_id = ?";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, userId);
            stmt.setInt(2, movieId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to remove from watchlist", e);
        }
    }

    public boolean isInWatchlist(String userId, int movieId) throws SQLException {
        String query = "SELECT COUNT(*) FROM watchlist WHERE user_id = ? AND movie_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, userId);
            stmt.setInt(2, movieId);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        }

        return false;
    }

    public Movie[] getWatchlistMovies(String userId) {
        String sql = "SELECT m.id, m.title, m.poster_url, m.duration_min, " +
                "m.imdb_rating, m.plot_summary, m.release_year " +
                "FROM movies m JOIN watchlist w ON m.id = w.movie_id " +
                "WHERE w.user_id = ?";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            List<Movie> movies = new ArrayList<>();
            while (rs.next()) {
                movies.add(new Movie(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("poster_url"),
                        rs.getInt("duration_min"),
                        rs.getDouble("imdb_rating"),
                        rs.getString("plot_summary"),
                        rs.getInt("release_year")
                ));
            }
            return movies.toArray(new Movie[0]);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load watchlist movies", e);
        }
    }

    public String[] getWatchlistTitles(String userId) {
        String sql = "SELECT m.title FROM movies m " +
                "JOIN watchlist w ON m.id = w.movie_id " +
                "WHERE w.user_id = ?";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            List<String> titles = new ArrayList<>();
            while (rs.next()) {
                titles.add(rs.getString("title"));
            }
            return titles.toArray(new String[0]);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load watchlist", e);
        }
    }

    // Cast-related methods
    public List<CastMember> getCastForMovie(int movieId) throws SQLException {
        List<CastMember> castMembers = new ArrayList<>();

        String query = """
            SELECT cm.id, cm.name, cm.role 
            FROM cast_members cm
            JOIN movie_cast mc ON cm.id = mc.cast_id
            WHERE mc.movie_id = ?
            ORDER BY cm.name
        """;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setInt(1, movieId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                castMembers.add(new CastMember(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("role")
                ));
            }
        }

        return castMembers;
    }

    // Inner Classes
    public static class Movie {
        public final int id;
        public final String title;
        public final String posterUrl;
        public final String plotSummary;
        public final int durationMin;
        public final int releaseYear;
        public final double imdbRating;


        public Movie(int id, String title, String posterUrl, int durationMin,
                     double imdbRating, String plotSummary, int releaseYear) {
            this.id = id;
            this.title = title;
            this.posterUrl = posterUrl;
            this.durationMin = durationMin;
            this.imdbRating = imdbRating;
            this.plotSummary = plotSummary;
            this.releaseYear = releaseYear;
        }
    }

    public static class CastMember {
        public int id;
        public String name;
        public String role;

        public CastMember(int id, String name, String role) {
            this.id = id;
            this.name = name;
            this.role = role;
        }
    }
    // Add these classes to DatabaseManager if not already present
    public static class Genre {
        public int id;
        public String name;

        public Genre(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }



    // Add these methods to DatabaseManager
    public List<Genre> getMovieGenres(int movieId) throws SQLException {
        List<Genre> genres = new ArrayList<>();
        String query = """
    SELECT g.id, g.name 
    FROM genres g 
    JOIN movie_genres mg ON g.id = mg.genre_id 
    WHERE mg.movie_id = ?
    ORDER BY g.name
    """;

        try (PreparedStatement stmt = getConnection().prepareStatement(query)) {
            stmt.setInt(1, movieId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                genres.add(new Genre(rs.getInt("id"), rs.getString("name")));
            }
        }
        return genres;
    }

    public List<CastMember> getMovieCast(int movieId) throws SQLException {
        List<CastMember> cast = new ArrayList<>();
        String query = """
    SELECT c.id, c.name, c.role 
    FROM cast_members c 
    JOIN movie_cast mc ON c.id = mc.cast_id 
    WHERE mc.movie_id = ?
    ORDER BY c.name
    """;

        try (PreparedStatement stmt = getConnection().prepareStatement(query)) {
            stmt.setInt(1, movieId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                cast.add(new CastMember(rs.getInt("id"), rs.getString("name"), rs.getString("role")));
            }
        }
        return cast;
    }
}