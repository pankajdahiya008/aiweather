package org.example.weather;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherControllerTest {

    @Mock
    private WeatherService weatherService;

    /** Trims surrounding whitespace before delegating a valid city and returns the provider response. */
    @Test
    void shouldTrimCityBeforeRequestingForecast() {
        Map<String, Object> forecast = Map.of("timezone", "Europe/Lisbon");
        when(weatherService.getForecast("Lisbon")).thenReturn(forecast);
        WeatherController controller = new WeatherController(weatherService);

        Map<String, Object> result = controller.forecast("  Lisbon  ");

        assertEquals(forecast, result);
        verify(weatherService).getForecast("Lisbon");
    }

    /** Rejects a trimmed city shorter than two characters with a client-error response. */
    @Test
    void shouldRejectCityShorterThanTwoCharacters() {
        WeatherController controller = new WeatherController(weatherService);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.forecast(" A "));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Enter a city name between 2 and 80 characters.", exception.getReason());
        verify(weatherService, never()).getForecast(org.mockito.ArgumentMatchers.anyString());
    }

    /** Rejects an all-whitespace city after trimming it to an empty value. */
    @Test
    void shouldRejectBlankCity() {
        WeatherController controller = new WeatherController(weatherService);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.forecast("   "));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(weatherService, never()).getForecast(org.mockito.ArgumentMatchers.anyString());
    }

    /** Accepts the minimum two-character city boundary and delegates it unchanged. */
    @Test
    void shouldAcceptCityWithExactlyTwoCharacters() {
        Map<String, Object> forecast = Map.of("location", "OK");
        when(weatherService.getForecast("OK")).thenReturn(forecast);
        WeatherController controller = new WeatherController(weatherService);

        assertEquals(forecast, controller.forecast("OK"));
        verify(weatherService).getForecast("OK");
    }

    /** Accepts the maximum 80-character city boundary and delegates the complete value. */
    @Test
    void shouldAcceptCityWithExactlyEightyCharacters() {
        String city = "A".repeat(80);
        when(weatherService.getForecast(city)).thenReturn(Map.of("location", city));
        WeatherController controller = new WeatherController(weatherService);

        assertEquals(city, controller.forecast(city).get("location"));
        verify(weatherService).getForecast(city);
    }

    /**
     * Rejects a city longer than the documented maximum without invoking the service.
     */
    @Test
    void shouldRejectCityLongerThanEightyCharacters() {
        WeatherController controller = new WeatherController(weatherService);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.forecast("A".repeat(81)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(weatherService, never()).getForecast(org.mockito.ArgumentMatchers.anyString());
    }

    /**
     * Enforces the @NotBlank request constraint for a missing city at the MVC boundary.
     */
    @Test
    void shouldRejectMissingCityRequestParameter() throws Exception {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        try {
            MockMvc mvc = MockMvcBuilders.standaloneSetup(new WeatherController(weatherService))
                    .setValidator(validator)
                    .build();

            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/weather"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        } finally {
            validator.destroy();
        }
        verify(weatherService, never()).getForecast(org.mockito.ArgumentMatchers.anyString());
    }

    /**
     * Converts a service failure into the controller's stable JSON-compatible message body.
     */
    @Test
    void shouldHandleWeatherServiceException() {
        WeatherService.WeatherException exception =
                new WeatherService.WeatherException("provider unavailable");
        WeatherController controller = new WeatherController(weatherService);

        assertEquals(Map.of("message", "provider unavailable"),
                controller.handleWeatherException(exception));
    }
}
