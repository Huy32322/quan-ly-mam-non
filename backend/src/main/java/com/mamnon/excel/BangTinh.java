package com.mamnon.excel;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 1 file Excel (.xlsx) đang dựng: bộ style dùng chung cho mọi báo cáo và các hàm ghi ô.
 * Số tiền / số lượng ghi là SỐ (không phải chuỗi) để người dùng tự cộng, lọc, sắp xếp trong Excel.
 */
final class BangTinh implements AutoCloseable {

    static final String KIEU_FILE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final XSSFWorkbook wb = new XSSFWorkbook();
    final CellStyle truong;
    final CellStyle tieuDe;
    final CellStyle phuDe;
    final CellStyle dauCot;
    final CellStyle dauCotCuoiTuan;
    final CellStyle o;
    final CellStyle oNghieng;
    final CellStyle oGiua;
    final CellStyle oCuoiTuan;
    final CellStyle oSo;
    final CellStyle oTien;
    final CellStyle oNgay;
    final CellStyle oNgayGio;
    final CellStyle oDo;
    final CellStyle tongNhan;
    final CellStyle tongSo;
    final CellStyle tongTien;
    final CellStyle ghiChu;

    BangTinh() {
        XSSFFont dam = font(true, false, (short) 11, null);
        XSSFFont thuong = font(false, false, (short) 11, null);
        XSSFFont nghieng = font(false, true, (short) 11, null);
        XSSFFont nghiengXam = font(false, true, (short) 10, new XSSFColor(new byte[]{0x66, 0x66, 0x66}));
        XSSFFont do_ = font(false, false, (short) 11, new XSSFColor(new byte[]{(byte) 0xC0, 0x1C, 0x1C}));

        truong = wb.createCellStyle();
        truong.setFont(dam);
        tieuDe = wb.createCellStyle();
        tieuDe.setFont(font(true, false, (short) 14, null));
        tieuDe.setAlignment(HorizontalAlignment.CENTER);
        phuDe = wb.createCellStyle();
        phuDe.setFont(nghiengXam);
        phuDe.setAlignment(HorizontalAlignment.CENTER);
        ghiChu = wb.createCellStyle();
        ghiChu.setFont(nghiengXam);

        dauCot = vien(dam);
        to(dauCot, new byte[]{(byte) 0xE8, (byte) 0xF1, (byte) 0xFC});
        dauCot.setAlignment(HorizontalAlignment.CENTER);
        dauCot.setVerticalAlignment(VerticalAlignment.CENTER);
        dauCot.setWrapText(true);
        dauCotCuoiTuan = vien(dam);
        dauCotCuoiTuan.cloneStyleFrom(dauCot);
        to(dauCotCuoiTuan, new byte[]{(byte) 0xD9, (byte) 0xD9, (byte) 0xD9});

        o = vien(thuong);
        oNghieng = vien(nghieng);
        oGiua = vien(thuong);
        oGiua.setAlignment(HorizontalAlignment.CENTER);
        oCuoiTuan = vien(thuong);
        oCuoiTuan.setAlignment(HorizontalAlignment.CENTER);
        to(oCuoiTuan, new byte[]{(byte) 0xEF, (byte) 0xEF, (byte) 0xEF});
        oSo = vien(thuong);
        oSo.setDataFormat(wb.createDataFormat().getFormat("#,##0"));
        oTien = vien(thuong);
        oTien.setDataFormat(wb.createDataFormat().getFormat("#,##0"));
        oNgay = vien(thuong);
        oNgay.setDataFormat(wb.createDataFormat().getFormat("dd/mm/yyyy"));
        oNgay.setAlignment(HorizontalAlignment.CENTER);
        oNgayGio = vien(thuong);
        oNgayGio.setDataFormat(wb.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));
        oNgayGio.setAlignment(HorizontalAlignment.CENTER);
        oDo = vien(do_);

