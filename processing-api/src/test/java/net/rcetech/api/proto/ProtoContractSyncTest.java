package net.rcetech.api.proto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Копии proto из merchant-details живут в этом репозитории вручную и уже расходились
 * с оригиналом (02.10–12.11.2026 расхождение нумерации DetailsRequestGrpc ломало разбор wire-формата).
 * Тест фиксирует критичные имена и номера полей: любое изменение proto в merchant-details
 * обязано синхронно обновить копию и этот тест.
 * Ограничение: тест защищает копию от порчи и от расхождений в критичных полях,
 * но не сравнивает копию с оригиналом merchant-details автоматически (репозитории
 * разные) — при изменении proto в merchant-details синхронизация остаётся ручной.
 */
class ProtoContractSyncTest {

    private static final Path API_PROTO = Path.of("src/main/proto/apimerchantdetails.proto");
    private static final Path CONFIG_PROTO = Path.of("src/main/proto/merchantconfig.proto");

    @Test
    @DisplayName("Детали запроса: нумерация полей совпадает с md-app (DetailsRequestGrpc).")
    void detailsRequestFields() throws IOException {
        Map<String, Integer> fields = fields(message(API_PROTO, "DetailsRequestGrpc"));
        expect(fields, "internal_id", 1);
        expect(fields, "user_id", 2);
        expect(fields, "amount", 3);
        expect(fields, "wait_timeout", 4);
        expect(fields, "request_method", 5);
        expect(fields, "owner_id", 6);
        expect(fields, "initiator_app", 7);
        expect(fields, "fiat_currency", 8);
    }

    @Test
    @DisplayName("Ответ деталей: нумерация полей совпадает с md-app (DetailsResponseGrpc).")
    void detailsResponseFields() throws IOException {
        Map<String, Integer> fields = fields(message(API_PROTO, "DetailsResponseGrpc"));
        expect(fields, "merchant", 1);
        expect(fields, "order_id", 2);
        expect(fields, "order_status", 3);
        expect(fields, "details", 4);
        expect(fields, "amount", 5);
    }

    @Test
    @DisplayName("Конфиг мерчанта: валюта и семейство передаются, нумерация согласована.")
    void configItemFields() throws IOException {
        Map<String, Integer> fields = fields(message(CONFIG_PROTO, "ApiMerchantConfigItemGrpc"));
        expect(fields, "merchant", 3);
        expect(fields, "currency", 7);
        expect(fields, "family", 8);
    }

    @Test
    @DisplayName("Обновление конфига: валюта владельца передаётся для проверки валюты мерчанта.")
    void updateItemFields() throws IOException {
        Map<String, Integer> fields = fields(message(CONFIG_PROTO, "UpdateApiMerchantConfigItemGrpc"));
        expect(fields, "is_on", 2);
        expect(fields, "new_order", 5);
        expect(fields, "swap", 6);
        expect(fields, "owner_fiat_currency", 7);
        expect(fields, "owner_id", 8);
    }

    private String message(Path proto, String name) throws IOException {
        String text = Files.readString(proto);
        Matcher matcher = Pattern.compile("message\\s+" + name + "\\s*\\{(.*?)\\r?\\n\\}", Pattern.DOTALL)
                .matcher(text);
        assertTrue(matcher.find(), "message " + name + " не найден в " + proto);
        return matcher.group(1);
    }

    private Map<String, Integer> fields(String body) {
        Map<String, Integer> result = new HashMap<>();
        for (String line : body.split("\\n")) {
            Matcher matcher = Pattern.compile("(?:optional |repeated )?[\\w.]+\\s+(\\w+)\\s*=\\s*(\\d+);")
                    .matcher(line);
            if (matcher.find()) {
                result.put(matcher.group(1), Integer.parseInt(matcher.group(2)));
            }
        }
        return result;
    }

    private void expect(Map<String, Integer> fields, String name, int number) {
        assertTrue(fields.containsKey(name) && fields.get(name) == number,
                "Поле " + name + " должно иметь номер " + number + ", сейчас: " + fields);
    }
}
