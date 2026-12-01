package com.catalogo.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.catalogo.admin.dto.AdminDashboardResponse;
import com.catalogo.admin.service.AdminDashboardService;

/** Primeira tela do painel: indicadores, leads mais quentes e gráficos. */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    public AdminDashboardController(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** Tudo do dashboard numa resposta só (uma ida ao servidor para montar a tela). */
    @GetMapping
    public AdminDashboardResponse get() {
        return dashboardService.dashboard();
    }
}
