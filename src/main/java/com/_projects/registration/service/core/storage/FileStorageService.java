package com._projects.registration.service.core.storage;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Excel imports
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.util.CellRangeAddress;

import com._projects.registration.dto.core.StatDetailDTO;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.List;


@Service
public class FileStorageService {
    @Value("${minio.bucket-name}")
    private String bucketName;

    private final MinioClient minioClient;

    @Autowired
    public FileStorageService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    public String saveFile(MultipartFile file, Long userId, String documentType) {
        try {
            String cleanFileName = documentType + "/user_" + userId + "/" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(cleanFileName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );
            return cleanFileName;
        } catch (Exception e) {
            throw new RuntimeException("Error while saving file to MinIO storage", e);
        }
    }

    public Resource getFileAsResource(String filePath) {
        try {
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .build()
            );
            return new InputStreamResource(inputStream);
        } catch (Exception e) {
            throw new RuntimeException("Error while reading file from MinIO storage: " + filePath, e);
        }
    }

    /**
     * Generate and save Excel file with session summary statistics
     */
    public String generateSessionSummaryExcel(List<StatDetailDTO> sessionStats, String exportedBy) {
        try {
            // Utilisation de java.io.ByteArrayOutputStream au lieu de org.apache.commons.io.output.UnsynchronizedByteArrayOutputStream
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            Workbook workbook = new XSSFWorkbook();
            
            // Create session summary sheet
            Sheet summarySheet = workbook.createSheet("Session Summary");
            createSessionSummarySheet(summarySheet, sessionStats, workbook);
            
            workbook.write(baos);
            workbook.close();
            
            // Save to MinIO
            String fileName = "exports/session_summary_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
            java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(baos.toByteArray());
            
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(bais, baos.size(), -1)
                            .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                            .build()
            );
            
            return fileName;
        } catch (Exception e) {
            e.printStackTrace(); // Afficher la trace complète pour le débogage
            throw new RuntimeException("Error generating session summary Excel file: " + e.getMessage(), e);
        }
    }

    /**
     * Generate and save Excel file with detailed application records
     */
    public String generateDetailedApplicationsExcel(StatDetailDTO sessionDetail, String exportedBy) {
        try {
            // Utilisation de java.io.ByteArrayOutputStream au lieu de org.apache.commons.io.output.UnsynchronizedByteArrayOutputStream
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            Workbook workbook = new XSSFWorkbook();
            
            // Create detailed applications sheet
            Sheet detailSheet = workbook.createSheet("Application Details");
            createDetailedApplicationsSheet(detailSheet, sessionDetail, workbook);
            
            workbook.write(baos);
            workbook.close();
            
            // Save to MinIO
            String fileName = "exports/application_details_" + sessionDetail.getSessionName().replaceAll("\\s+", "_") + "_" + 
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
            java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(baos.toByteArray());
            
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(bais, baos.size(), -1)
                            .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                            .build()
            );
            
            return fileName;
        } catch (Exception e) {
            e.printStackTrace(); // Afficher la trace complète pour le débogage
            throw new RuntimeException("Error generating detailed applications Excel file: " + e.getMessage(), e);
        }
    }

    /**
     * Generate and save comprehensive Excel file with both summary and details
     */
    public String generateComprehensiveExcel(List<StatDetailDTO> sessionStats, String exportedBy) {
        try {
            // Utilisation de java.io.ByteArrayOutputStream au lieu de org.apache.commons.io.output.UnsynchronizedByteArrayOutputStream
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            Workbook workbook = new XSSFWorkbook();
            
            // Create session summary sheet
            Sheet summarySheet = workbook.createSheet("Session Summary");
            createSessionSummarySheet(summarySheet, sessionStats, workbook);
            
            // Create detailed sheets for each session
            for (StatDetailDTO sessionDetail : sessionStats) {
                if (sessionDetail.getApplications() != null && !sessionDetail.getApplications().isEmpty()) {
                    String sheetName = "Details_" + sessionDetail.getSessionName().replaceAll("[\\s\\-/]", "_");
                    if (sheetName.length() > 31) {
                        sheetName = sheetName.substring(0, 31);
                    }
                    Sheet detailSheet = workbook.createSheet(sheetName);
                    createDetailedApplicationsSheet(detailSheet, sessionDetail, workbook);
                }
            }
            
            workbook.write(baos);
            workbook.close();
            
            // Save to MinIO
            String fileName = "exports/comprehensive_report_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
            java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(baos.toByteArray());
            
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(bais, baos.size(), -1)
                            .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                            .build()
            );
            
            return fileName;
        } catch (Exception e) {
            e.printStackTrace(); // Afficher la trace complète pour le débogage
            throw new RuntimeException("Error generating comprehensive Excel file: " + e.getMessage(), e);
        }
    }

    private void createSessionSummarySheet(Sheet sheet, List<StatDetailDTO> sessionStats, Workbook workbook) {
        // Create styles
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle currencyStyle = createCurrencyStyle(workbook);
        CellStyle percentStyle = createPercentStyle(workbook);
        CellStyle dateStyle = createDateStyle(workbook);
        
        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Session", "Session Year", "Nb Dossiers", "Montant Attendu", "Montant Reçu", "Taux Rejet", "Date Export"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Create data rows
        int rowNum = 1;
        LocalDateTime exportDate = LocalDateTime.now();
        
        for (StatDetailDTO stat : sessionStats) {
            Row row = sheet.createRow(rowNum++);
            
            row.createCell(0).setCellValue(stat.getSessionName());
            row.createCell(1).setCellValue(stat.getSessionYear());
            row.createCell(2).setCellValue(stat.getApplicationCount());
            
            // Expected Amount
            Cell expectedAmountCell = row.createCell(3);
            if (stat.getExpectedAmount() != null) {
                expectedAmountCell.setCellValue(stat.getExpectedAmount().doubleValue());
                expectedAmountCell.setCellStyle(currencyStyle);
            }
            
            // Received Amount
            Cell receivedAmountCell = row.createCell(4);
            if (stat.getReceivedAmount() != null) {
                receivedAmountCell.setCellValue(stat.getReceivedAmount().doubleValue());
                receivedAmountCell.setCellStyle(currencyStyle);
            }
            
            // Rejection Rate
            Cell rejectionRateCell = row.createCell(5);
            if (stat.getRejectionRate() != null) {
                // La valeur est déjà en décimal (ex: 0.12 pour 12%), pas besoin de diviser par 100
                rejectionRateCell.setCellValue(stat.getRejectionRate().doubleValue());
                rejectionRateCell.setCellStyle(percentStyle);
            }
            
            // Export Date
            Cell exportDateCell = row.createCell(6);
            exportDateCell.setCellValue(java.time.LocalDate.now());
            exportDateCell.setCellStyle(dateStyle);
        }
        
        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createDetailedApplicationsSheet(Sheet sheet, StatDetailDTO sessionDetail, Workbook workbook) {
        // Create styles
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle currencyStyle = createCurrencyStyle(workbook);
        CellStyle dateStyle = createDateStyle(workbook);
        
        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Application ID", "User ID", "First Name", "Last Name", "Email", "Application Status", 
                           "Payment Status", "Payment Amount", "Payment Date", "Registration Fee"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Create data rows
        int rowNum = 1;
        if (sessionDetail.getApplications() != null) {
            for (StatDetailDTO.ApplicationPaymentDTO app : sessionDetail.getApplications()) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(app.getApplicationId());
                row.createCell(1).setCellValue(app.getUserId());
                row.createCell(2).setCellValue(app.getUserFirstName());
                row.createCell(3).setCellValue(app.getUserLastName());
                row.createCell(4).setCellValue(app.getUserEmail());
                row.createCell(5).setCellValue(app.getApplicationStatus());
                row.createCell(6).setCellValue(app.getPaymentStatus());
                
                // Payment Amount
                Cell paymentAmountCell = row.createCell(7);
                if (app.getPaymentAmount() != null) {
                    paymentAmountCell.setCellValue(app.getPaymentAmount().doubleValue());
                    paymentAmountCell.setCellStyle(currencyStyle);
                }
                
                // Payment Date
                Cell paymentDateCell = row.createCell(8);
                if (app.getPaymentDate() != null) {
                    paymentDateCell.setCellValue(app.getPaymentDate());
                    paymentDateCell.setCellStyle(dateStyle);
                }
                
                // Registration Fee
                Cell registrationFeeCell = row.createCell(9);
                if (sessionDetail.getRegistrationFee() != null) {
                    registrationFeeCell.setCellValue(sessionDetail.getRegistrationFee().doubleValue());
                    registrationFeeCell.setCellStyle(currencyStyle);
                }
            }
        }
        
        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createCurrencyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0.00 \"FCFA\""));
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        return style;
    }

    private CellStyle createPercentStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat("0%"));
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        return style;
    }

    private CellStyle createDateStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        CreationHelper createHelper = workbook.getCreationHelper();
        style.setDataFormat(createHelper.createDataFormat().getFormat("yyyy-MM-dd"));
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        return style;
    }
}