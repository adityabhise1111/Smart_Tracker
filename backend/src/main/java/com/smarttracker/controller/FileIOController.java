package com.smarttracker.controller;

import com.smarttracker.dto.ImportReportDto;
import com.smarttracker.exception.ValidationException;
import com.smarttracker.service.FileIOService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/io")
public class FileIOController {

    private final FileIOService fileIOService;

    public FileIOController(FileIOService fileIOService) {
        this.fileIOService = fileIOService;
    }

    @GetMapping("/groups/{groupId}/expenses.csv")
    public ResponseEntity<byte[]> exportExpensesCsv(@PathVariable String groupId) {
        byte[] csv = fileIOService.exportGroupExpensesCsv(groupId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + groupId + "-expenses.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/groups/{groupId}/debts.csv")
    public ResponseEntity<byte[]> exportSimplifiedDebtsCsv(@PathVariable String groupId) {
        byte[] csv = fileIOService.exportSimplifiedDebtsCsv(groupId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + groupId + "-simplified-debts.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/groups/{groupId}/report.json")
    public ResponseEntity<byte[]> exportGroupJson(@PathVariable String groupId) {
        byte[] json = fileIOService.exportGroupJson(groupId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + groupId + "-report.json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
    }

    @PostMapping(value = "/groups/{groupId}/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportReportDto importExpensesCsv(
            @PathVariable String groupId,
            @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ValidationException("Uploaded CSV file is empty.");
        }
        try {
            return fileIOService.importExpensesCsv(groupId, file.getInputStream());
        } catch (IOException e) {
            throw new ValidationException("Failed to read uploaded CSV file.");
        }
    }

    @PostMapping(value = "/groups/{groupId}/import/json", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportReportDto importExpensesJson(
            @PathVariable String groupId,
            @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ValidationException("Uploaded JSON file is empty.");
        }
        try {
            return fileIOService.importExpensesJson(groupId, file.getInputStream());
        } catch (IOException e) {
            throw new ValidationException("Failed to read uploaded JSON file.");
        }
    }
}
