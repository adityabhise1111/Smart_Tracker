package com.smarttracker.service;

import com.smarttracker.dto.CreateSettlementRequest;
import com.smarttracker.exception.ResourceNotFoundException;
import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.Group;
import com.smarttracker.model.Settlement;
import com.smarttracker.repository.StorageRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class SettlementService {

    private final StorageRepository storageRepository;

    public SettlementService(StorageRepository storageRepository) {
        this.storageRepository = storageRepository;
    }

    public List<Settlement> listSettlements(String groupId) {
        return storageRepository.read(store -> store.getSettlements().stream()
                .filter(s -> groupId == null || groupId.isBlank() || groupId.equals(s.getGroupId()))
                .sorted(Comparator.comparing(Settlement::getSettledAt).reversed())
                .toList());
    }

    public Settlement recordSettlement(CreateSettlementRequest request) {
        if (request.fromUserId().equals(request.toUserId())) {
            throw new ValidationException("Settlement payer and recipient cannot be the same user.");
        }

        return storageRepository.write(store -> {
            Group group = GroupService.requireGroup(store, request.groupId());
            if (!group.getMemberIds().contains(request.fromUserId()) || !group.getMemberIds().contains(request.toUserId())) {
                throw new ValidationException("Both settlement users must belong to the group.");
            }
            if (!store.getUsers().containsKey(request.fromUserId()) || !store.getUsers().containsKey(request.toUserId())) {
                throw new ResourceNotFoundException("Settlement user not found.");
            }

            Settlement settlement = new Settlement(
                    "stl_" + UUID.randomUUID().toString().substring(0, 8),
                    group.getId(),
                    request.fromUserId(),
                    request.toUserId(),
                    request.amountCents(),
                    request.note() != null ? request.note().trim() : "Settled via Smart Tracker",
                    Instant.now()
            );
            store.getSettlements().add(settlement);
            return settlement;
        });
    }
}
