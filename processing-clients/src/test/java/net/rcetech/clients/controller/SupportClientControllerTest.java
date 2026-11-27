package net.rcetech.clients.controller;

import net.rcetech.domain.model.clients.Client;
import net.rcetech.domain.service.clients.ApiKeyService;
import net.rcetech.domain.service.clients.ClientBlockingService;
import net.rcetech.domain.service.clients.ClientDeletionService;
import net.rcetech.domain.service.clients.ClientService;
import net.rcetech.meta.clients.dto.ClientFilter;
import net.rcetech.meta.clients.dto.UpdateClientDTO;
import net.rcetech.meta.clients.projection.SupportClientProjection;
import net.rcetech.meta.config.MetaSecurityConfig;
import net.rcetech.meta.config.MetaWebConfig;
import net.rcetech.meta.exception.BadRequestException;
import net.rcetech.meta.exception.InternalServerErrorException;
import net.rcetech.meta.orders.RequestMethod;
import net.rcetech.meta.user.Role;
import org.hamcrest.Matchers;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupportClientController.class)
@Import({MetaSecurityConfig.class, MetaWebConfig.class})
class SupportClientControllerTest {

    @MockitoBean
    private ApiKeyService apiKeyService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private ClientService clientService;

    @MockitoBean
    private ClientDeletionService clientDeletionService;

