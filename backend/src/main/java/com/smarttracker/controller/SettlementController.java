package com.smarttracker.controller;

import com.smarttracker.dto.CreateSettlementRequest;
import com.smarttracker.model.Settlement;
import com.smarttracker.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @GetMapping
    public List<Settlement> listSettlements(@RequestParam(required = false) String groupId) {
        return settlementService.listSettlements(groupId);
    }

    @PostMapping
    public ResponseEntity<Settlement> recordSettlement(@Valid @RequestBody CreateSettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settlementService.recordSettlement(request));
    }
}
