package com.restaurant.controller;

import com.restaurant.dto.response.EmployeeAnalysisDto;
import com.restaurant.model.User;
import com.restaurant.service.EmployeeAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeAnalysisController {

    private final EmployeeAnalysisService employeeAnalysisService;

    @GetMapping
    public ResponseEntity<List<EmployeeAnalysisDto>> getAllEmployees() {
        List<EmployeeAnalysisDto> analysis = employeeAnalysisService.analyzeAllEmployees();
        return ResponseEntity.ok(analysis);
    }

    @GetMapping("/analysis")
    public ResponseEntity<List<EmployeeAnalysisDto>> getAllEmployeeAnalysis() {
        List<EmployeeAnalysisDto> analysis = employeeAnalysisService.analyzeAllEmployees();
        return ResponseEntity.ok(analysis);
    }

    @GetMapping("/analysis/{employeeId}")
    public ResponseEntity<EmployeeAnalysisDto> getEmployeeAnalysis(@PathVariable Long employeeId) {
        EmployeeAnalysisDto analysis = employeeAnalysisService.analyzeEmployee(employeeId);
        return ResponseEntity.ok(analysis);
    }

    @GetMapping("/by-role/{role}")
    public ResponseEntity<Page<User>> getEmployeesByRole(
            @PathVariable String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "username") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<User> employees = employeeAnalysisService.getEmployeesByRole(role, pageable);
        return ResponseEntity.ok(employees);
    }
}