    @MockitoBean
    private ClientBlockingService clientBlockingService;

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Метод должен вернуть пустой массив.")
    void getClients_shouldReturnEmptyArray() throws Exception {
        when(clientService.findAll(any(), any(), any())).thenReturn(new PageImpl<>(new ArrayList<>()));
        mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name()))
                        .queryParam("username", "test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").exists())
                .andExpect(jsonPath("$.page.size").value(0))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(0))
                .andExpect(jsonPath("$.page.totalPages").value(1));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    @DisplayName("Метод должен вернуть JSON список клиентов.")
    void getClients_shouldReturnClients(int clientsSize) throws Exception {
        List<SupportClientProjection> clients = new ArrayList<>();
        for (int i = 0; i < clientsSize; i++) {
            SupportClientProjection client = getClient(i);
            clients.add(client);
        }
        Page<SupportClientProjection> page = new PageImpl<>(
                clients, PageRequest.of(0, 100), clients.size()
        );
        when(clientService.findAll(any(), any(), eq(SupportClientProjection.class))).thenReturn(page);
        ResultActions resultActions = mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
        int i = 0;
        for (SupportClientProjection client : clients) {
            resultActions.andExpect(jsonPath("$.content[" + i + "].id").value(client.getId().toString()));
            resultActions.andExpect(jsonPath("$.content[" + i + "].username").value(client.getUsername()));
            resultActions.andExpect(jsonPath("$.content[" + i + "].registeredAt").value(client.getRegisteredAt().toEpochMilli()));
            resultActions.andExpect(jsonPath("$.content[" + i + "].callbackUrl").value("https://example.com/callback"));
            resultActions.andExpect(jsonPath("$.content[" + i + "].orderTimeoutSeconds").value(900));
            resultActions.andExpect(jsonPath("$.content[" + i + "].commissionPercent").value("20.5"));
            resultActions.andExpect(jsonPath("$.content[" + i + "].balance").isNumber());
            resultActions.andExpect(jsonPath("$.content[" + i + "].balance").value("154789"));
            resultActions.andExpect(jsonPath("$.content[" + i + "].methods").isArray());
            resultActions.andExpect(jsonPath("$.content[" + i + "].methods", Matchers.hasItems("CARD", "SBP")));
            resultActions.andExpect(jsonPath("$.content[" + i + "].comment").value("comment"));
            resultActions.andExpect(jsonPath("$.content[" + i + "].minWithdrawalAmount").value(50000));
            resultActions.andExpect(jsonPath("$.content[" + i + "].ipRestrictionEnabled").value(false));
            i++;
        }
    }

    private static @NonNull SupportClientProjection getClient(int i) {
        UUID id = UUID.randomUUID();
        String username = "test" + i;
        Instant now = Instant.now();
        return new SupportClientProjection() {
            @Override
            public UUID getId() {
                return id;
            }

            @Override
            public String getUsername() {
                return username;
            }

            @Override
            public Instant getRegisteredAt() {
                return now;
            }

            @Override
            public String getCallbackUrl() {
                return "https://example.com/callback";
            }

            @Override
            public String getFiatCurrency() {
                return null;
            }

            @Override
            public Integer getOrderTimeoutSeconds() {
                return 900;
            }

            @Override
            public BigDecimal getCommissionPercent() {
                return new BigDecimal("20.5");
            }

            @Override
            public Integer getBalance() {
                return 154789;
            }

            @Override
            public Integer getReservedAmount() {
                return 25000;
            }

            @Override
            public Set<RequestMethod> getMethods() {
                return Set.of(RequestMethod.CARD, RequestMethod.SBP);
            }

            @Override
            public String getComment() {
                return "comment";
            }

            @Override
            public Integer getMinWithdrawalAmount() {
                return 50000;
            }

            @Override
            public Boolean getIpRestrictionEnabled() {
                return false;
            }

            @Override
            public Instant getBlockedAt() {
                return null;
            }
        };
    }

    @CsvSource("""
            b8ee52fd-e7ed-4004-8c1f-955a76719685,admin,ACTIVE,1787659000000,1787659000123,10,3
            c6e5d372-9436-4cdb-a6c4-dc33c0fc8d7a,user_poser,BLOCKED,1787659000000,1787659000987,20,10
            """)
    @ParameterizedTest
    @DisplayName("Метод должен передать параметры фильтрации в метод сервиса.")
    void getClients_shouldPassParametersToMethod(String id, String username, String status, long from, long to,
                                                 int size, int page) throws Exception {
        when(clientService.findAll(any(), any(), any())).thenReturn(new PageImpl<>(new ArrayList<>()));
        ArgumentCaptor<ClientFilter> filterCaptor = ArgumentCaptor.forClass(ClientFilter.class);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name()))
                .queryParam("id", id)
                .queryParam("username", username)
                .queryParam("status", status)
                .queryParam("from", String.valueOf(from))
                .queryParam("to", String.valueOf(to))
                .queryParam("page", String.valueOf(page))
                .queryParam("size", String.valueOf(size))
        ).andExpect(status().isOk());
        verify(clientService).findAll(filterCaptor.capture(), pageableCaptor.capture(), eq(SupportClientProjection.class));
        ClientFilter filter = filterCaptor.getValue();
        Pageable pageable = pageableCaptor.getValue();
        assertAll(
                () -> assertEquals(id, filter.id().toString()),
                () -> assertEquals(username, filter.username()),
                () -> assertEquals(from, filter.from().toEpochMilli()),
                () -> assertEquals(to, filter.to().toEpochMilli()),
                () -> assertEquals(size, pageable.getPageSize()),
                () -> assertEquals(page, pageable.getPageNumber())
        );
    }

    @ValueSource(strings = {"id", "username", "registeredAt", "commissionPercent"})
    @ParameterizedTest
    @DisplayName("Метод должен передать в сервис сортировку по разрешённому полю.")
    void getClients_shouldPassSupportedSortField(String field) throws Exception {
        when(clientService.findAll(any(), any(), any())).thenReturn(new PageImpl<>(new ArrayList<>()));
        mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name()))
                        .queryParam("sort", field + ",desc"))
                .andExpect(status().isOk());
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(clientService).findAll(any(), pageableCaptor.capture(), eq(SupportClientProjection.class));
        assertEquals(Sort.by(Sort.Direction.DESC, field), pageableCaptor.getValue().getSort());
    }

    @ValueSource(strings = {"nope", "comment", "balance"})
    @ParameterizedTest
    @DisplayName("Метод должен вернуть 400 и не обращаться к сервису при сортировке по неразрешённому полю.")
    void getClients_shouldReturnBadRequestOnUnsupportedSortField(String field) throws Exception {
        mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name()))
                        .queryParam("sort", field + ",asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Сортировка по полю «" + field + "» не поддерживается."));
        verifyNoInteractions(clientService);
    }

    @ValueSource(strings = {"nope", "registered"})
    @ParameterizedTest
    @DisplayName("Метод должен вернуть 400, если сервис не нашёл поле сортировки в сущности.")
    void getClients_shouldReturnBadRequestOnPropertyReferenceException(String field) throws Exception {
        when(clientService.findAll(any(), any(), any())).thenThrow(
                new PropertyReferenceException(field, TypeInformation.of(Client.class), List.of()));
        mockMvc.perform(get("/api/support/client").with(user("user").roles(Role.ADMIN.name())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Сортировка по полю «" + field + "» не поддерживается."));
    }

    @EnumSource(value = Role.class, names = {"CLIENT", "OPERATOR"})
    @ParameterizedTest
    @DisplayName("Доступ должен быть запрещен для ролей отличных от ADMIN.")
    void getClients_shouldReturnForbiddenForNotAdmin(Role role) throws Exception {
        mockMvc.perform(get("/api/support/client")
                        .with(user("user").roles(role.name())))
                .andExpect(status().isForbidden());
    }

    @EnumSource(value = Role.class, mode = EnumSource.Mode.EXCLUDE, names = {"ADMIN"})
    @ParameterizedTest
    @DisplayName("Доступ должен быть запрещен для всех кроме администратора.")
    void update_shouldReturnForbiddenIfNotAdmin(Role role) throws Exception {
        mockMvc.perform(patch("/api/support/client/21c28723-95ab-4349-a918-ec3b0ce26ad4")
                        .with(user("21c28723-95ab-4349-a918-ec3b0ce26ad4").roles(role.name())))
                .andExpect(status().isForbidden());
    }

    @ValueSource(strings = {"USER", "TRADER"})
    @ParameterizedTest
    @DisplayName("Доступ должен быть запрещен для несуществующей роли.")
    void update_shouldReturnForbiddenIfUnknownRole(String role) throws Exception {
        mockMvc.perform(patch("/api/support/client/21c28723-95ab-4349-a918-ec3b0ce26ad4")
                        .with(user("21c28723-95ab-4349-a918-ec3b0ce26ad4").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"status\":\"BLOCKED\"}",
            "{\"status\":\"BLOCKED\", \"callbackUrl\":\"https://example.com\"}",
            "{\"status\":\"BLOCKED\",\"orderTimeoutSeconds\":500}",
            "{\"status\":\"BLOCKED\",\"orderTimeoutSeconds\":500, \"callbackUrl\":\"https://example.com\"}",
            "{\"callbackUrl\":\"https://example.com\"}",
            "{\"methods\":[\"CARD\",\"SBP\"]}",
            "{\"comment\":\"some comment\",\"minWithdrawalAmount\":5004}",
            "{\"ipRestrictionEnabled\":false}",
            "{\"ipRestrictionEnabled\":true}"
    })
    @DisplayName("Сериализация должна пройти без ошибок.")
    void update_shouldUpdateClient(String json) throws Exception {
        UpdateClientDTO expected = objectMapper.readValue(json, UpdateClientDTO.class);
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(patch("/api/support/client/" + clientId)
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content(json))
                .andExpect(status().isOk());
        ArgumentCaptor<UpdateClientDTO> captor = ArgumentCaptor.forClass(UpdateClientDTO.class);
        verify(clientService).update(eq(clientId), captor.capture());
        assertEquals(expected, captor.getValue());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"commissionPercent\":1000}|Поле «commissionPercent» должно быть меньше 100.",
            "{\"commissionPercent\":100}|Поле «commissionPercent» должно быть меньше 100.",
            "{\"commissionPercent\":-0.1}|Поле «commissionPercent» должно быть больше или равно нулю.",
            "{\"commissionPercent\":1.23}|Поле «commissionPercent» должно содержать не более одного знака после запятой.",
            "{\"commissionPercent\":1.23456}|Поле «commissionPercent» должно содержать не более одного знака после запятой.",
            "{\"commissionPercent\":99.95}|Поле «commissionPercent» должно содержать не более одного знака после запятой.",
            "{\"minWithdrawalAmount\":-5}|Поле «minWithdrawalAmount» должно быть больше нуля.",
            "{\"minWithdrawalAmount\":0}|Поле «minWithdrawalAmount» должно быть больше нуля.",
            "{\"orderTimeoutSeconds\":0}|Поле «orderTimeoutSeconds» должно быть не меньше 120.",
            "{\"orderTimeoutSeconds\":119}|Поле «orderTimeoutSeconds» должно быть не меньше 120.",
            "{\"orderTimeoutSeconds\":3601}|Поле «orderTimeoutSeconds» должно быть не больше 3600.",
            "{\"orderTimeoutSeconds\":86400}|Поле «orderTimeoutSeconds» должно быть не больше 3600."
    })
    @DisplayName("Метод должен вернуть 400 и не обновлять клиента при значениях вне допустимых границ.")
    void update_shouldReturnBadRequestIfValueOutOfRange(String json, String description) throws Exception {
        mockMvc.perform(patch("/api/support/client/" + UUID.randomUUID())
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value(description));
        verifyNoInteractions(clientService);
    }

    @ParameterizedTest
    @CsvSource({
            "minWithdrawalAmount,1.5",
            "minWithdrawalAmount,1000.0",
            "orderTimeoutSeconds,120.5",
            "orderTimeoutSeconds,900.0"
    })
    @DisplayName("Метод должен вернуть 400 и не обновлять клиента, если в целом поле передано дробное число.")
    void update_shouldReturnBadRequestIfIntegerFieldIsFractional(String field, String value) throws Exception {
        mockMvc.perform(patch("/api/support/client/" + UUID.randomUUID())
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content("{\"" + field + "\":" + value + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description")
                        .value("Поле «" + field + "» содержит некорректное значение «" + value + "»."));
        verifyNoInteractions(clientService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1.2", "20", "99.9"})
    @DisplayName("Метод должен принять комиссию с одним знаком после запятой.")
    void update_shouldAcceptCommissionWithOneFractionDigit(String commissionPercent) throws Exception {
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(patch("/api/support/client/" + clientId)
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content("{\"commissionPercent\":" + commissionPercent + "}"))
                .andExpect(status().isOk());
        ArgumentCaptor<UpdateClientDTO> captor = ArgumentCaptor.forClass(UpdateClientDTO.class);
        verify(clientService).update(eq(clientId), captor.capture());
        assertEquals(new BigDecimal(commissionPercent), captor.getValue().commissionPercent());
    }

    @ParameterizedTest
    @ValueSource(ints = {120, 900, 3600})
    @DisplayName("Метод должен принять время активности ордеров от 2 минут до часа.")
    void update_shouldAcceptOrderTimeoutWithinRange(int orderTimeoutSeconds) throws Exception {
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(patch("/api/support/client/" + clientId)
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content("{\"orderTimeoutSeconds\":" + orderTimeoutSeconds + "}"))
                .andExpect(status().isOk());
        ArgumentCaptor<UpdateClientDTO> captor = ArgumentCaptor.forClass(UpdateClientDTO.class);
        verify(clientService).update(eq(clientId), captor.capture());
        assertEquals(orderTimeoutSeconds, captor.getValue().orderTimeoutSeconds());
    }

    @ParameterizedTest
    @ValueSource(ints = {1001, 1500})
    @DisplayName("Метод должен вернуть 400 и не обновлять клиента, если комментарий длиннее 1000 символов.")
    void update_shouldReturnBadRequestIfCommentTooLong(int length) throws Exception {
        String json = objectMapper.writeValueAsString(new UpdateClientDTO(null, null, null, "к".repeat(length), null, null, null));
        mockMvc.perform(patch("/api/support/client/" + UUID.randomUUID())
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Поле «comment» должно содержать не более 1000 символов."));
        verifyNoInteractions(clientService);
    }

    @ParameterizedTest
    @ValueSource(ints = {999, 1000})
    @DisplayName("Метод должен принять комментарий длиной до 1000 символов.")
    void update_shouldAcceptCommentUpToLimit(int length) throws Exception {
        String comment = "к".repeat(length);
        UUID clientId = UUID.randomUUID();
        String json = objectMapper.writeValueAsString(new UpdateClientDTO(null, null, null, comment, null, null, null));
        mockMvc.perform(patch("/api/support/client/" + clientId)
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content(json))
                .andExpect(status().isOk());
        ArgumentCaptor<UpdateClientDTO> captor = ArgumentCaptor.forClass(UpdateClientDTO.class);
        verify(clientService).update(eq(clientId), captor.capture());
        assertEquals(comment, captor.getValue().comment());
    }

    @Test
    @DisplayName("Метод должен обновить клиента, совершившего запрос.")
    void update_shouldUpdateClientForClientAccess() throws Exception {
        String json = "{\"callbackUrl\":\"https://example.com\"}";
        UpdateClientDTO expected = objectMapper.readValue(json, UpdateClientDTO.class);
        UUID clientId = UUID.randomUUID();
        mockMvc.perform(patch("/api/support/client/" + clientId)
                        .header("Content-Type", "application/json")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf())
                        .content(json))
                .andExpect(status().isOk());
        ArgumentCaptor<UpdateClientDTO> captor = ArgumentCaptor.forClass(UpdateClientDTO.class);
        verify(clientService).update(eq(clientId), captor.capture());
        assertEquals(expected, captor.getValue());
    }

    @ValueSource(strings = {
            "6f1d2c3b-4a5e-4f60-8b7c-9d0e1f2a3b4c",
            "0a9b8c7d-6e5f-4a3b-9c1d-2e3f4a5b6c7d"
    })
    @ParameterizedTest
    @DisplayName("Метод должен удалить клиента и вернуть 204.")
    void delete_shouldDeleteClient(UUID clientId) throws Exception {
        mockMvc.perform(delete("/api/support/client/" + clientId)
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf()))
                .andExpect(status().isNoContent());
        verify(clientDeletionService).delete(clientId);
    }

    @ValueSource(strings = {"Клиент не найден.", "Клиент уже удалён."})
    @ParameterizedTest
    @DisplayName("Метод должен вернуть 400, если сервис выбросил BadRequestException.")
    void delete_shouldReturnBadRequestIfServiceThrows(String message) throws Exception {
        UUID clientId = UUID.randomUUID();
        doThrow(new BadRequestException(message)).when(clientDeletionService).delete(clientId);
        mockMvc.perform(delete("/api/support/client/" + clientId)
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value(message));
    }

    @EnumSource(value = Role.class, mode = EnumSource.Mode.EXCLUDE, names = {"ADMIN"})
    @ParameterizedTest
    @DisplayName("Удаление клиента должно быть запрещено для всех кроме администратора.")
    void delete_shouldReturnForbiddenIfNotAdmin(Role role) throws Exception {
        mockMvc.perform(delete("/api/support/client/21c28723-95ab-4349-a918-ec3b0ce26ad4")
                        .with(user("21c28723-95ab-4349-a918-ec3b0ce26ad4").roles(role.name()))
                        .with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(clientDeletionService);
    }

    @ValueSource(strings = {"6f1d2c3b-4a5e-4f60-8b7c-9d0e1f2a3b4c", "0a9b8c7d-6e5f-4a3b-9c1d-2e3f4a5b6c7d"})
    @ParameterizedTest
    @DisplayName("Удаление клиента без CSRF-токена должно быть запрещено.")
    void delete_shouldReturnForbiddenWithoutCsrf(UUID clientId) throws Exception {
        mockMvc.perform(delete("/api/support/client/" + clientId)
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(clientDeletionService);
    }

    @CsvSource({
            "6f1d2c3b-4a5e-4f60-8b7c-9d0e1f2a3b4c,PUT,1793631327000",
            "0a9b8c7d-6e5f-4a3b-9c1d-2e3f4a5b6c7d,DELETE,"
    })
    @ParameterizedTest
    @DisplayName("Методы блокировки должны вызвать сервис и вернуть клиента с моментом блокировки.")
    void blockAndUnblock_shouldReturnClient(UUID clientId, HttpMethod method, Long blockedAt) throws Exception {
        SupportClientProjection projection = blockedClient(clientId,
                blockedAt == null ? null : Instant.ofEpochMilli(blockedAt));
        if (HttpMethod.PUT.equals(method)) {
            when(clientBlockingService.block(clientId)).thenReturn(projection);
        } else {
            when(clientBlockingService.unblock(clientId)).thenReturn(projection);
        }
        ResultActions result = mockMvc.perform(request(method, "/api/support/client/" + clientId + "/block")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clientId.toString()));
        if (blockedAt == null) {
            result.andExpect(jsonPath("$.blockedAt").doesNotExist());
            verify(clientBlockingService).unblock(clientId);
        } else {
            result.andExpect(jsonPath("$.blockedAt").value(blockedAt));
            verify(clientBlockingService).block(clientId);
        }
    }

    @ValueSource(strings = {"PUT", "DELETE"})
    @ParameterizedTest
    @DisplayName("Методы блокировки должны вернуть 400, если клиент не найден.")
    void blockAndUnblock_shouldReturnBadRequestIfClientNotFound(HttpMethod method) throws Exception {
        UUID clientId = UUID.randomUUID();
        when(clientBlockingService.block(clientId)).thenThrow(new BadRequestException("Клиент не найден."));
        when(clientBlockingService.unblock(clientId)).thenThrow(new BadRequestException("Клиент не найден."));
        mockMvc.perform(request(method, "/api/support/client/" + clientId + "/block")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Клиент не найден."));
    }

    @ValueSource(strings = {
            "Клиент заблокирован только в приложении.",
            "Создан инцидент, который необходимо обработать."
    })
    @ParameterizedTest
    @DisplayName("Метод блокировки должен вернуть 500 с сообщением об инциденте, если Keycloak не заблокировал клиента.")
    void block_shouldReturnIncidentMessageIfKeycloakFailed(String message) throws Exception {
        UUID clientId = UUID.randomUUID();
        when(clientBlockingService.block(clientId))
                .thenThrow(new InternalServerErrorException(message, new IllegalStateException()));
        mockMvc.perform(put("/api/support/client/" + clientId + "/block")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name()))
                        .with(csrf()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.type").value("/errors/internal-server-error"))
                .andExpect(jsonPath("$.description").value(message));
    }

    @EnumSource(value = Role.class, mode = EnumSource.Mode.EXCLUDE, names = {"ADMIN"})
    @ParameterizedTest
    @DisplayName("Блокировка и разблокировка клиента должны быть запрещены для всех кроме администратора.")
    void blockAndUnblock_shouldReturnForbiddenIfNotAdmin(Role role) throws Exception {
        for (HttpMethod method : List.of(HttpMethod.PUT, HttpMethod.DELETE)) {
            mockMvc.perform(request(method, "/api/support/client/21c28723-95ab-4349-a918-ec3b0ce26ad4/block")
                            .with(user("21c28723-95ab-4349-a918-ec3b0ce26ad4").roles(role.name()))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(clientBlockingService);
    }

    @ValueSource(strings = {"PUT", "DELETE"})
    @ParameterizedTest
    @DisplayName("Блокировка и разблокировка клиента без CSRF-токена должны быть запрещены.")
    void blockAndUnblock_shouldReturnForbiddenWithoutCsrf(HttpMethod method) throws Exception {
        mockMvc.perform(request(method, "/api/support/client/21c28723-95ab-4349-a918-ec3b0ce26ad4/block")
                        .with(user("e6230b60-8b5b-4dd7-8c59-e29a827e12f6").roles(Role.ADMIN.name())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(clientBlockingService);
    }

    private static SupportClientProjection blockedClient(UUID id, Instant blockedAt) {
        SupportClientProjection client = getClient(0);
        return new SupportClientProjection() {
            @Override
            public UUID getId() {
                return id;
            }

            @Override
            public String getUsername() {
                return client.getUsername();
            }

            @Override
            public Instant getRegisteredAt() {
                return client.getRegisteredAt();
            }

            @Override
            public String getCallbackUrl() {
                return client.getCallbackUrl();
            }

            @Override
            public String getFiatCurrency() {
                return null;
            }

            @Override
            public Integer getOrderTimeoutSeconds() {
                return client.getOrderTimeoutSeconds();
            }

            @Override
            public BigDecimal getCommissionPercent() {
                return client.getCommissionPercent();
            }

            @Override
            public Integer getBalance() {
                return client.getBalance();
            }

            @Override
            public Integer getReservedAmount() {
                return client.getReservedAmount();
            }

            @Override
            public Set<RequestMethod> getMethods() {
                return client.getMethods();
            }

            @Override
            public String getComment() {
                return client.getComment();
            }

            @Override
            public Integer getMinWithdrawalAmount() {
                return client.getMinWithdrawalAmount();
            }

            @Override
            public Boolean getIpRestrictionEnabled() {
                return client.getIpRestrictionEnabled();
            }

            @Override
            public Instant getBlockedAt() {
                return blockedAt;
            }
        };
    }
}
