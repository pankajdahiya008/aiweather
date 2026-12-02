package org.example.weather;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class WeatherServiceTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void clearInterruptFlag() {
        Thread.interrupted();
    }

    /** Returns a normalized forecast response when geocoding and forecast provider calls succeed. */
    @Test
    void shouldBuildForecastResponseFromProviderPayloads() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        HttpResponse<String> geocoding = response(200, """
                {"results":[{"name":"Lisbon","country":"Portugal","latitude":38.72,"longitude":-9.14}]}
                """);
        HttpResponse<String> forecast = response(200, """
                {"timezone":"Europe/Lisbon","current":{"temperature_2m":68},"daily":{"time":["2025-01-01"]},"hourly":{"time":["2025-01-01T00:00"]}}
                """);
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenReturn(geocoding, forecast);
        WeatherService service = serviceUsing(client);

        Map<String, Object> result = service.getForecast("New Lisbon");

        assertEquals(Map.of("name", "Lisbon", "country", "Portugal", "latitude", 38.72, "longitude", -9.14), result.get("location"));
        assertEquals("Europe/Lisbon", result.get("timezone"));
        assertEquals(objectMapper.readTree("{\"temperature_2m\":68}"), result.get("current"));
    }

    /** Converts an empty geocoding result into the user-facing not-found weather exception. */
    @Test
    void shouldRejectCityWhenGeocodingReturnsNoResults() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        HttpResponse<String> geocoding = response(200, "{\"results\":[]}");
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenReturn(geocoding);
        WeatherService service = serviceUsing(client);

        WeatherService.WeatherException exception = assertThrows(WeatherService.WeatherException.class,
                () -> service.getForecast("Unknown"));

        assertEquals("We couldn't find that place. Try a city and country, like Lisbon, Portugal.", exception.getMessage());
    }

    /** Preserves the provider-error message when either HTTP response has an error status. */
    @Test
    void shouldTranslateProviderHttpError() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        HttpResponse<String> failedResponse = response(503, "{}");
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenReturn(failedResponse);
        WeatherService service = serviceUsing(client);

        WeatherService.WeatherException exception = assertThrows(WeatherService.WeatherException.class,
                () -> service.getForecast("Lisbon"));

        assertEquals("The weather provider returned an error.", exception.getMessage());
    }

    /** Translates an I/O failure from the HTTP client into the unavailable-service message. */
    @Test
    void shouldTranslateIoFailure() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenThrow(new IOException("offline"));
        WeatherService service = serviceUsing(client);

        WeatherService.WeatherException exception = assertThrows(WeatherService.WeatherException.class,
                () -> service.getForecast("Lisbon"));

        assertEquals("The weather service is unavailable right now. Please try again shortly.", exception.getMessage());
    }

    /** Restores the interrupt flag and reports a dedicated message when the request is interrupted. */
    @Test
    void shouldRestoreInterruptFlagWhenHttpRequestIsInterrupted() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenThrow(new InterruptedException());
        WeatherService service = serviceUsing(client);

        WeatherService.WeatherException exception = assertThrows(WeatherService.WeatherException.class,
                () -> service.getForecast("Lisbon"));

        assertEquals("The weather provider request was interrupted. Please try again.", exception.getMessage());
        assertEquals(true, Thread.currentThread().isInterrupted());
    }

    /**
     * Converts malformed JSON returned by the provider into the unavailable-service message.
     */
    @Test
    void shouldTranslateMalformedProviderJson() throws Exception {
        HttpClient client = Mockito.mock(HttpClient.class);
        HttpResponse<String> malformedResponse = response(200, "not-json");
        when(client.<String>send(any(java.net.http.HttpRequest.class), any())).thenReturn(malformedResponse);
        WeatherService service = serviceUsing(client);

        WeatherService.WeatherException exception = assertThrows(WeatherService.WeatherException.class,
                () -> service.getForecast("Lisbon"));

        assertEquals("The weather service is unavailable right now. Please try again shortly.", exception.getMessage());
    }

    private WeatherService serviceUsing(HttpClient client) throws Exception {
        WeatherService service = new WeatherService(objectMapper);
        Field field = WeatherService.class.getDeclaredField("httpClient");
        field.setAccessible(true);
        field.set(service, client);
        return service;
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> response(int status, String body) {
        HttpResponse<String> response = Mockito.mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        return response;
    }
}
