package com.mamnon.pdf;

import com.lowagie.text.*;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import com.mamnon.common.HangSo;
import com.mamnon.common.Tien;
import com.mamnon.config.TruongProperties;
import com.mamnon.entity.ChiTietHoaDon;
import com.mamnon.entity.GiaoDichThanhToan;
import com.mamnon.entity.HoaDonHocPhi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;

/**
 * Biên lai thu học phí (A5) cho hóa đơn đã thanh toán. Font Liberation Sans (gói openpdf-fonts-extra) được nhúng
 * vào PDF (IDENTITY_H) nên dấu tiếng Việt hiển thị đúng trên mọi máy, kể cả máy chủ Linux không có font.
 */
@Component
@RequiredArgsConstructor
public class BienLaiPdf {

    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color XAM = new Color(0x66, 0x66, 0x66);
    private static final Color NEN_DAU_BANG = new Color(0xE8, 0xF3, 0xEE);
    private static final Color XANH = new Color(0x1F, 0x7A, 0x5C);
    private static final Color VIEN = new Color(0xD5, 0xDF, 0xDA);

    private static volatile BaseFont thuong;
    private static volatile BaseFont dam;

    private final TruongProperties truong;

    static BaseFont font(boolean in) {
        if (thuong == null) {
            synchronized (BienLaiPdf.class) {
                if (thuong == null) {
                    dam = taiFont("LiberationSans-Bold.ttf");
                    thuong = taiFont("LiberationSans-Regular.ttf");
                }
            }
        }
        return in ? dam : thuong;
    }

