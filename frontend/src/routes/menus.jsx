import {
  AppstoreOutlined,
  BarChartOutlined,
  BellOutlined,
  BookOutlined,
  CalendarOutlined,
  CheckSquareOutlined,
  CoffeeOutlined,
  DollarOutlined,
  FileTextOutlined,
  HeartOutlined,
  HomeOutlined,
  IdcardOutlined,
  MedicineBoxOutlined,
  NotificationOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'

// `day`: ngày trong kế hoạch 15 ngày sẽ hoàn thiện màn hình đó
export const ADMIN_MENU = [
  { key: 'tong-quan', path: 'tong-quan', label: 'Tổng quan', icon: <BarChartOutlined />, day: 13 },
  { key: 'tai-khoan', path: 'tai-khoan', label: 'Tài khoản & Nhân sự', icon: <IdcardOutlined />, day: 3 },
  { key: 'lop-hoc', path: 'lop-hoc', label: 'Năm học & Lớp học', icon: <AppstoreOutlined />, day: 3 },
  { key: 'tre-em', path: 'tre-em', label: 'Hồ sơ trẻ', icon: <TeamOutlined />, day: 4 },
  { key: 'thuc-don', path: 'thuc-don', label: 'Thực đơn', icon: <CoffeeOutlined />, day: 9 },
  { key: 'hoc-phi', path: 'hoc-phi', label: 'Học phí', icon: <DollarOutlined />, day: 10 },
  { key: 'thong-bao', path: 'thong-bao', label: 'Tin tức & Thông báo', icon: <NotificationOutlined />, day: 12 },
]

export const TEACHER_MENU = [
  { key: 'lop-cua-toi', path: 'lop-cua-toi', label: 'Lớp của tôi', icon: <TeamOutlined />, day: 5 },
  { key: 'diem-danh', path: 'diem-danh', label: 'Điểm danh', icon: <CheckSquareOutlined />, day: 5 },
  { key: 'so-lien-lac', path: 'so-lien-lac', label: 'Sổ liên lạc', icon: <BookOutlined />, day: 7 },
  { key: 'don-tu', path: 'don-tu', label: 'Đơn từ', icon: <FileTextOutlined />, day: 8 },
  { key: 'suc-khoe', path: 'suc-khoe', label: 'Sức khỏe', icon: <HeartOutlined />, day: 9 },
]

export const PARENT_TABS = [
  { key: 'trang-chu', path: 'trang-chu', label: 'Trang chủ', icon: <HomeOutlined />, day: 6 },
  { key: 'so-lien-lac', path: 'so-lien-lac', label: 'Sổ LL', icon: <BookOutlined />, day: 7 },
  { key: 'don-tu', path: 'don-tu', label: 'Đơn từ', icon: <MedicineBoxOutlined />, day: 8 },
  { key: 'hoc-phi', path: 'hoc-phi', label: 'Học phí', icon: <DollarOutlined />, day: 10 },
  { key: 'tai-khoan', path: 'tai-khoan', label: 'Tôi', icon: <UserOutlined />, day: 12 },
]

// Các trang phụ của phụ huynh (không nằm trên thanh tab)
export const PARENT_EXTRA = [
  { key: 'thuc-don', path: 'thuc-don', label: 'Thực đơn', icon: <CoffeeOutlined />, day: 9 },
  { key: 'thong-bao', path: 'thong-bao', label: 'Thông báo', icon: <BellOutlined />, day: 6 },
  { key: 'tang-truong', path: 'tang-truong', label: 'Tăng trưởng', icon: <CalendarOutlined />, day: 9 },
]
