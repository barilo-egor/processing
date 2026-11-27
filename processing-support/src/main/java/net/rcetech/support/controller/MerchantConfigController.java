package net.rcetech.support.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.rcetech.domain.model.clients.Client;
import net.rcetech.domain.service.clients.ClientService;
import net.rcetech.meta.WebPath;
import net.rcetech.meta.support.dto.MerchantConfigResponseDTO;
import net.rcetech.meta.support.dto.MerchantConfigUpdateDTO;
import net.rcetech.meta.exception.BaseException;
import net.rcetech.meta.user.AdminAccess;
import net.rcetech.support.service.MerchantConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping(WebPath.SUPPORT_API_PATH + "/merchant-config")
public class MerchantConfigController {

    private final MerchantConfigService merchantConfigService;

    private final ClientService clientService;

    public MerchantConfigController(MerchantConfigService merchantConfigService, ClientService clientService) {
        this.merchantConfigService = merchantConfigService;
        this.clientService = clientService;
    }

    @GetMapping("/{clientId}")
    @AdminAccess
    public ResponseEntity<List<MerchantConfigResponseDTO>> get(@PathVariable UUID clientId) {
        return ResponseEntity.ok(merchantConfigService.findAll(clientId));
    }

    @PatchMapping("/{id}")
    @AdminAccess
    public ResponseEntity<MerchantConfigResponseDTO> update(Principal principal, @PathVariable Long id,
            @RequestParam UUID clientId,
            @RequestBody @Valid MerchantConfigUpdateDTO updateDTO) {
        // Валюта клиента и сам clientId нужны merchant-details: проверка валюты мерчанта
        // и принадлежности конфига именно этому владельцу.
        Client client = clientService.findById(clientId).orElse(null);
        if (client == null) {
            throw new BaseException("Клиент " + clientId + " не найден");
        }
        MerchantConfigResponseDTO merchantConfig =
                merchantConfigService.update(id, updateDTO, clientId.toString(), client.getFiatCurrency());
        log.info("Сотрудник поддержки {} обновил настройку мерчанта {}: {}.", principal.getName(), id, updateDTO);
        return ResponseEntity.ok(merchantConfig);
    }
}
