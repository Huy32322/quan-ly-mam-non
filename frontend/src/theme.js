// Theme dùng chung cho Ant Design: tông xanh ngọc Wish Angle, đồng bộ với trang chủ (pages/public/wishAngle.js).
// Màu chính #0f766e (đậm hơn #0d9488 của trang chủ) để chữ trắng trên nút và chữ liên kết đủ tương phản (5.5:1).
export const MAU = {
  chinh: '#0f766e',
  sang: '#0d9488',
  nen: '#f4faf8',
  vien: '#e2e8f0',
  chu: '#0f172a',
  chuPhu: '#475569',
}

export const theme = {
  token: {
    colorPrimary: MAU.chinh,
    colorInfo: MAU.chinh,
    colorLink: MAU.chinh,
    colorBgLayout: MAU.nen,
    colorBorderSecondary: MAU.vien,
    colorText: '#1e293b',
    colorTextSecondary: '#64748b',
    borderRadius: 10,
    fontFamily: "'Inter Variable', Inter, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif",
  },
  components: {
    Layout: {
      headerBg: '#ffffff',
      headerHeight: 72,
      siderBg: '#ffffff',
      bodyBg: MAU.nen,
    },
    Menu: {
      itemBg: 'transparent',
      itemColor: '#334155',
      itemHoverBg: '#eef8f5',
      itemSelectedBg: '#dff3ed',
      itemSelectedColor: MAU.chinh,
      itemBorderRadius: 12,
      itemHeight: 44,
      itemMarginInline: 12,
      iconSize: 17,
      horizontalItemSelectedColor: MAU.chinh,
      horizontalItemHoverColor: MAU.chinh,
      activeBarBorderWidth: 0,
    },
    Card: {
      borderRadiusLG: 16,
      headerFontSize: 15,
    },
    Table: {
      headerBg: '#f1f8f5',
      headerColor: '#334155',
      rowHoverBg: '#f6fbf9',
      borderColor: '#e8eef0',
    },
    // Nhãn trạng thái bo tròn dạng viên thuốc
    Tag: {
      borderRadiusSM: 999,
    },
    Button: {
      fontWeight: 500,
    },
    // Thông báo loại "info": nền xanh ngọc rất nhạt (màu suy ra từ colorInfo đậm quá, trông xám đục)
    Alert: {
      colorInfoBg: '#f0fdfa',
      colorInfoBorder: '#a7e3d6',
    },
  },
}
