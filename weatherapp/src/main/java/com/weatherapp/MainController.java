package com.weatherapp;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.ListView;
import javafx.stage.Popup;
import javafx.geometry.Bounds;
import javafx.scene.input.MouseEvent;
import javafx.animation.FadeTransition;
import javafx.util.Duration;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.io.IOException;
import java.util.List;
import java.util.ArrayList;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;

public class MainController {

    @FXML
    private TextField InputFieldAreaText;

    @FXML
    private ProgressIndicator progressIndicator;

    @FXML
    private Label cityLabel;

    @FXML
    private Label chanceOfRainLabel;

    @FXML
    private Label currentTempLabel;

    @FXML
    private ImageView currentIcon;

    @FXML
    private HBox hourlyForecastPane;

    @FXML
    private GridPane airConditionsGrid;

    @FXML
    private VBox forecastPane;

    @FXML
    private ToggleButton unitToggle;

    private boolean isCelsius = true;  // Default to Celsius/kmh

    private final String API_KEY = "04aed67997754c56bd322608253110";
    private final String API_SEARCH_URL = "http://api.weatherapi.com/v1/search.json";
    private final String API_FORECAST_URL = "http://api.weatherapi.com/v1/forecast.json";
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    private Popup suggestionPopup;
    private ListView<String> suggestionListView;

    private JsonObject weatherData;  // Store full API response for unit conversion

    private List<VBox> hourlyCards = new ArrayList<>();  // Track hourly cards for updates
    private List<VBox> forecastCards = new ArrayList<>();  // Track forecast cards for updates

    @FXML
    public void initialize() {
        suggestionListView = new ListView<>();
        suggestionListView.setPrefHeight(150);
        suggestionPopup = new Popup();
        suggestionPopup.getContent().add(suggestionListView);
        suggestionPopup.setAutoHide(true);
        suggestionListView.setOnMouseClicked(this::handleSuggestionSelection);

        InputFieldAreaText.textProperty().addListener(new ChangeListener<String>() {
            @Override
            public void changed(ObservableValue<? extends String> observable, String oldValue, String newValue) {
                if (newValue.length() >= 3) {
                    fetchSuggestions(newValue);
                } else {
                    hideSuggestions();
                }
            }
        });

        // Hide progress by default
        progressIndicator.setVisible(false);
    }

    @FXML
    private void toggleUnits() {
        isCelsius = !isCelsius;
        unitToggle.setText(isCelsius ? "°C / km/h" : "°F / mph");
        if (weatherData != null) {
            updateUnits();  // Update existing displays without recreating cards
        }
    }

