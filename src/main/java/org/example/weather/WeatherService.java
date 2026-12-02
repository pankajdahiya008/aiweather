package org.example.weather;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class WeatherService {
    private static final String GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search?name=%s&count=1&language=en&format=json";
    private static final String FORECAST_URL = "https://api.open-meteo.com/v1/forecast?latitude=%s&longitude=%s&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation_probability,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=auto&forecast_days=7";

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper objectMapper;

    public WeatherService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> getForecast(String city) {
        try {
            JsonNode location = getJson(GEOCODING_URL.formatted(URLEncoder.encode(city, StandardCharsets.UTF_8)));
            JsonNode results = location.path("results");
            if (!results.isArray() || results.isEmpty()) {
                throw new WeatherException("We couldn't find that place. Try a city and country, like Lisbon, Portugal.");
            }

            JsonNode place = results.get(0);
            String forecastUrl = FORECAST_URL.formatted(place.path("latitude").asDouble(), place.path("longitude").asDouble());
            JsonNode forecast = getJson(forecastUrl);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("location", Map.of(
                    "name", place.path("name").asText(),
                    "country", place.path("country").asText(),
                    "latitude", place.path("latitude").asDouble(),
                    "longitude", place.path("longitude").asDouble()
            ));
            response.put("timezone", forecast.path("timezone").asText());
            response.put("current", forecast.path("current"));
            response.put("daily", forecast.path("daily"));
            response.put("hourly", forecast.path("hourly"));
            return response;
        } catch (WeatherException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new WeatherException("The weather provider request was interrupted. Please try again.");
        } catch (IOException | RuntimeException exception) {
            throw new WeatherException("The weather service is unavailable right now. Please try again shortly.");
        }
    }

    private JsonNode getJson(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new WeatherException("The weather provider returned an error.");
        }
        return objectMapper.readTree(response.body());
    }

    public static class WeatherException extends RuntimeException {
        public WeatherException(String message) {
            super(message);
        }
    }
}
