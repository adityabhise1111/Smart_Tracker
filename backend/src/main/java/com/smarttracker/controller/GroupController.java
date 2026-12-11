package com.smarttracker.controller;

import com.smarttracker.dto.AddMemberRequest;
import com.smarttracker.dto.CreateGroupRequest;
import com.smarttracker.dto.GroupOverviewDto;
import com.smarttracker.model.Group;
import com.smarttracker.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<Group> listGroups() {
        return groupService.listGroups();
    }

    @PostMapping
    public ResponseEntity<Group> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(request));
    }

    @PostMapping("/{groupId}/members")
    public Group addMember(@PathVariable String groupId, @Valid @RequestBody AddMemberRequest request) {
        return groupService.addMember(groupId, request.userId());
    }

    @GetMapping("/{groupId}/overview")
    public GroupOverviewDto getGroupOverview(@PathVariable String groupId) {
        return groupService.getGroupOverview(groupId);
    }
}
