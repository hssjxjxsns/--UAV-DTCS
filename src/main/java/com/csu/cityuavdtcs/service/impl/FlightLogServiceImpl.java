package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.dto.FlightLogDetailDTO;
import com.csu.cityuavdtcs.entity.FlightLog;
import com.csu.cityuavdtcs.mapper.FlightLogMapper;
import com.csu.cityuavdtcs.service.FlightLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class FlightLogServiceImpl implements FlightLogService {
    private final FlightLogMapper logMapper;

    public FlightLogServiceImpl(FlightLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    @Override
    public FlightLog create(FlightLog log) {
        logMapper.insert(log);
        return log;
    }

    @Override
    public FlightLog getById(Long id) {
        return logMapper.selectById(id);
    }

    @Override
    public List<FlightLog> getByTaskId(Long taskId) {
        return logMapper.selectByTaskId(taskId);
    }

    @Override
    public List<FlightLog> getByAircraftId(Long aircraftId) {
        return logMapper.selectByAircraftId(aircraftId);
    }

    @Override
    public List<FlightLog> getByPilotId(Long pilotId) {
        return logMapper.selectByPilotId(pilotId);
    }

    @Override
    public List<FlightLog> list(FlightLog log) {
        return logMapper.selectList(log);
    }

    @Override
    public List<FlightLogDetailDTO> getDetailList(String startDate, String endDate, String keyword) {
        List<FlightLogDetailDTO> logs = logMapper.selectDetailList();
        
        // 按时间范围筛选
        if (startDate != null && !startDate.isEmpty() || endDate != null && !endDate.isEmpty()) {
            final String start = startDate;
            final String end = endDate;
            logs = logs.stream()
                .filter(log -> {
                    if (log.getStartTime() == null) return false;
                    String logDate = log.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    boolean match = true;
                    if (start != null && !start.isEmpty() && logDate.compareTo(start) < 0) {
                        match = false;
                    }
                    if (end != null && !end.isEmpty() && logDate.compareTo(end) > 0) {
                        match = false;
                    }
                    return match;
                })
                .toList();
        }
        
        // 按关键词搜索（任务编号或飞行器名称）
        if (keyword != null && !keyword.isEmpty()) {
            final String kw = keyword.toLowerCase();
            logs = logs.stream()
                .filter(log -> {
                    boolean match = false;
                    if (log.getTaskNo() != null && log.getTaskNo().toLowerCase().contains(kw)) {
                        match = true;
                    }
                    if (log.getTaskName() != null && log.getTaskName().toLowerCase().contains(kw)) {
                        match = true;
                    }
                    if (log.getAircraftName() != null && log.getAircraftName().toLowerCase().contains(kw)) {
                        match = true;
                    }
                    return match;
                })
                .toList();
        }
        
        return logs;
    }

    @Override
    public Map<String, Object> getDetailPage(int page, int size, String startDate, String endDate, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        
        // 获取所有数据并筛选
        List<FlightLogDetailDTO> allLogs = getDetailList(startDate, endDate, keyword);
        Long total = (long) allLogs.size();
        
        // 分页
        int fromIndex = offset;
        int toIndex = Math.min(offset + safeSize, allLogs.size());
        List<FlightLogDetailDTO> list = allLogs.subList(fromIndex, toIndex);
        
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    public void exportToExcel(HttpServletResponse response, String startDate, String endDate) throws Exception {
        List<FlightLogDetailDTO> logs = logMapper.selectDetailList();

        // 按时间范围筛选
        if (startDate != null && !startDate.isEmpty() || endDate != null && !endDate.isEmpty()) {
            final String start = startDate;
            final String end = endDate;
            logs = logs.stream()
                .filter(log -> {
                    if (log.getStartTime() == null) return false;
                    String logDate = log.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    boolean match = true;
                    if (start != null && !start.isEmpty() && logDate.compareTo(start) < 0) {
                        match = false;
                    }
                    if (end != null && !end.isEmpty() && logDate.compareTo(end) > 0) {
                        match = false;
                    }
                    return match;
                })
                .toList();
        }

        if (logs == null || logs.isEmpty()) {
            throw new RuntimeException("未找到选中的飞行日志数据");
        }
        
        // 创建工作簿
        Workbook workbook = new XSSFWorkbook();
        
        try {
            Sheet sheet = workbook.createSheet("飞行日志");
            
            // 创建表头样式
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            
            // 创建数据样式
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setAlignment(HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            
            // 创建标题行（第0行）
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            String title = "飞行日志导出数据 - 导出时间：" +
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(java.time.LocalDateTime.now());
            if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                title += " - 筛选日期范围：" + startDate + " 至 " + endDate;
            }
            titleCell.setCellValue(title);
            
            // 设置标题样式
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleCell.setCellStyle(titleStyle);
            
            // 合并标题单元格（合并前19列）
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 18));
            
            // 创建表头（第1行）
            Row headerRow = sheet.createRow(1);
            String[] headers = {
                "序号", "任务编号", "任务名称", "飞行器", "飞手", "起飞时间", "降落时间",
                "飞行时长(分钟)", "飞行距离(km)", "最大高度(m)", "平均速度(km/h)", "电池使用率(%)",
                "空域形状", "空域中心经度", "空域中心纬度", "空域半径(m)", "空域点数据", "状态", "备注"
            };
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // 填充数据（从第2行开始）
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < logs.size(); i++) {
                FlightLogDetailDTO log = logs.get(i);
                Row row = sheet.createRow(i + 2);
                
                createCell(row, 0, i + 1, dataStyle);
                createCell(row, 1, log.getTaskNo(), dataStyle);
                createCell(row, 2, log.getTaskName(), dataStyle);
                createCell(row, 3, log.getAircraftName(), dataStyle);
                createCell(row, 4, log.getPilotName(), dataStyle);
                createCell(row, 5, log.getStartTime() != null ? log.getStartTime().format(dtf) : "-", dataStyle);
                createCell(row, 6, log.getEndTime() != null ? log.getEndTime().format(dtf) : "-", dataStyle);
                createCell(row, 7, log.getFlightDuration(), dataStyle);
                createCell(row, 8, log.getFlightDistance(), dataStyle);
                createCell(row, 9, log.getMaxAltitude(), dataStyle);
                createCell(row, 10, log.getAvgSpeed(), dataStyle);
                createCell(row, 11, log.getBatteryUsage(), dataStyle);
                createCell(row, 12, getAirspaceShapeText(log.getAirspaceShape()), dataStyle);
                createCell(row, 13, log.getAirspaceLng(), dataStyle);
                createCell(row, 14, log.getAirspaceLat(), dataStyle);
                createCell(row, 15, log.getAirspaceRadius(), dataStyle);
                createCell(row, 16, log.getAirspacePoints(), dataStyle);
                createCell(row, 17, getStatusText(log.getStatus()), dataStyle);
                createCell(row, 18, log.getRemarks(), dataStyle);
            }
            
            // 自动调整列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                int width = sheet.getColumnWidth(i);
                sheet.setColumnWidth(i, Math.min(width + 1000, 20000));
            }
            
            // 设置响应头
            response.reset();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            
            // 修复文件名乱码问题 - 使用RFC 5987标准格式
            // 文件名格式: 飞行日志+首条任务名称+等+今天日期
            String today = DateTimeFormatter.ofPattern("yyyyMMdd").format(java.time.LocalDate.now());
            String firstTaskName = logs.isEmpty() ? "" : (logs.get(0).getTaskName() != null ? logs.get(0).getTaskName() : "");
            // 清理文件名中的特殊字符
            firstTaskName = firstTaskName.replaceAll("[\\\\/:*?\"<>|]", "_");
            String fileName = "飞行日志_" + firstTaskName + "等_" + today + ".xlsx";
            String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
            
            // 写入输出流
            OutputStream out = response.getOutputStream();
            workbook.write(out);
            out.flush();
            out.close();
        } finally {
            workbook.close();
        }
    }
    
    private void createCell(Row row, int column, Object value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value == null) {
            cell.setCellValue("-");
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else {
            cell.setCellValue(value.toString());
        }
        cell.setCellStyle(style);
    }
    
    private String getAirspaceShapeText(String shape) {
        if (shape == null) return "-";
        switch (shape) {
            case "circle": return "圆形";
            case "polygon": return "多边形";
            default: return shape;
        }
    }
    
    private String getStatusText(String status) {
        if (status == null) return "-";
        switch (status) {
            case "COMPLETED": return "已完成";
            case "IN_PROGRESS": return "进行中";
            case "CANCELLED": return "已取消";
            default: return status;
        }
    }

    @Override
    public void exportSelectedToExcel(HttpServletResponse response, String ids) throws Exception {
        // 解析ID列表
        java.util.List<Long> idList = new java.util.ArrayList<>();
        String[] idArray = ids.split(",");
        for (String idStr : idArray) {
            try {
                idList.add(Long.parseLong(idStr.trim()));
            } catch (NumberFormatException e) {
                // 忽略无效的ID
            }
        }

        // 获取所有日志并按ID筛选
        List<FlightLogDetailDTO> allLogs = logMapper.selectDetailList();
        List<FlightLogDetailDTO> logs = allLogs.stream()
            .filter(log -> idList.contains(log.getId()))
            .toList();

        if (logs == null || logs.isEmpty()) {
            throw new RuntimeException("未找到选中的飞行日志数据");
        }

        // 创建工作簿
        Workbook workbook = new XSSFWorkbook();

        try {
            Sheet sheet = workbook.createSheet("飞行日志");

            // 创建表头样式
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            // 创建数据样式
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setAlignment(HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            // 创建标题行（第0行）
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            String title = "飞行日志导出数据 - 导出时间：" +
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(java.time.LocalDateTime.now()) +
                " - 已选择 " + logs.size() + " 条记录";
            titleCell.setCellValue(title);

            // 设置标题样式
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleCell.setCellStyle(titleStyle);

            // 合并标题单元格（合并前19列）
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 18));

            // 创建表头（第1行）
            Row headerRow = sheet.createRow(1);
            String[] headers = {
                "序号", "任务编号", "任务名称", "飞行器", "飞手", "起飞时间", "降落时间",
                "飞行时长(分钟)", "飞行距离(km)", "最大高度(m)", "平均速度(km/h)", "电池使用率(%)",
                "空域形状", "空域中心经度", "空域中心纬度", "空域半径(m)", "空域点数据", "状态", "备注"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // 填充数据（从第2行开始）
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < logs.size(); i++) {
                FlightLogDetailDTO log = logs.get(i);
                Row row = sheet.createRow(i + 2);

                createCell(row, 0, i + 1, dataStyle);
                createCell(row, 1, log.getTaskNo(), dataStyle);
                createCell(row, 2, log.getTaskName(), dataStyle);
                createCell(row, 3, log.getAircraftName(), dataStyle);
                createCell(row, 4, log.getPilotName(), dataStyle);
                createCell(row, 5, log.getStartTime() != null ? dtf.format(log.getStartTime()) : "-", dataStyle);
                createCell(row, 6, log.getEndTime() != null ? dtf.format(log.getEndTime()) : "-", dataStyle);
                createCell(row, 7, log.getFlightDuration(), dataStyle);
                createCell(row, 8, log.getFlightDistance(), dataStyle);
                createCell(row, 9, log.getMaxAltitude(), dataStyle);
                createCell(row, 10, log.getAvgSpeed(), dataStyle);
                createCell(row, 11, log.getBatteryUsage(), dataStyle);
                createCell(row, 12, getAirspaceShapeText(log.getAirspaceShape()), dataStyle);
                createCell(row, 13, log.getAirspaceLng(), dataStyle);
                createCell(row, 14, log.getAirspaceLat(), dataStyle);
                createCell(row, 15, log.getAirspaceRadius(), dataStyle);
                createCell(row, 16, log.getAirspacePoints(), dataStyle);
                createCell(row, 17, getStatusText(log.getStatus()), dataStyle);
                createCell(row, 18, log.getRemarks(), dataStyle);
            }

            // 自动调整列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // 设置响应头
            response.reset();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");

            // 修复文件名乱码问题 - 使用RFC 5987标准格式
            // 文件名格式: 飞行日志+首条任务名称+等+今天日期
            String today = DateTimeFormatter.ofPattern("yyyyMMdd").format(java.time.LocalDate.now());
            String firstTaskName = logs.isEmpty() ? "" : (logs.get(0).getTaskName() != null ? logs.get(0).getTaskName() : "");
            // 清理文件名中的特殊字符
            firstTaskName = firstTaskName.replaceAll("[\\\\/:*?\"<>|]", "_");
            String fileName = "飞行日志_" + firstTaskName + "等_" + today + ".xlsx";
            String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

            // 写入输出流
            OutputStream out = response.getOutputStream();
            workbook.write(out);
            out.flush();
            out.close();
        } finally {
            workbook.close();
        }
    }
}
