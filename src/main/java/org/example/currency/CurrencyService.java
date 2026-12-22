
package org.example.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public class CurrencyService {

    private final HttpClient client;
    private final ObjectMapper mapper;

    private final Path cachePath = Path.of(
            System.getProperty("user.home"),
            ".currencyconverter",
            "rates-cache.json"
    );

    public CurrencyService() {
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        mapper = new ObjectMapper();
    }

    public ExchangeRate getRate(String from, String to)
            throws Exception {

        from = from.trim().toUpperCase();
        to = to.trim().toUpperCase();

        if (from.equals(to)) {
            return new ExchangeRate(1.0, "Без конвертации", false);
        }

        Exception onlineError;

        try {
            // Получаем курсы относительно USD
            String url = "https://open-rates.currencyfreaks.com/rates";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new Exception(
                        "Ошибка API: HTTP " + response.statusCode()
                );
            }

            JsonNode json = mapper.readTree(response.body());

            double rate = calculateRate(json, from, to);
            String date = json.path("date").asText("Дата неизвестна");

            // Сохраняем успешный ответ.
            // Ошибка записи кэша не должна мешать онлайн-конвертации.
            try {
                saveCache(response.body());
            } catch (Exception cacheSaveError) {
                System.out.println(
                        "Не удалось сохранить кэш: "
                                + cacheSaveError.getMessage()
                );
            }

            return new ExchangeRate(rate, date, false);

        } catch (Exception e) {
            onlineError = e;
        }

        // Если API недоступен — пробуем использовать кэш
        try {
            if (!Files.exists(cachePath)) {
                throw new Exception("Файл кэша отсутствует");
            }

            String cachedData = Files.readString(cachePath);
            JsonNode json = mapper.readTree(cachedData);

            double rate = calculateRate(json, from, to);
            String date = json.path("date").asText("Дата неизвестна");

            return new ExchangeRate(rate, date, true);

        } catch (Exception cacheError) {
            throw new Exception(
                    "Не удалось получить курс онлайн: "
                            + onlineError.getMessage()
                            + ". Кэш также недоступен: "
                            + cacheError.getMessage(),
                    onlineError
            );
        }
    }

    // Расчёт курса с учётом базовой валюты USD
    private double calculateRate(
            JsonNode json,
            String from,
            String to
    ) throws Exception {

        JsonNode rates = json.path("rates");

        if (!rates.isObject()) {
            throw new Exception("В ответе API отсутствует объект rates");
        }

        String base = json.path("base").asText("USD")
                .toUpperCase();

        // Курс базовой валюты относительно самой себя равен 1
        double fromRate = from.equals(base)
                ? 1.0
                : getCurrencyRate(rates, from);

        double toRate = to.equals(base)
                ? 1.0
                : getCurrencyRate(rates, to);

        if (fromRate <= 0 || toRate <= 0
                || !Double.isFinite(fromRate)
                || !Double.isFinite(toRate)) {
            throw new Exception("Некорректные данные курса");
        }

        return toRate / fromRate;
    }

    private double getCurrencyRate(
            JsonNode rates,
            String currency
    ) throws Exception {

        JsonNode value = rates.get(currency);

        if (value == null || value.isNull()) {
            throw new Exception(
                    "Курс валюты " + currency + " не найден"
            );
        }

        double rate = value.asDouble(Double.NaN);

        if (!Double.isFinite(rate) || rate <= 0) {
            throw new Exception(
                    "Некорректный курс валюты " + currency
            );
        }

        return rate;
    }

    private void saveCache(String data) throws Exception {
        Files.createDirectories(cachePath.getParent());
        Files.writeString(cachePath, data);
    }

    public record ExchangeRate(
            double rate,
            String date,
            boolean fromCache
    ) {
    }
}
