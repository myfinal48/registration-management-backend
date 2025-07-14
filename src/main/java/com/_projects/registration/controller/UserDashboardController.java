package com._projects.registration.controller;

import com._projects.registration.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.prefix}/user/dashboard") // change "user" in endpoint depending on role
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')") // Ensure only USER can access
public class UserDashboardController {

    private final DashboardService dashboardService;

}