    private static BaseFont taiFont(String ten) {
        try (InputStream in = BienLaiPdf.class.getResourceAsStream("/liberation/" + ten)) {
            if (in == null) {
                throw new IllegalStateException("Thiếu font " + ten + " (gói openpdf-fonts-extra)");
            }
            return BaseFont.createFont(ten, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, BaseFont.CACHED, in.readAllBytes(), null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Font f(float co, boolean in, Color mau) {
        return new Font(font(in), co, Font.NORMAL, mau);
    }

    /** Số biên lai: BL + mã giao dịch đã xác nhận (mỗi hóa đơn tối đa 1). */
    public static String soBienLai(GiaoDichThanhToan gd) {
        return "BL%06d".formatted(gd.getMaGiaoDich());
    }

    /**
     * @param h  hóa đơn "Đã thanh toán" kèm trẻ, phụ huynh, lớp, chi tiết
     * @param gd giao dịch "Đã xác nhận" của hóa đơn, kèm người xác nhận
     */
    public byte[] tao(HoaDonHocPhi h, GiaoDichThanhToan gd) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A5, 32, 32, 30, 30);
        PdfWriter.getInstance(doc, out);
        doc.addTitle("Biên lai " + soBienLai(gd));
        doc.addCreator(truong.ten());
        doc.open();

        doc.add(new Paragraph(truong.ten().toUpperCase(), f(11, true, XANH)));
        doc.add(new Paragraph(truong.diaChi() + " · ĐT: " + truong.soDienThoai(), f(8, false, XAM)));
        LineSeparator vach = new LineSeparator(0.6f, 100, VIEN, Element.ALIGN_CENTER, -4);
        doc.add(new Chunk(vach));

        Paragraph tieuDe = new Paragraph("BIÊN LAI THU HỌC PHÍ", f(15, true, Color.BLACK));
        tieuDe.setAlignment(Element.ALIGN_CENTER);
        tieuDe.setSpacingBefore(12);
        doc.add(tieuDe);
        Paragraph so = new Paragraph("Số " + soBienLai(gd) + " · Hóa đơn #" + h.getMaHoaDon()
                + " · Tháng " + h.getThang() + "/" + h.getNam(), f(9, false, XAM));
        so.setAlignment(Element.ALIGN_CENTER);
        so.setSpacingAfter(10);
        doc.add(so);

        PdfPTable tt = new PdfPTable(new float[]{30, 70});
        tt.setWidthPercentage(100);
        dongThongTin(tt, "Học sinh", h.getTreEm().getHoTen() + " (" + h.getTreEm().getMaHocSinh() + ")");
        dongThongTin(tt, "Lớp", h.getLopHoc().getTenLop());
        dongThongTin(tt, "Phụ huynh", h.getTreEm().getPhuHuynh().getHoTen());
        dongThongTin(tt, "Số ngày ăn bán trú", String.valueOf(h.getSoNgayAnThucTe()));
        tt.setSpacingAfter(8);
        doc.add(tt);

        PdfPTable bang = new PdfPTable(new float[]{46, 12, 20, 22});
        bang.setWidthPercentage(100);
        for (String t : new String[]{"Khoản thu", "SL", "Đơn giá", "Thành tiền"}) {
            PdfPCell c = o(t, f(8.5f, true, Color.BLACK), t.equals("Khoản thu") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            c.setBackgroundColor(NEN_DAU_BANG);
            bang.addCell(c);
        }
        h.getChiTiet().stream()
                .sorted(Comparator.comparing((ChiTietHoaDon c) ->
                        HangSo.LoaiTinhPhi.THEO_NGAY_AN.equals(c.getKhoanThu().getLoaiTinhPhi()))
                        .thenComparing(c -> c.getKhoanThu().getMaKhoanThu()))
                .forEach(c -> {
                    Font fo = f(8.5f, false, Color.BLACK);
                    bang.addCell(o(c.getKhoanThu().getTenKhoanThu(), fo, Element.ALIGN_LEFT));
                    bang.addCell(o(String.valueOf(c.getSoLuong()), fo, Element.ALIGN_RIGHT));
                    bang.addCell(o(Tien.vn(c.getDonGiaApDung()), fo, Element.ALIGN_RIGHT));
                    bang.addCell(o(Tien.vn(c.getThanhTien()), fo, Element.ALIGN_RIGHT));
                });
        PdfPCell nhanTong = o("TỔNG CỘNG", f(9.5f, true, Color.BLACK), Element.ALIGN_LEFT);
        nhanTong.setColspan(3);
        bang.addCell(nhanTong);
        bang.addCell(o(Tien.vn(h.getTongTien()), f(9.5f, true, XANH), Element.ALIGN_RIGHT));
        doc.add(bang);

        Paragraph chu = new Paragraph("Bằng chữ: " + Tien.bangChu(h.getTongTien()), f(9, false, Color.BLACK));
        chu.setSpacingBefore(6);
        chu.setSpacingAfter(10);
        doc.add(chu);

        PdfPTable tt2 = new PdfPTable(new float[]{30, 70});
        tt2.setWidthPercentage(100);
        dongThongTin(tt2, "Hình thức", HangSo.PhuongThucThanhToan.TIEN_MAT.equals(gd.getPhuongThuc())
                ? "Tiền mặt tại văn phòng" : "Chuyển khoản");
        dongThongTin(tt2, "Xác nhận lúc", gd.getThoiGianXacNhan().format(NGAY_GIO));
        dongThongTin(tt2, "Người xác nhận", gd.getNguoiXacNhan().getTenDangNhap());
        if (gd.getGhiChu() != null && !gd.getGhiChu().isBlank()) {
            dongThongTin(tt2, "Ghi chú", gd.getGhiChu());
        }
        doc.add(tt2);

        Paragraph chan = new Paragraph("Biên lai điện tử, xác nhận phụ huynh đã nộp đủ học phí tháng "
                + h.getThang() + "/" + h.getNam() + ". Vui lòng giữ lại để đối chiếu khi cần.", f(7.5f, false, XAM));
        chan.setSpacingBefore(14);
        doc.add(chan);
        doc.close();
        return out.toByteArray();
    }

    private static void dongThongTin(PdfPTable t, String nhan, String giaTri) {
        PdfPCell a = new PdfPCell(new Phrase(nhan, f(9, false, XAM)));
        PdfPCell b = new PdfPCell(new Phrase(giaTri, f(9, true, Color.BLACK)));
        for (PdfPCell c : new PdfPCell[]{a, b}) {
            c.setBorder(Rectangle.NO_BORDER);
            c.setPaddingBottom(4);
            t.addCell(c);
        }
    }

    private static PdfPCell o(String chu, Font fo, int canh) {
        PdfPCell c = new PdfPCell(new Phrase(chu, fo));
        c.setHorizontalAlignment(canh);
        c.setBorderColor(VIEN);
        c.setPadding(5);
        return c;
    }
}
