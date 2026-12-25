package com.cafepos.demo.report;

import com.cafepos.demo.report.dto.ReportDashboardResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    public ReportDashboardResponse getDashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "false") boolean closedOnly,
            @RequestParam(defaultValue = "10") int limit) {
        return reportService.getDashboard(from, to, closedOnly, limit);
    }

    @GetMapping("/export/orders.csv")
    public ResponseEntity<byte[]> exportOrders(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "false") boolean closedOnly) {
        byte[] bytes = reportService.exportOrdersCsv(from, to, closedOnly);
        String filename = "orders-" + from + "_" + to + ".csv";
        return csvResponse(bytes, filename);
    }

    @GetMapping("/export/top-drinks.csv")
    public ResponseEntity<byte[]> exportTopDrinks(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "false") boolean closedOnly) {
        byte[] bytes = reportService.exportTopDrinksCsv(from, to, closedOnly);
        String filename = "top-drinks-" + from + "_" + to + ".csv";
        return csvResponse(bytes, filename);
    }

    private ResponseEntity<byte[]> csvResponse(byte[] bytes, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
