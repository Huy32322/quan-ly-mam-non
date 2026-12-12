// Thông tin trường + theme cho trang công khai và trang đăng nhập (thiết kế Figma "DoAn 2").
// Thông tin liên hệ là MINH HỌA (đồ án), khớp app.truong.* ở backend (biên lai PDF, Excel).

export const TRUONG = {
  ten: 'Wish Angle',
  tenDayDu: 'Trường Mầm non Wish Angle',
  diaChi: ['205 đường Nguyễn Văn Cừ,', 'P. Ninh Kiều, TP. Cần Thơ'],
  gioLamViec: 'Thứ 2–Thứ 6: 6:30–17:30',
  soDienThoai: '0564482985',
}

/** Các mục điều hướng: trang chủ dẫn tới từng phần tương ứng (neo #id trên trang chủ). */
export const MUC_DIEU_HUONG = [
  { nhan: 'Trang chủ', den: '/' },
  { nhan: 'Giới thiệu', den: '/#gioi-thieu' },
  { nhan: 'Chương trình học', den: '/#chuong-trinh' },
  { nhan: 'Tin tức & Sự kiện', den: '/#tin-tuc' },
  { nhan: 'Liên hệ', den: '/#lien-he' },
]

/** Màu chính của thiết kế (teal) cho các thành phần antd trong trang công khai / đăng nhập. */
export const THEME_CONG_KHAI = {
  token: {
    colorPrimary: '#0d9488',
    colorLink: '#0f766e',
    fontFamily: "'Inter Variable', Inter, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif",
    borderRadius: 12,
    colorBorder: '#cbd5e1',
    colorTextPlaceholder: '#64748b',
  },
  components: {
    Input: { controlHeightLG: 56, paddingInlineLG: 16, inputFontSizeLG: 14 },
    Button: { controlHeightLG: 54, fontWeight: 600 },
  },
}
