package com.mamnon.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tiền Việt Nam đồng: định dạng "1.835.000 đ" và đọc bằng chữ cho biên lai. */
public final class Tien {

    private static final String[] SO = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
    private static final String[] DON_VI = {"", "nghìn", "triệu", "tỷ", "nghìn tỷ"};

    private Tien() {
    }

    /** 1835000 -> "1.835.000 đ" */
    public static String vn(BigDecimal so) {
        DecimalFormatSymbols kyHieu = new DecimalFormatSymbols(Locale.ROOT);
        kyHieu.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", kyHieu).format(so) + " đ";
    }

    /** 1835000 -> "Một triệu tám trăm ba mươi lăm nghìn đồng" (làm tròn tới đồng, tối đa dưới 1 triệu tỷ). */
    public static String bangChu(BigDecimal so) {
        long n = so.setScale(0, RoundingMode.HALF_UP).longValueExact();
        if (n < 0 || n >= 1_000_000_000_000_000L) {
            throw new IllegalArgumentException("Số tiền ngoài phạm vi đọc: " + so);
        }
        if (n == 0) {
            return "Không đồng";
        }
        List<Integer> nhom = new ArrayList<>();
        for (long x = n; x > 0; x /= 1000) {
            nhom.add((int) (x % 1000));
        }
        List<String> chu = new ArrayList<>();
        for (int i = nhom.size() - 1; i >= 0; i--) {
            int g = nhom.get(i);
            if (g == 0) {
                continue;
            }
            // Nhóm không phải nhóm đầu phải đọc đủ "không trăm", "lẻ": 1.000.005 = một triệu không trăm lẻ năm
            chu.add(docBaSo(g, i < nhom.size() - 1));
            if (!DON_VI[i].isEmpty()) {
                chu.add(DON_VI[i]);
            }
        }
        String s = String.join(" ", chu);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1) + " đồng";
    }

    private static String docBaSo(int n, boolean docDu) {
        int tram = n / 100;
        int chuc = n / 10 % 10;
        int dv = n % 10;
        List<String> t = new ArrayList<>();
        if (docDu || tram > 0) {
            t.add(SO[tram] + " trăm");
        }
        if (chuc == 0) {
            if (dv > 0 && (docDu || tram > 0)) {
                t.add("lẻ");
            }
        } else if (chuc == 1) {
            t.add("mười");
        } else {
            t.add(SO[chuc] + " mươi");
        }
        if (dv == 1 && chuc >= 2) {
            t.add("mốt");
        } else if (dv == 4 && chuc >= 2) {
            t.add("tư");
        } else if (dv == 5 && chuc >= 1) {
            t.add("lăm");
        } else if (dv > 0) {
            t.add(SO[dv]);
        }
        return String.join(" ", t);
    }
}
