package org.example.weather;

import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/weather")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:4173"})
public class WeatherController {
    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping
    public Map<String, Object> forecast(@RequestParam @NotBlank String city) {
        String normalizedCity = city.trim();
        if (normalizedCity.length() < 2 || normalizedCity.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a city name between 2 and 80 characters.");
        }
        return weatherService.getForecast(normalizedCity);
    }

    @ExceptionHandler(WeatherService.WeatherException.class)
    public Map<String, String> handleWeatherException(WeatherService.WeatherException exception) {
        return Map.of("message", exception.getMessage());
    }
}
