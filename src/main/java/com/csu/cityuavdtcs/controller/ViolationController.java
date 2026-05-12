package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.ViolationPenaltyNotice;
import com.csu.cityuavdtcs.mapper.ViolationPenaltyNoticeMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/violation")
public class ViolationController {
    private static final Logger log = LoggerFactory.getLogger(ViolationController.class);

    private final ViolationPenaltyNoticeMapper violationPenaltyNoticeMapper;

    @Autowired
    public ViolationController(ViolationPenaltyNoticeMapper violationPenaltyNoticeMapper) {
        this.violationPenaltyNoticeMapper = violationPenaltyNoticeMapper;
    }

    /**
     * 获取最近发布的处罚公告（简要列表）
     * 支持可选参数 limit，默认 50 条
     */
    @GetMapping("/penalties")
    public Result<List<ViolationPenaltyNotice>> listPenalties(@RequestParam(value = "limit", required = false) Integer limit, HttpServletRequest request) {
        try {
            int l = (limit == null || limit <= 0) ? 50 : limit;
            List<ViolationPenaltyNotice> list = violationPenaltyNoticeMapper.selectLatestPublished(l);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询处罚公告失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 导出处罚记录为Excel
     */
    @GetMapping("/penalties/export")
    public void exportPenalties(HttpServletResponse response,
                              @RequestParam(required = false) String startDate,
                              @RequestParam(required = false) String endDate,
                              @RequestParam(required = false) String ids) {
        try {
            List<ViolationPenaltyNotice> penalties;

            if (ids != null && !ids.isEmpty()) {
                // 导出选中的记录
                String[] idArray = ids.split(",");
                java.util.List<Long> idList = new java.util.ArrayList<>();
                for (String idStr : idArray) {
                    try {
                        idList.add(Long.parseLong(idStr.trim()));
                    } catch (NumberFormatException e) {
                        // 忽略无效的ID
                    }
                }
                penalties = violationPenaltyNoticeMapper.selectAll().stream()
                    .filter(p -> idList.contains(p.getId()))
                    .toList();
            } else {
                // 导出日期范围内的记录
                penalties = violationPenaltyNoticeMapper.selectAll();

                // 按日期范围筛选
                if (startDate != null && !startDate.isEmpty() || endDate != null && !endDate.isEmpty()) {
                    final String start = startDate;
                    final String end = endDate;
                    penalties = penalties.stream()
                        .filter(p -> {
                            if (p.getPublishTime() == null) return false;
                            String date = p.getPublishTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                            boolean match = true;
                            if (start != null && !start.isEmpty() && date.compareTo(start) < 0) {
                                match = false;
                            }
                            if (end != null && !end.isEmpty() && date.compareTo(end) > 0) {
                                match = false;
                            }
                            return match;
                        })
                        .toList();
                }
            }

            if (penalties == null || penalties.isEmpty()) {
                throw new RuntimeException("暂无符合条件的数据可导出");
            }

            // 创建工作簿
            Workbook workbook = new XSSFWorkbook();

            try {
                Sheet sheet = workbook.createSheet("处罚记录");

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
                String today = DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDateTime.now());
                String firstTitle = penalties.isEmpty() ? "" : (penalties.get(0).getPenaltyTitle() != null ? penalties.get(0).getPenaltyTitle() : "");
                // 清理文件名中的特殊字符
                firstTitle = firstTitle.replaceAll("[\\\\/:*?\"<>|]", "_");
                String title = "处罚记录导出数据 - 导出时间：" +
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(LocalDateTime.now());
                if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                    title += " - 筛选日期范围：" + startDate + " 至 " + endDate;
                } else if (ids != null && !ids.isEmpty()) {
                    title += " - 已选择 " + penalties.size() + " 条记录";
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

                // 合并标题单元格（合并前8列）
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

                // 创建表头（第1行）
                Row headerRow = sheet.createRow(1);
                String[] headers = {
                    "序号", "ID", "违规记录ID", "飞行器ID", "处罚类型", "处罚标题",
                    "处罚内容", "处罚状态", "持续时长(小时)", "发布时间", "创建时间"
                };

                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }

                // 填充数据（从第2行开始）
                DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                for (int i = 0; i < penalties.size(); i++) {
                    ViolationPenaltyNotice p = penalties.get(i);
                    Row row = sheet.createRow(i + 2);

                    createCell(row, 0, i + 1, dataStyle);
                    createCell(row, 1, p.getId(), dataStyle);
                    createCell(row, 2, p.getViolationRecordId(), dataStyle);
                    createCell(row, 3, p.getAircraftId(), dataStyle);
                    createCell(row, 4, p.getPenaltyType(), dataStyle);
                    createCell(row, 5, p.getPenaltyTitle(), dataStyle);
                    createCell(row, 6, p.getPenaltyContent(), dataStyle);
                    createCell(row, 7, p.getPenaltyStatus(), dataStyle);
                    createCell(row, 8, p.getDurationHours(), dataStyle);
                    createCell(row, 9, p.getPublishTime() != null ? dtf.format(p.getPublishTime()) : "-", dataStyle);
                    createCell(row, 10, p.getCreateTime() != null ? dtf.format(p.getCreateTime()) : "-", dataStyle);
                }

                // 自动调整列宽
                for (int i = 0; i < headers.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                // 设置响应头
                response.reset();
                response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                response.setCharacterEncoding("UTF-8");

                // 文件名格式: 处罚记录+首条标题+等+今天日期
                String fileName = "处罚记录_" + firstTitle + "等_" + today + ".xlsx";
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
        } catch (Exception e) {
            log.error("导出处罚记录失败", e);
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
}
