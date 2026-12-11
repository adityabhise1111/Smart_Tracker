package com.smarttracker.controller;

import com.smarttracker.model.Group;
import com.smarttracker.service.DemoDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final DemoDataService demoDataService;

    public DemoController(DemoDataService demoDataService) {
        this.demoDataService = demoDataService;
    }

    @PostMapping("/seed")
    public Group seedDemo() {
        return demoDataService.seedDemoData();
    }

    @PostMapping("/reset")
    public ResponseEntity<Void> resetAll() {
        demoDataService.resetAllData();
        return ResponseEntity.noContent().build();
    }
}
