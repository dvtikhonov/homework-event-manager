package dev.tikhonov.eventmanager.location;

import dev.tikhonov.eventmanager.AbstractTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет контракт {@code DELETE /locations/{id}}:
 * успешное удаление, повторный вызов и параллельные запросы.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LocationDeleteTest extends AbstractTest {

    private static final String CREATE_BODY = """
            {"name":"Hall","address":"Street 1","capacity":10,"description":"x"}
            """;

    private static final String DATE_TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    @LocalServerPort
    private int serverPort;

    /**
     * Первый DELETE существующей локации возвращает {@code 204},
     * повторный DELETE того же id возвращает {@code 404} и формат ошибки API.
     */
    @Test
    void repeatedDeleteReturnsNotFound() throws Exception {
        long locationId = createLocation();

        mockMvc.perform(delete("/locations/{locationId}", locationId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/locations/{locationId}", locationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Сущность не найдена"))
                .andExpect(jsonPath("$.detailedMessage")
                        .value("Не найдена локация по id=" + locationId))
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));
    }

    /**
     * Два параллельных DELETE одного id: один успех {@code 204}, второй {@code 404}.
     */
    @Test
    void concurrentDeletesReturnNoContentAndNotFound() throws Exception {
        long locationId = createLocation();
        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest deleteRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + serverPort + "/locations/" + locationId))
                .DELETE()
                .build();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> deleteCall = () -> httpClient.send(
                    deleteRequest,
                    HttpResponse.BodyHandlers.discarding()
            ).statusCode();

            Future<Integer> first = executor.submit(deleteCall);
            Future<Integer> second = executor.submit(deleteCall);

            List<Integer> statuses = List.of(first.get(), second.get())
                    .stream()
                    .sorted()
                    .toList();

            assertEquals(List.of(204, 404), statuses);
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * Создаёт локацию через API и возвращает её идентификатор.
     *
     * @return id созданной локации
     */
    private long createLocation() throws Exception {
        MvcResult result = mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andReturn();

        LocationDto created = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                LocationDto.class
        );
        return created.id();
    }
}