        tongNhan = vien(dam);
        to(tongNhan, new byte[]{(byte) 0xF5, (byte) 0xF5, (byte) 0xF5});
        tongSo = vien(dam);
        tongSo.cloneStyleFrom(tongNhan);
        tongSo.setDataFormat(wb.createDataFormat().getFormat("#,##0"));
        tongTien = tongSo;
    }

    private XSSFFont font(boolean dam, boolean nghieng, short co, XSSFColor mau) {
        XSSFFont f = wb.createFont();
        f.setFontName("Arial");
        f.setBold(dam);
        f.setItalic(nghieng);
        f.setFontHeightInPoints(co);
        if (mau != null) {
            f.setColor(mau);
        }
        return f;
    }

    private XSSFCellStyle vien(Font f) {
        XSSFCellStyle s = wb.createCellStyle();
        s.setFont(f);
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
        s.setVerticalAlignment(VerticalAlignment.CENTER);
        return s;
    }

    private static void to(CellStyle s, byte[] rgb) {
        ((XSSFCellStyle) s).setFillForegroundColor(new XSSFColor(rgb));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    }

    /** Trang tính mới, in ngang khổ A4, vừa 1 trang theo chiều rộng. */
    Sheet trang(String ten) {
        Sheet s = wb.createSheet(WorkbookUtil.createSafeSheetName(ten));
        s.setPrintGridlines(false);
        s.getPrintSetup().setLandscape(true);
        s.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
        s.setFitToPage(true);
        s.getPrintSetup().setFitWidth((short) 1);
        s.getPrintSetup().setFitHeight((short) 0);
        return s;
    }

    /** 3 dòng đầu: tên trường, tiêu đề (gộp ô, giữa), dòng mô tả. Trả số dòng kế tiếp (để 1 dòng trống). */
    int dau(Sheet s, String tenTruong, String tieuDeBang, String moTa, int soCot) {
        ghi(s, 0, 0, tenTruong, truong);
        ghi(s, 1, 0, tieuDeBang, tieuDe);
        ghi(s, 2, 0, moTa, phuDe);
        if (soCot > 1) {
            s.addMergedRegion(new CellRangeAddress(1, 1, 0, soCot - 1));
            s.addMergedRegion(new CellRangeAddress(2, 2, 0, soCot - 1));
        }
        s.getRow(1).setHeightInPoints(22);
        return 4;
    }

    Row dong(Sheet s, int i) {
        Row r = s.getRow(i);
        return r != null ? r : s.createRow(i);
    }

    Cell ghi(Sheet s, int dong, int cot, Object v, CellStyle st) {
        Row r = dong(s, dong);
        Cell c = r.getCell(cot);
        if (c == null) {
            c = r.createCell(cot);
        }
        switch (v) {
            case null -> c.setBlank();
            case BigDecimal b -> c.setCellValue(b.doubleValue());
            case Number n -> c.setCellValue(n.doubleValue());
            case LocalDateTime t -> c.setCellValue(t);
            case LocalDate d -> c.setCellValue(d);
            default -> c.setCellValue(v.toString());
        }
        if (st != null) {
            c.setCellStyle(st);
        }
        return c;
    }

    /** Hàng tiêu đề cột, có cố định (freeze) phần đầu bảng khi cuộn. */
    void dauCot(Sheet s, int dong, String... ten) {
        for (int i = 0; i < ten.length; i++) {
            ghi(s, dong, i, ten[i], dauCot);
        }
        dong(s, dong).setHeightInPoints(30);
    }

    void doRong(Sheet s, int... kyTu) {
        for (int i = 0; i < kyTu.length; i++) {
            s.setColumnWidth(i, kyTu[i] * 256);
        }
    }

    byte[] xuat() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel", e);
        }
    }

    @Override
    public void close() {
        try {
            wb.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** "Lá 1" -> "la-1": tên file không dấu, an toàn cho mọi trình duyệt / hệ điều hành. */
    static String khongDau(String s) {
        String t = Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return t.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
