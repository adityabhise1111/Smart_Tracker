package com.smarttracker.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.smarttracker.dto.CreateExpenseRequest;
import com.smarttracker.dto.GroupOverviewDto;
import com.smarttracker.dto.ImportReportDto;
import com.smarttracker.dto.SplitInputDto;
import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.Category;
import com.smarttracker.model.Expense;
import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.Group;
import com.smarttracker.model.SplitType;
import com.smarttracker.model.TrackerStore;
import com.smarttracker.model.User;
import com.smarttracker.repository.StorageRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FileIOService {

    private final StorageRepository storageRepository;
    private final GroupService groupService;
    private final ExpenseService expenseService;
    private final ObjectMapper objectMapper;

    public FileIOService(
            StorageRepository storageRepository,
            GroupService groupService,
            ExpenseService expenseService) {
        this.storageRepository = storageRepository;
        this.groupService = groupService;
        this.expenseService = expenseService;
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public byte[] exportGroupExpensesCsv(String groupId) {
        return storageRepository.read(store -> {
            Group group = GroupService.requireGroup(store, groupId);
            List<Expense> expenses = store.getExpenses().stream()
                    .filter(e -> group.getId().equals(e.getGroupId()))
                    .toList();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                         .setHeader("description", "amount", "currency", "category", "paidByEmail", "date", "splitType", "splits")
                         .build())) {

                for (Expense expense : expenses) {
                    String payerEmail = resolveEmail(store.getUsers(), expense.getPaidByUserId());
                    String splitsText = formatSplits(expense, store.getUsers());
                    printer.printRecord(
                            expense.getDescription(),
                            centsToDecimalString(expense.getAmountCents()),
                            expense.getCurrency(),
                            expense.getCategory().name(),
                            payerEmail,
                            expense.getExpenseDate().toString(),
                            expense.getSplitType().name(),
                            splitsText
                    );
                }
                printer.flush();
                return out.toByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to export expenses CSV", e);
            }
        });
    }

    public byte[] exportSimplifiedDebtsCsv(String groupId) {
        return storageRepository.read(store -> {
            GroupOverviewDto overview = groupService.buildGroupOverview(store, groupId);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                         .setHeader("fromUser", "fromEmail", "toUser", "toEmail", "amount")
                         .build())) {

                for (GroupOverviewDto.TransferViewDto t : overview.simplifiedTransfers()) {
                    printer.printRecord(
                            t.fromUserName(),
                            resolveEmail(store.getUsers(), t.fromUserId()),
                            t.toUserName(),
                            resolveEmail(store.getUsers(), t.toUserId()),
                            centsToDecimalString(t.amountCents())
                    );
                }
                printer.flush();
                return out.toByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to export simplified debts CSV", e);
            }
        });
    }

    public byte[] exportGroupJson(String groupId) {
        return storageRepository.read(store -> {
            GroupOverviewDto overview = groupService.buildGroupOverview(store, groupId);
            try {
                return objectMapper.writeValueAsBytes(overview);
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to export group JSON", e);
            }
        });
    }

    public ImportReportDto importExpensesCsv(String groupId, InputStream csvStream) {
        return storageRepository.write(store -> {
            Group group = GroupService.requireGroup(store, groupId);
            List<String> errors = new ArrayList<>();
            int imported = 0;
            int skipped = 0;

            try (InputStreamReader reader = new InputStreamReader(csvStream, StandardCharsets.UTF_8);
                 CSVParser parser = CSVFormat.DEFAULT.builder()
                         .setHeader()
                         .setSkipHeaderRecord(true)
                         .setIgnoreHeaderCase(true)
                         .setTrim(true)
                         .build()
                         .parse(reader)) {

                for (CSVRecord record : parser) {
                    long rowNum = record.getRecordNumber() + 1;
                    try {
                        String description = getRequired(record, "description");
                        long amountCents = decimalToCents(getRequired(record, "amount"));
                        String currency = getOptional(record, "currency", "USD");
                        Category category = parseCategory(getOptional(record, "category", "OTHER"));
                        String payerIdentifier = getFirstPresent(record, "paidByEmail", "paidBy", "paidByUserId");
                        String paidByUserId = resolveMemberId(store, group, payerIdentifier);
                        LocalDate date = parseDate(getOptional(record, "date", LocalDate.now().toString()));
                        SplitType splitType = SplitType.valueOf(getOptional(record, "splitType", "EQUAL").toUpperCase(Locale.ROOT));
                        String splitsRaw = getOptional(record, "splits", "ALL");
                        List<SplitInputDto> splitInputs = parseCsvSplits(store, group, splitType, splitsRaw);

                        expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                                group.getId(),
                                description,
                                amountCents,
                                currency,
                                category,
                                paidByUserId,
                                splitType,
                                splitInputs,
                                date
                        ));
                        imported++;
                    } catch (Exception ex) {
                        skipped++;
                        errors.add("Row " + rowNum + ": " + ex.getMessage());
                    }
                }
            } catch (IOException e) {
                throw new ValidationException("Failed to parse CSV file: " + e.getMessage());
            }

            return new ImportReportDto(imported, skipped, errors);
        });
    }

    public ImportReportDto importExpensesJson(String groupId, InputStream jsonStream) {
        return storageRepository.write(store -> {
            Group group = GroupService.requireGroup(store, groupId);
            List<String> errors = new ArrayList<>();
            int imported = 0;
            int skipped = 0;

            try {
                JsonNode root = objectMapper.readTree(jsonStream);
                JsonNode arrayNode = root.isArray() ? root : root.get("expenses");
                if (arrayNode == null || !arrayNode.isArray()) {
                    throw new ValidationException("JSON must be an array of expenses or contain an 'expenses' array.");
                }

                List<JsonNode> nodes = objectMapper.convertValue(arrayNode, new TypeReference<>() {});
                for (int i = 0; i < nodes.size(); i++) {
                    JsonNode node = nodes.get(i);
                    try {
                        String description = textRequired(node, "description");
                        long amountCents = node.hasNonNull("amountCents")
                                ? node.get("amountCents").asLong()
                                : decimalToCents(textRequired(node, "amount"));
                        String currency = node.hasNonNull("currency") ? node.get("currency").asText() : "USD";
                        Category category = node.hasNonNull("category")
                                ? parseCategory(node.get("category").asText())
                                : Category.OTHER;
                        String payerRaw = firstText(node, "paidByUserId", "paidByEmail", "paidBy");
                        String paidByUserId = resolveMemberId(store, group, payerRaw);
                        String dateStr = firstTextOptional(node, "expenseDate", "date");
                        LocalDate date = dateStr != null ? LocalDate.parse(dateStr) : LocalDate.now();
                        SplitType splitType = node.hasNonNull("splitType")
                                ? SplitType.valueOf(node.get("splitType").asText().toUpperCase(Locale.ROOT))
                                : SplitType.EQUAL;

                        List<SplitInputDto> splitInputs = parseJsonSplits(store, group, node.get("splits"));

                        expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                                group.getId(),
                                description,
                                amountCents,
                                currency,
                                category,
                                paidByUserId,
                                splitType,
                                splitInputs,
                                date
                        ));
                        imported++;
                    } catch (Exception ex) {
                        skipped++;
                        errors.add("Item " + (i + 1) + ": " + ex.getMessage());
                    }
                }
            } catch (IOException e) {
                throw new ValidationException("Failed to parse JSON file: " + e.getMessage());
            }

            return new ImportReportDto(imported, skipped, errors);
        });
    }

    private List<SplitInputDto> parseJsonSplits(TrackerStore store, Group group, JsonNode splitsNode) {
        if (splitsNode == null || !splitsNode.isArray() || splitsNode.isEmpty()) {
            return group.getMemberIds().stream()
                    .map(id -> new SplitInputDto(id, null, null))
                    .toList();
        }
        List<SplitInputDto> result = new ArrayList<>();
        for (JsonNode item : splitsNode) {
            String userRaw = firstText(item, "userId", "email", "user");
            String uid = resolveMemberId(store, group, userRaw);
            Long exactCents = null;
            if (item.hasNonNull("amountCents")) {
                exactCents = item.get("amountCents").asLong();
            } else if (item.hasNonNull("amount")) {
                exactCents = decimalToCents(item.get("amount").asText());
            }
            BigDecimal pct = item.hasNonNull("percentage") ? new BigDecimal(item.get("percentage").asText()) : null;
            result.add(new SplitInputDto(uid, exactCents, pct));
        }
        return result;
    }

    private List<SplitInputDto> parseCsvSplits(TrackerStore store, Group group, SplitType splitType, String raw) {
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("ALL")) {
            return group.getMemberIds().stream()
                    .map(id -> new SplitInputDto(id, null, null))
                    .toList();
        }

        String[] tokens = raw.split(";");
        List<SplitInputDto> result = new ArrayList<>();
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;

            if (splitType == SplitType.EQUAL && !trimmed.contains("=")) {
                String uid = resolveMemberId(store, group, trimmed);
                result.add(new SplitInputDto(uid, null, null));
            } else {
                String[] parts = trimmed.split("=", 2);
                if (parts.length != 2) {
                    throw new ValidationException("Invalid split token '" + trimmed + "'. Expected user=value.");
                }
                String uid = resolveMemberId(store, group, parts[0].trim());
                if (splitType == SplitType.EXACT) {
                    result.add(new SplitInputDto(uid, decimalToCents(parts[1].trim()), null));
                } else if (splitType == SplitType.PERCENTAGE) {
                    result.add(new SplitInputDto(uid, null, new BigDecimal(parts[1].trim())));
                } else {
                    result.add(new SplitInputDto(uid, null, null));
                }
            }
        }
        return result;
    }

    private String formatSplits(Expense expense, Map<String, User> users) {
        List<String> parts = new ArrayList<>();
        for (ExpenseSplit split : expense.getSplits()) {
            String email = resolveEmail(users, split.getUserId());
            switch (expense.getSplitType()) {
                case EQUAL -> parts.add(email);
                case EXACT -> parts.add(email + "=" + centsToDecimalString(split.getAmountCents()));
                case PERCENTAGE -> parts.add(email + "=" + split.getPercentage());
            }
        }
        return String.join(";", parts);
    }

    private String resolveEmail(Map<String, User> users, String userId) {
        User u = users.get(userId);
        return u != null ? u.getEmail() : userId;
    }

    private String resolveMemberId(TrackerStore store, Group group, String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new ValidationException("User identifier cannot be blank.");
        }
        String needle = identifier.trim();
        for (String memberId : group.getMemberIds()) {
            User user = store.getUsers().get(memberId);
            if (memberId.equals(needle)) {
                return memberId;
            }
            if (user != null && (user.getEmail().equalsIgnoreCase(needle) || user.getName().equalsIgnoreCase(needle))) {
                return memberId;
            }
        }
        throw new ValidationException("User '" + needle + "' is not a member of group '" + group.getName() + "'.");
    }

    private String getRequired(CSVRecord record, String column) {
        if (!record.isMapped(column) || record.get(column).isBlank()) {
            throw new ValidationException("Missing required column: " + column);
        }
        return record.get(column).trim();
    }

    private String getOptional(CSVRecord record, String column, String fallback) {
        if (!record.isMapped(column) || record.get(column).isBlank()) {
            return fallback;
        }
        return record.get(column).trim();
    }

    private String getFirstPresent(CSVRecord record, String... columns) {
        for (String col : columns) {
            if (record.isMapped(col) && !record.get(col).isBlank()) {
                return record.get(col).trim();
            }
        }
        throw new ValidationException("Missing required payer column (paidByEmail / paidBy).");
    }

    private String textRequired(JsonNode node, String field) {
        if (!node.hasNonNull(field) || node.get(field).asText().isBlank()) {
            throw new ValidationException("Missing required field: " + field);
        }
        return node.get(field).asText().trim();
    }

    private String firstText(JsonNode node, String... fields) {
        String val = firstTextOptional(node, fields);
        if (val == null) {
            throw new ValidationException("Missing required user reference field.");
        }
        return val;
    }

    private String firstTextOptional(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node.hasNonNull(f) && !node.get(f).asText().isBlank()) {
                return node.get(f).asText().trim();
            }
        }
        return null;
    }

    private Category parseCategory(String raw) {
        try {
            return Category.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Category.OTHER;
        }
    }

    private LocalDate parseDate(String raw) {
        return LocalDate.parse(raw.trim());
    }

    public static long decimalToCents(String raw) {
        try {
            BigDecimal bd = new BigDecimal(raw.trim());
            return bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (Exception e) {
            throw new ValidationException("Invalid monetary amount: " + raw);
        }
    }

    public static String centsToDecimalString(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
