package com.cafepos.demo.controller;

// File: controller/ShiftController.java
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.cafepos.demo.dto.CloseShiftRequest;
import com.cafepos.demo.dto.OpenShiftRequest;
import com.cafepos.demo.dto.ShiftReportResponse;
import com.cafepos.demo.dto.ShiftResponse;
import com.cafepos.demo.entity.ShiftType;
import com.cafepos.demo.service.ShiftService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @PostMapping("/open")
    @ResponseStatus(HttpStatus.CREATED)
    public ShiftResponse openShift(@Valid @RequestBody OpenShiftRequest request) {
        return shiftService.openShift(request);
    }

    @GetMapping("/current")
    public ShiftResponse getCurrentShift() {
        return shiftService.getCurrentOpenShift();
    }

    @PostMapping("/{id}/close")
    public ShiftReportResponse closeShift(
            @PathVariable Long id,
            @Valid @RequestBody CloseShiftRequest request) {
        return shiftService.closeShift(id, request);
    }

    @GetMapping
    public List<ShiftResponse> getHistory(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) ShiftType shiftType) {
        return shiftService.getHistory(date, shiftType);
    }

    @GetMapping("/{id}/report")
    public ShiftReportResponse getReport(@PathVariable Long id) {
        return shiftService.getReport(id);
    }
}
