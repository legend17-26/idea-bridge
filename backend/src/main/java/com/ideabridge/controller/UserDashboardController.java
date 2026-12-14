package com.ideabridge.controller;

import com.ideabridge.dto.UserDashboardResponse;
import com.ideabridge.service.UserDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class UserDashboardController {

    private final UserDashboardService userDashboardService;

    public UserDashboardController(UserDashboardService userDashboardService) {
        this.userDashboardService = userDashboardService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserDashboardResponse> getMyDashboard(Authentication authentication) {
        return ResponseEntity.ok(userDashboardService.getDashboardForUser(authentication.getName()));
    }
}
