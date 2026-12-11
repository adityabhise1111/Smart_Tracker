package com.smarttracker.service;

import com.smarttracker.algorithm.DebtSimplifier;
import com.smarttracker.algorithm.SimplificationResult;
import com.smarttracker.dto.CreateGroupRequest;
import com.smarttracker.dto.GroupOverviewDto;
import com.smarttracker.exception.ResourceNotFoundException;
import com.smarttracker.model.Category;
import com.smarttracker.model.DebtTransfer;
import com.smarttracker.model.Expense;
import com.smarttracker.model.Group;
import com.smarttracker.model.Settlement;
import com.smarttracker.model.TrackerStore;
import com.smarttracker.model.User;
import com.smarttracker.repository.StorageRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class GroupService {

    private final StorageRepository storageRepository;
    private final DebtSimplifier debtSimplifier;
    private final AnalyticsService analyticsService;

    public GroupService(
            StorageRepository storageRepository,
            DebtSimplifier debtSimplifier,
            AnalyticsService analyticsService) {
        this.storageRepository = storageRepository;
        this.debtSimplifier = debtSimplifier;
        this.analyticsService = analyticsService;
    }

    public List<Group> listGroups() {
        return storageRepository.read(store -> store.getGroups().values().stream()
                .sorted(Comparator.comparing(Group::getCreatedAt).reversed())
                .toList());
    }

    public Group createGroup(CreateGroupRequest request) {
        return storageRepository.write(store -> {
            Set<String> validMembers = new LinkedHashSet<>();
            if (request.memberIds() != null) {
                for (String memberId : request.memberIds()) {
                    if (!store.getUsers().containsKey(memberId)) {
                        throw new ResourceNotFoundException("User not found: " + memberId);
                    }
                    validMembers.add(memberId);
                }
            }

            String id = "grp_" + UUID.randomUUID().toString().substring(0, 8);
            Group group = new Group(
                    id,
                    request.name().trim(),
                    request.description() != null ? request.description().trim() : "",
                    new ArrayList<>(validMembers),
                    Instant.now()
            );
            store.getGroups().put(id, group);
            return group;
        });
    }

    public Group addMember(String groupId, String userId) {
        return storageRepository.write(store -> {
            Group group = requireGroup(store, groupId);
            if (!store.getUsers().containsKey(userId)) {
                throw new ResourceNotFoundException("User not found: " + userId);
            }
            if (!group.getMemberIds().contains(userId)) {
                group.getMemberIds().add(userId);
            }
            return group;
        });
    }

    public GroupOverviewDto getGroupOverview(String groupId) {
        return storageRepository.read(store -> buildGroupOverview(store, groupId));
    }

    public GroupOverviewDto buildGroupOverview(TrackerStore store, String groupId) {
        Group group = requireGroup(store, groupId);
        List<User> members = group.getMemberIds().stream()
                .map(id -> store.getUsers().get(id))
                .filter(Objects::nonNull)
                .toList();

        List<Expense> expenses = store.getExpenses().stream()
                .filter(e -> groupId.equals(e.getGroupId()))
                .sorted(Comparator.comparing(Expense::getExpenseDate).reversed()
                        .thenComparing(Expense::getCreatedAt).reversed())
                .toList();

        List<Settlement> settlements = store.getSettlements().stream()
                .filter(s -> groupId.equals(s.getGroupId()))
                .sorted(Comparator.comparing(Settlement::getSettledAt).reversed())
                .toList();

        SimplificationResult simplification = debtSimplifier.simplify(
                group.getMemberIds(),
                expenses,
                settlements
        );

        Map<String, User> usersById = store.getUsers();
        List<GroupOverviewDto.TransferViewDto> rawViews = toTransferViews(simplification.rawPairwiseDebts(), usersById);
        List<GroupOverviewDto.TransferViewDto> simplifiedViews = toTransferViews(simplification.simplifiedTransfers(), usersById);

        long totalSpent = expenses.stream().mapToLong(Expense::getAmountCents).sum();
        Map<Category, Long> categoryTotals = analyticsService.computeCategoryTotals(expenses);
        List<GroupOverviewDto.SpenderSummaryDto> topSpenders = analyticsService.computeTopSpenders(expenses, usersById);

        return new GroupOverviewDto(
                group,
                members,
                expenses,
                settlements,
                simplification.netBalances(),
                rawViews,
                simplifiedViews,
                simplification.rawTransactionCount(),
                simplification.simplifiedTransactionCount(),
                simplification.transactionsSaved(),
                totalSpent,
                categoryTotals,
                topSpenders
        );
    }

    private List<GroupOverviewDto.TransferViewDto> toTransferViews(
            List<DebtTransfer> transfers,
            Map<String, User> usersById) {
        return transfers.stream()
                .map(t -> new GroupOverviewDto.TransferViewDto(
                        t.fromUserId(),
                        resolveUserName(usersById, t.fromUserId()),
                        t.toUserId(),
                        resolveUserName(usersById, t.toUserId()),
                        t.amountCents()
                ))
                .toList();
    }

    private String resolveUserName(Map<String, User> usersById, String userId) {
        User u = usersById.get(userId);
        return u != null ? u.getName() : userId;
    }

    public static Group requireGroup(TrackerStore store, String groupId) {
        Group group = store.getGroups().get(groupId);
        if (group == null) {
            throw new ResourceNotFoundException("Group not found: " + groupId);
        }
        return group;
    }
}
