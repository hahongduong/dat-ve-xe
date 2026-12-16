package vn.datvexe.common.export;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Tao file Excel (.xlsx) thong ke: moi sheet = tieu de + dong mo ta + bang (header in dam, so tien dinh dang #,##0).
 * Dung boi trip-service va booking-service (service nao dung phai tu khai bao dependency poi-ooxml).
 */
public final class Xlsx implements AutoCloseable {
    public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VN);
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Workbook wb = new XSSFWorkbook();
    private final CellStyle title, header, money, normal, totalMoney, bold;

    public Xlsx() {
        Font tf = wb.createFont(); tf.setBold(true); tf.setFontHeightInPoints((short) 14);
        title = wb.createCellStyle(); title.setFont(tf);
        Font hf = wb.createFont(); hf.setBold(true); hf.setColor(IndexedColors.WHITE.getIndex());
        header = wb.createCellStyle(); header.setFont(hf);
        header.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setAlignment(HorizontalAlignment.CENTER);
        header.setVerticalAlignment(VerticalAlignment.CENTER);
        header.setWrapText(true);
        border(header);
        normal = wb.createCellStyle(); border(normal);
        money = wb.createCellStyle(); border(money); money.setDataFormat(wb.createDataFormat().getFormat("#,##0"));
        Font bf = wb.createFont(); bf.setBold(true);
        bold = wb.createCellStyle(); bold.setFont(bf); border(bold);
        totalMoney = wb.createCellStyle(); totalMoney.cloneStyleFrom(money); totalMoney.setFont(bf);
    }

    private static void border(CellStyle s) {
        s.setBorderBottom(BorderStyle.THIN); s.setBorderTop(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN); s.setBorderRight(BorderStyle.THIN);
    }

    /**
     * Them 1 sheet.
     * @param totals neu khac null: them dong TONG CONG, cong cac cot co gia tri so (BigDecimal/Number) cua cot do
     *               khi totals[i] = true.
     */
    public Xlsx sheet(String name, String heading, String subtitle, List<String> headers, List<List<Object>> rows, boolean[] totals) {
        Sheet sh = wb.createSheet(name);
        int r = 0;
        Row t = sh.createRow(r++); Cell tc = t.createCell(0); tc.setCellValue(heading); tc.setCellStyle(title);
        if (subtitle != null) sh.createRow(r++).createCell(0).setCellValue(subtitle);
        sh.createRow(r++).createCell(0).setCellValue("Xuất lúc " + DT.format(Instant.now()));
        r++;
        int headerRow = r;
        Row h = sh.createRow(r++);
        h.setHeightInPoints(30);
        for (int i = 0; i < headers.size(); i++) { Cell c = h.createCell(i); c.setCellValue(headers.get(i)); c.setCellStyle(header); }
        BigDecimal[] sum = new BigDecimal[headers.size()];
        for (List<Object> row : rows) {
            Row x = sh.createRow(r++);
            for (int i = 0; i < row.size(); i++) {
                Object v = row.get(i);
                Cell c = x.createCell(i);
                if (v instanceof BigDecimal b) { c.setCellValue(b.doubleValue()); c.setCellStyle(money); add(sum, i, b); }
                else if (v instanceof Integer || v instanceof Long) {
                    c.setCellValue(((Number) v).doubleValue()); c.setCellStyle(normal); add(sum, i, BigDecimal.valueOf(((Number) v).longValue()));
                }
                else if (v instanceof Number n) { c.setCellValue(n.doubleValue()); c.setCellStyle(normal); add(sum, i, BigDecimal.valueOf(n.doubleValue())); }
                else if (v instanceof Instant in) { c.setCellValue(DT.format(in)); c.setCellStyle(normal); }
                else if (v instanceof LocalDate d) { c.setCellValue(D.format(d)); c.setCellStyle(normal); }
                else { c.setCellValue(v == null ? "" : v.toString()); c.setCellStyle(normal); }
            }
        }
        if (totals != null && !rows.isEmpty()) {
            Row x = sh.createRow(r);
            Cell l = x.createCell(0); l.setCellValue("TỔNG CỘNG"); l.setCellStyle(bold);
            for (int i = 1; i < headers.size(); i++) {
                Cell c = x.createCell(i);
                if (i < totals.length && totals[i] && sum[i] != null) { c.setCellValue(sum[i].doubleValue()); c.setCellStyle(totalMoney); }
                else c.setCellStyle(bold);
            }
        }
        for (int i = 0; i < headers.size(); i++) {
            sh.autoSizeColumn(i);
            sh.setColumnWidth(i, Math.min(Math.max(sh.getColumnWidth(i) + 512, 12 * 256), 60 * 256));
        }
        sh.createFreezePane(0, headerRow + 1);
        if (!rows.isEmpty()) sh.setAutoFilter(new CellRangeAddress(headerRow, headerRow + rows.size(), 0, headers.size() - 1));
        return this;
    }

    private static void add(BigDecimal[] sum, int i, BigDecimal v) { sum[i] = sum[i] == null ? v : sum[i].add(v); }

    public byte[] bytes() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) { wb.write(out); return out.toByteArray(); }
        catch (IOException e) { throw new IllegalStateException(e); }
    }

    @Override public void close() throws IOException { wb.close(); }

    /** Ten file an toan cho header Content-Disposition. */
    public static String format(Instant i) { return i == null ? "" : DT.format(i); }

    public static String disposition(String fileName) {
        return "attachment; filename=\"" + fileName + "\"";
    }
}
