package dev.tikhonov.eventmanager.unit.location;

import dev.tikhonov.eventmanager.exception.ResourceNotFoundException;
import dev.tikhonov.eventmanager.location.Location;
import dev.tikhonov.eventmanager.location.LocationController;
import dev.tikhonov.eventmanager.location.LocationDtoConverter;
import dev.tikhonov.eventmanager.location.LocationService;
import dev.tikhonov.eventmanager.web.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit-тесты {@link LocationController} через MockMvc.
 * Сервис заменён моком, поэтому проверяются HTTP-пути, статусы, тело ответа
 * и то, что контроллер вызывает сервис ровно один раз.
 */
@WebMvcTest(LocationController.class)
@Import({LocationDtoConverter.class, GlobalExceptionHandler.class})
class LocationControllerTest {

    private static final Long LOCATION_ID = 1L;

    private static final String DATE_TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    private static final Location LOCATION = new Location(
            LOCATION_ID,
            "Hall",
            "Street 1",
            10,
            "Main hall"
    );

    private static final String CREATE_BODY = """
            {"name":"Hall","address":"Street 1","capacity":10,"description":"Main hall"}
            """;

    private static final String UPDATE_BODY = """
            {"name":"New hall","address":"Street 2","capacity":20,"description":"Updated"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LocationService locationService;

    /**
     * После каждого теста убеждается, что контроллер не сделал незаявленных вызовов сервиса.
     */
    @AfterEach
    void verifyNoUnexpectedServiceCalls() {
        verifyNoMoreInteractions(locationService);
    }

    /**
     * GET {@code /locations} возвращает список и один раз читает сервис.
     */
    @Test
    void getAllLocationsUsesCollectionPath() throws Exception {
        when(locationService.getAllLocations()).thenReturn(List.of(LOCATION));

        mockMvc.perform(get("/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(LOCATION_ID))
                .andExpect(jsonPath("$[0].name").value("Hall"))
                .andExpect(jsonPath("$[0].address").value("Street 1"))
                .andExpect(jsonPath("$[0].capacity").value(10))
                .andExpect(jsonPath("$[0].description").value("Main hall"));

        verify(locationService, times(1)).getAllLocations();
        verify(locationService, never()).getLocationById(any());
        verify(locationService, never()).createLocation(any());
        verify(locationService, never()).updateLocation(any(), any());
        verify(locationService, never()).deleteLocation(any());
    }

    /**
     * POST {@code /locations} создаёт локацию, возвращает {@code 201}
     * и один раз вызывает сервис.
     */
    @Test
    void createLocationUsesCollectionPath() throws Exception {
        Location locationToCreate = new Location(null, "Hall", "Street 1", 10, "Main hall");
        when(locationService.createLocation(locationToCreate)).thenReturn(LOCATION);

        mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(LOCATION_ID))
                .andExpect(jsonPath("$.name").value("Hall"))
                .andExpect(jsonPath("$.address").value("Street 1"))
                .andExpect(jsonPath("$.capacity").value(10))
                .andExpect(jsonPath("$.description").value("Main hall"));

        verify(locationService, times(1)).createLocation(locationToCreate);
        verify(locationService, never()).updateLocation(any(), any());
        verify(locationService, never()).deleteLocation(any());
    }

    /**
     * GET {@code /locations/{locationId}} возвращает найденную локацию
     * и один раз вызывает сервис с id из пути.
     */
    @Test
    void getLocationByIdUsesItemPath() throws Exception {
        when(locationService.getLocationById(LOCATION_ID)).thenReturn(LOCATION);

        mockMvc.perform(get("/locations/{locationId}", LOCATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(LOCATION_ID))
                .andExpect(jsonPath("$.name").value("Hall"))
                .andExpect(jsonPath("$.address").value("Street 1"))
                .andExpect(jsonPath("$.capacity").value(10))
                .andExpect(jsonPath("$.description").value("Main hall"));

        verify(locationService, times(1)).getLocationById(LOCATION_ID);
        verify(locationService, never()).getAllLocations();
        verify(locationService, never()).deleteLocation(any());
    }

    /**
     * PUT {@code /locations/{locationId}} обновляет локацию
     * и один раз вызывает сервис с id из пути.
     */
    @Test
    void updateLocationUsesItemPath() throws Exception {
        Location locationToUpdate = new Location(null, "New hall", "Street 2", 20, "Updated");
        Location updatedLocation = new Location(LOCATION_ID, "New hall", "Street 2", 20, "Updated");
        when(locationService.updateLocation(LOCATION_ID, locationToUpdate)).thenReturn(updatedLocation);

        mockMvc.perform(put("/locations/{locationId}", LOCATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(LOCATION_ID))
                .andExpect(jsonPath("$.name").value("New hall"))
                .andExpect(jsonPath("$.address").value("Street 2"))
                .andExpect(jsonPath("$.capacity").value(20))
                .andExpect(jsonPath("$.description").value("Updated"));

        verify(locationService, times(1)).updateLocation(LOCATION_ID, locationToUpdate);
        verify(locationService, never()).createLocation(any());
        verify(locationService, never()).deleteLocation(any());
    }

    /**
     * DELETE {@code /locations/{locationId}} возвращает {@code 204}
     * и один раз вызывает сервис с id из пути.
     */
    @Test
    void deleteLocationUsesItemPath() throws Exception {
        mockMvc.perform(delete("/locations/{locationId}", LOCATION_ID))
                .andExpect(status().isNoContent());

        verify(locationService, times(1)).deleteLocation(LOCATION_ID);
        verify(locationService, never()).createLocation(any());
        verify(locationService, never()).updateLocation(any(), any());
    }

    /**
     * GET отсутствующей локации по пути {@code /locations/{locationId}}
     * отдаёт {@code 404} и контракт ошибки.
     */
    @Test
    void getMissingLocationByItemPathReturnsNotFound() throws Exception {
        when(locationService.getLocationById(LOCATION_ID))
                .thenThrow(new ResourceNotFoundException("Не найдена локация по id=" + LOCATION_ID));

        mockMvc.perform(get("/locations/{locationId}", LOCATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Сущность не найдена"))
                .andExpect(jsonPath("$.detailedMessage").value("Не найдена локация по id=" + LOCATION_ID))
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));

        verify(locationService, times(1)).getLocationById(LOCATION_ID);
    }

    /**
     * Нечисловой id в пути {@code /locations/{locationId}} даёт {@code 400}
     * и не вызывает сервис.
     */
    @Test
    void nonNumericLocationIdDoesNotCallService() throws Exception {
        mockMvc.perform(get("/locations/{locationId}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректный запрос"))
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));

        verify(locationService, never()).getLocationById(any());
        verify(locationService, never()).getAllLocations();
    }

    /**
     * Невалидное тело POST {@code /locations} даёт {@code 400}
     * и не вызывает сервис.
     */
    @Test
    void invalidCreateBodyDoesNotCallService() throws Exception {
        mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","address":"","capacity":1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректный запрос"));

        verify(locationService, never()).createLocation(any());
    }

    /**
     * Неверный путь {@code /location} не должен попадать в контроллер локаций.
     */
    @Test
    void unknownPathDoesNotCallService() throws Exception {
        mockMvc.perform(get("/location"))
                .andExpect(status().isNotFound());

        verify(locationService, never()).getAllLocations();
        verify(locationService, never()).getLocationById(any());
        verify(locationService, never()).createLocation(any());
        verify(locationService, never()).updateLocation(eq(LOCATION_ID), any());
        verify(locationService, never()).deleteLocation(any());
    }
}