    private void fetchSuggestions(String query) {
        try {
            String url = API_SEARCH_URL + "?key=" + API_KEY + "&q=" + query.replace(" ", "%20");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonArray locations = gson.fromJson(response.body(), JsonArray.class);
                List<String> suggestions = new ArrayList<>();

                for (JsonElement loc : locations) {
                    JsonObject obj = loc.getAsJsonObject();
                    String name = obj.get("name").getAsString();
                    String region = obj.get("region").getAsString();
                    String country = obj.get("country").getAsString();
                    suggestions.add(name + ", " + region + ", " + country);
                }

                if (!suggestions.isEmpty()) {
                    suggestionListView.getItems().setAll(suggestions);
                    showSuggestions();
                } else {
                    hideSuggestions();
                    showAlert("No locations found for \"" + query + "\".");
                }
            } else {
                System.err.println("API error: " + response.statusCode());
                hideSuggestions();
                showAlert("Error fetching suggestions. Please try again.");
            }
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            hideSuggestions();
            showAlert("Network error. Please check your connection.");
        }
    }

    private void showSuggestions() {
        if (!suggestionPopup.isShowing()) {
            Bounds bounds = InputFieldAreaText.localToScreen(InputFieldAreaText.getBoundsInLocal());
            suggestionPopup.show(InputFieldAreaText, bounds.getMinX(), bounds.getMinY() + InputFieldAreaText.getHeight());
        }
    }

    private void hideSuggestions() {
        if (suggestionPopup.isShowing()) {
            suggestionPopup.hide();
        }
        suggestionListView.getItems().clear();
    }

    private void handleSuggestionSelection(MouseEvent event) {
        String selected = suggestionListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            String city = selected.split(",")[0].trim();
            InputFieldAreaText.setText(city);
            hideSuggestions();
            fetchWeather(city);
        }
    }

    private void fetchWeather(String location) {
        progressIndicator.setVisible(true);
        hourlyForecastPane.getChildren().clear();
        airConditionsGrid.getChildren().clear();
        forecastPane.getChildren().clear();
        hourlyCards.clear();
        forecastCards.clear();

        try {
            String url = API_FORECAST_URL + "?key=" + API_KEY + "&q=" + location.replace(" ", "%20") + "&days=7";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                weatherData = gson.fromJson(response.body(), JsonObject.class);
                refreshDisplay();
            } else {
                System.err.println("API error: " + response.statusCode());
                showAlert("Error fetching weather for \"" + location + "\". Please try a different location.");
            }
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            showAlert("Network error. Please check your connection.");
        } finally {
            progressIndicator.setVisible(false);
        }
    }

    private void refreshDisplay() {
        JsonObject locationObj = weatherData.getAsJsonObject("location");
        JsonObject current = weatherData.getAsJsonObject("current");
        JsonObject forecast = weatherData.getAsJsonObject("forecast");
        JsonArray forecastDays = forecast.getAsJsonArray("forecastday");

        // Update city label
        cityLabel.setText(locationObj.get("name").getAsString());

        // Current weather
        updateCurrentWeather(current);

        // Air conditions
        updateAirConditions(current);

        // Hourly forecast (for today, first forecastday)
        JsonArray hours = forecastDays.get(0).getAsJsonObject().getAsJsonArray("hour");
        for (int i = 0; i < hours.size(); i += 3) {  // Every 3 hours for simplicity
            JsonObject hour = hours.get(i).getAsJsonObject();
            String time = hour.get("time").getAsString().split(" ")[1];  // HH:MM
            double hourTemp = hour.get("temp_c").getAsDouble();
            String hourIcon = "https:" + hour.getAsJsonObject("condition").get("icon").getAsString();
            VBox hourCard = createHourlyCard(time, convertTemp(hourTemp) + (isCelsius ? "°C" : "°F"), hourIcon, hour);
            hourlyForecastPane.getChildren().add(hourCard);
            hourlyCards.add(hourCard);
        }

        // 7-day forecast
        for (int i = 0; i < forecastDays.size(); i++) {
            JsonObject day = forecastDays.get(i).getAsJsonObject();
            String date = day.get("date").getAsString();
            JsonObject dayData = day.getAsJsonObject("day");
            double maxTemp = dayData.get("maxtemp_c").getAsDouble();
            double minTemp = dayData.get("mintemp_c").getAsDouble();
            String dayCondition = dayData.getAsJsonObject("condition").get("text").getAsString();
            String dayIcon = "https:" + dayData.getAsJsonObject("condition").get("icon").getAsString();
            VBox dayCard = createForecastCard(date, convertTemp(maxTemp) + "/" + convertTemp(minTemp), dayCondition, dayIcon);
            forecastPane.getChildren().add(dayCard);
            forecastCards.add(dayCard);
        }
    }

    private void updateUnits() {
        if (weatherData == null) return;

        JsonObject current = weatherData.getAsJsonObject("current");

        // Update current and air conditions
        updateCurrentWeather(current);
        updateAirConditions(current);

        // Update hourly cards
        JsonArray forecastDays = weatherData.getAsJsonObject("forecast").getAsJsonArray("forecastday");
        JsonArray hours = forecastDays.get(0).getAsJsonObject().getAsJsonArray("hour");
        int cardIndex = 0;
        for (int i = 0; i < hours.size(); i += 3) {
            if (cardIndex >= hourlyCards.size()) break;
            JsonObject hour = hours.get(i).getAsJsonObject();
            double hourTemp = hour.get("temp_c").getAsDouble();
            VBox card = hourlyCards.get(cardIndex);
            Label tempLabel = (Label) card.getChildren().get(2);  // Third child is temp label
            tempLabel.setText(convertTemp(hourTemp) + (isCelsius ? "°C" : "°F"));
            cardIndex++;
        }

        // Update forecast cards
        cardIndex = 0;
        for (JsonElement dayElem : forecastDays) {
            if (cardIndex >= forecastCards.size()) break;
            JsonObject day = dayElem.getAsJsonObject();
            JsonObject dayData = day.getAsJsonObject("day");
            double maxTemp = dayData.get("maxtemp_c").getAsDouble();
            double minTemp = dayData.get("mintemp_c").getAsDouble();
            VBox card = forecastCards.get(cardIndex);
            Label tempLabel = (Label) card.getChildren().get(2);  // Third child is temp label
            tempLabel.setText(convertTemp(maxTemp) + "/" + convertTemp(minTemp));
            cardIndex++;
        }
    }

    private double convertTemp(double celsius) {
        return isCelsius ? celsius : (celsius * 9 / 5) + 32;
    }

    private double convertWind(double kmh) {
        return isCelsius ? kmh : kmh * 0.621371;  // km/h to mph if Fahrenheit
    }

    private void updateCurrentWeather(JsonObject data) {
        double tempC = data.get("temp_c").getAsDouble();
        String condition = data.getAsJsonObject("condition").get("text").getAsString();
        String iconUrl = "https:" + data.getAsJsonObject("condition").get("icon").getAsString();
        int precipMm = data.get("precip_mm").getAsInt();  // Chance of rain approx

        currentTempLabel.setText(convertTemp(tempC) + (isCelsius ? "°" : "°F"));
        currentIcon.setImage(new Image(iconUrl));
        chanceOfRainLabel.setText("Chance of rain: " + precipMm + "%");
    }

    private void updateAirConditions(JsonObject data) {
        double windKph = data.get("wind_kph").getAsDouble();
        double feelslikeC = data.get("feelslike_c").getAsDouble();
        double uv = data.get("uv").getAsDouble();
        int precipMm = data.get("precip_mm").getAsInt();
        int humidity = data.get("humidity").getAsInt();  // Added humidity

        airConditionsGrid.getChildren().clear();
        addAirCondition("Real Feel", convertTemp(feelslikeC) + (isCelsius ? "°" : "°F"));
        addAirCondition("Wind", convertWind(windKph) + (isCelsius ? " km/h" : " mph"));
        addAirCondition("Humidity", humidity + "%");  // Added
        addAirCondition("Chance of rain", precipMm + "%");
        addAirCondition("UV Index", uv + "");
    }

    private void addAirCondition(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("air-title");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("air-value");
        int row = airConditionsGrid.getChildren().size() / 2;
        airConditionsGrid.add(titleLabel, 0, row);
        airConditionsGrid.add(valueLabel, 1, row);
    }

    private VBox createHourlyCard(String time, String temp, String iconUrl, JsonObject hourData) {
        VBox card = new VBox(5);
        card.getStyleClass().add("hourly-card");
        Label timeLabel = new Label(time);
        ImageView icon = new ImageView(new Image(iconUrl));
        icon.setFitWidth(50);
        icon.setFitHeight(50);
        Label tempLabel = new Label(temp);
        card.getChildren().addAll(timeLabel, icon, tempLabel);

        // Make clickable to update current weather
        card.setOnMouseClicked(event -> {
            updateCurrentWeather(hourData);
            updateAirConditions(hourData);
        });

        animateCard(card);
        return card;
    }

    private VBox createForecastCard(String date, String temp, String condition, String iconUrl) {
        VBox card = new VBox(5);
        card.getStyleClass().add("forecast-card");
        Label dateLabel = new Label(date);
        ImageView icon = new ImageView(new Image(iconUrl));
        icon.setFitWidth(50);
        icon.setFitHeight(50);
        Label tempLabel = new Label(temp);
        Label conditionLabel = new Label(condition);
        card.getChildren().addAll(dateLabel, icon, tempLabel, conditionLabel);
        animateCard(card);
        return card;
    }

    private void animateCard(VBox card) {
        FadeTransition fade = new FadeTransition(Duration.millis(500), card);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setContentText(message);
        alert.showAndWait();
    }
}