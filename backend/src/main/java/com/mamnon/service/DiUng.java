package com.mamnon.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Dò món ăn có thể gây dị ứng: tách "Tiền sử dị ứng" của trẻ thành từ khóa rồi tìm trong tên món.
 * VD "Dị ứng tôm, cua" -> [tôm, cua]; "Dị ứng sữa bò (dùng sữa đậu nành thay thế)" -> [sữa bò].
 * Chỉ là nhắc nhở cho phụ huynh / giáo viên, không thay cho việc bếp kiểm tra thành phần.
 */
public final class DiUng {

    private static final Pattern TACH = Pattern.compile("\\s*(?:,|;|/|\\.|(?<!\\p{L})(?:và|hoặc)(?!\\p{L}))\\s*");
    private static final Pattern NGOAC = Pattern.compile("\\([^)]*\\)");

    private DiUng() {
    }

    /** Từ khóa dị ứng (chữ thường), rỗng nếu không khai báo. */
    public static List<String> tuKhoa(String tienSuDiUng) {
        if (tienSuDiUng == null || tienSuDiUng.isBlank()) {
            return List.of();
        }
        String s = NGOAC.matcher(tienSuDiUng.toLowerCase(Locale.ROOT)).replaceAll(" ");
        int i = s.indexOf("dị ứng");
        if (i >= 0) {
            s = s.substring(i + "dị ứng".length());
        }
        s = s.replaceFirst("^\\s*(?:với|:)\\s*", "");
        Set<String> kq = new LinkedHashSet<>();
        for (String t : TACH.split(s)) {
            String tu = t.trim().replaceAll("\\s+", " ");
            if (tu.length() >= 2) {
                kq.add(tu);
            }
        }
        return new ArrayList<>(kq);
    }

    /** Các từ khóa xuất hiện (nguyên từ, không phân biệt hoa thường) trong các đoạn chữ truyền vào. */
    public static List<String> timTrong(List<String> tuKhoa, String... doanChu) {
        if (tuKhoa.isEmpty()) {
            return List.of();
        }
        String chu = String.join(" | ", Arrays.stream(doanChu).map(x -> x == null ? "" : x).toList())
                .toLowerCase(Locale.ROOT);
        return tuKhoa.stream()
                .filter(k -> Pattern.compile("(?<!\\p{L})" + Pattern.quote(k) + "(?!\\p{L})").matcher(chu).find())
                .toList();
    }
}
