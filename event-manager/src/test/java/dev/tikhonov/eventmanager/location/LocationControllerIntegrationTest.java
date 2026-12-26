package dev.tikhonov.eventmanager.location;

import dev.tikhonov.eventmanager.AbstractTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Интеграционные тесты CRUD {@code /locations} на отдельной тестовой базе.
 * Проверяют контракт OpenAPI: статусы, тело ответа и сохранение изменений в PostgreSQL.
 */
class LocationControllerIntegrationTest extends AbstractTest {

    private static final String CREATE_BODY = """
            {
              "name": "Ледовый дворец",
              "address": "г. СПб, Пятилеток 1",
              "capacity": 12300,
              "description": "Спортивно-концертный комплекс в Санкт-Петербурге"
            }
            """;

    private static final String UPDATE_BODY = """
            {
              "name": "Новое имя локации",
              "address": "Новый адрес",
              "capacity": 20000,
              "description": "Новое описание"
            }
            """;

    @Autowired
    private LocationJpaRepository locationJpaRepository;

    /**
     * Очищает таблицу локаций перед каждым сценарием,
     * чтобы тесты не зависели от данных предыдущих запусков.
     */
    @BeforeEach
    void cleanLocations() {
        locationJpaRepository.deleteAll();
    }

    /**
     * POST {@code /locations} создаёт запись, возвращает {@code 201}
     * и назначает идентификатор на стороне базы.
     */
    @Test
    void createLocationReturnsCreatedWithDatabaseId() throws Exception {
        MvcResult result = mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Ледовый дворец"))
                .andExpect(jsonPath("$.address").value("г. СПб, Пятилеток 1"))
                .andExpect(jsonPath("$.capacity").value(12300))
                .andExpect(jsonPath("$.description")
                        .value("Спортивно-концертный комплекс в Санкт-Петербурге"))
                .andReturn();

        LocationDto created = readLocation(result);
        assertNotNull(created.id());
        assertTrue(locationJpaRepository.existsById(created.id()));
    }

    /**
     * Идентификатор из тела запроса не должен становиться ключом новой записи.
     */
    @Test
    void createLocationIgnoresClientProvidedId() throws Exception {
        String bodyWithClientId = """
                {
                  "id": 999999,
                  "name": "Hall-%s",
                  "address": "Street 1",
                  "capacity": 10,
                  "description": "Created with client id"
                }
                """.formatted(getRandomInt());

        MvcResult result = mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWithClientId))
                .andExpect(status().isCreated())
                .andReturn();

        LocationDto created = readLocation(result);
        assertNotNull(created.id());
        assertNotEquals(999999L, created.id());
        assertTrue(locationJpaRepository.existsById(created.id()));
        assertFalse(locationJpaRepository.existsById(999999L));
    }

    /**
     * GET {@code /locations} возвращает список созданных локаций.
     */
    @Test
    void getAllLocationsReturnsCreatedItems() throws Exception {
        LocationDto created = createLocation();

        mockMvc.perform(get("/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(created.id()))
                .andExpect(jsonPath("$[0].name").value(created.name()))
                .andExpect(jsonPath("$[0].address").value(created.address()))
                .andExpect(jsonPath("$[0].capacity").value(created.capacity()));
    }

    /**
     * GET {@code /locations/{locationId}} возвращает найденную локацию.
     */
    @Test
    void getLocationByIdReturnsLocation() throws Exception {
        LocationDto created = createLocation();

        mockMvc.perform(get("/locations/{locationId}", created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.name").value(created.name()))
                .andExpect(jsonPath("$.address").value(created.address()))
                .andExpect(jsonPath("$.capacity").value(created.capacity()))
                .andExpect(jsonPath("$.description").value(created.description()));
    }

    /**
     * PUT {@code /locations/{locationId}} обновляет поля и сохраняет тот же идентификатор.
     */
    @Test
    void updateLocationReturnsUpdatedFields() throws Exception {
        LocationDto created = createLocation();

        mockMvc.perform(put("/locations/{locationId}", created.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.name").value("Новое имя локации"))
                .andExpect(jsonPath("$.address").value("Новый адрес"))
                .andExpect(jsonPath("$.capacity").value(20000))
                .andExpect(jsonPath("$.description").value("Новое описание"));

        LocationEntity stored = locationJpaRepository.findById(created.id()).orElseThrow();
        assertEquals("Новое имя локации", stored.getName());
        assertEquals("Новый адрес", stored.getAddress());
        assertEquals(20000, stored.getCapacity());
        assertEquals("Новое описание", stored.getDescription());
    }

    /**
     * DELETE {@code /locations/{locationId}} возвращает {@code 204}
     * и удаляет строку из тестовой базы.
     */
    @Test
    void deleteLocationRemovesRowAndReturnsNoContent() throws Exception {
        LocationDto created = createLocation();

        mockMvc.perform(delete("/locations/{locationId}", created.id()))
                .andExpect(status().isNoContent());

        assertFalse(locationJpaRepository.existsById(created.id()));
        mockMvc.perform(get("/locations/{locationId}", created.id()))
                .andExpect(status().isNotFound());
    }

    /**
     * Создаёт локацию через API и возвращает тело ответа.
     *
     * @return созданная локация
     */
    private LocationDto createLocation() throws Exception {
        MvcResult result = mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andReturn();
        return readLocation(result);
    }

    /**
     * Читает {@link LocationDto} из тела HTTP-ответа.
     *
     * @param result результат MockMvc
     * @return десериализованная локация
     */
    private LocationDto readLocation(MvcResult result) throws Exception {
        return objectMapper.readValue(
                result.getResponse().getContentAsString(),
                LocationDto.class
        );
    }
}
