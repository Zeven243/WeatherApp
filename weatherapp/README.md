# Weather Information App

## Description
This is a Java-based desktop application that provides real-time weather updates using WeatherAPI.com. It features a graphical user interface built with JavaFX, allowing users to search for locations, view current weather, hourly forecasts for today, air conditions (including humidity), and a 7-day forecast. Units can be toggled between Celsius/kmh and Fahrenheit/mph. Error handling is included for invalid inputs and network issues.

The app fulfills the assignment requirements for API integration, GUI design, weather display (temp, humidity, wind, conditions), icons, forecast, unit conversion, and error handling. Skipped: History tracking and dynamic backgrounds.

## Prerequisites
- Java 11 or higher (JDK)
- Maven 3.6+ (for building and running)

## Installation
1. Clone or download the project.
2. Navigate to the project root (where `pom.xml` is).
3. Run `mvn clean install` to build and download dependencies (JavaFX, Gson).

## Usage
1. Run the app with `mvn clean javafx:run`.
2. In the search field, type a city name (e.g., "Cape")—suggestions will pop up after 3 characters.
3. Select a suggestion to fetch weather.
4. View sections:
   - Current: Temp, condition, icon, rain chance.
   - Today's Forecast: Hourly cards (clickable to update current view).
   - Air Conditions: Feels like, wind, humidity, rain chance, UV.
   - 7-Day Forecast: Daily summaries with icons.
5. Toggle units with the button next to search (updates all temps/wind).
6. Errors (e.g., invalid city) show alerts.

## Implementation Details
- **API**: WeatherAPI.com (key hardcoded in MainController.java—replace with your own for production). Uses `/search.json` for suggestions, `/forecast.json` for data (current + 7 days).
- **GUI**: JavaFX with FXML (MainScene.fxml) for layout. Controller handles events, API calls, JSON parsing (Gson).
- **Features**:
  - Auto-suggestions: TextProperty listener triggers API call.
  - Data Display: Parsed JSON populates labels, ImageViews for icons.
  - Units: ToggleButton switches boolean flag, updates via conversion methods (no recreation of UI).
  - Forecasts: Hourly (every 3 hours, clickable), daily (7 days).
  - Errors: Alerts for no suggestions, API failures, network issues.
  - Responsiveness: ScrollPanes for overflow; elements anchored/bound for resizing.
  - Animations: Fade-in for cards.
- **Dependencies**: JavaFX 13 (controls, fxml), Gson 2.10.1 (JSON).
- **Modularity**: module-info.java declares requirements for JavaFX, HttpClient, Gson.
- **Build**: Maven with javafx-maven-plugin for running.

## Known Issues
- Hourly forecast approximates every 3 hours (API provides all 24).
- Rain chance is approximated from precip_mm (API doesn't provide direct % for current).

For questions, see assignment report (Word doc).