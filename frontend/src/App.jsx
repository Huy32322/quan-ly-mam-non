import { Navigate, Route, Routes } from 'react-router-dom'
import PublicLayout from './layouts/PublicLayout'
import AdminLayout from './layouts/AdminLayout'
import TeacherLayout from './layouts/TeacherLayout'
import ParentLayout from './layouts/ParentLayout'
import HomePage from './pages/public/HomePage'
import LoginPage from './pages/auth/LoginPage'
import QuenMatKhauPage from './pages/auth/QuenMatKhauPage'
import TinTucPage from './pages/public/TinTucPage'
import TinChiTietPage from './pages/public/TinChiTietPage'
import HoSoCaNhanPage from './pages/tai-khoan/HoSoCaNhanPage'
import ThongBaoAdminPage from './pages/admin/thong-bao/ThongBaoAdminPage'
import ComingSoon from './components/ComingSoon'
import NotFoundPage from './pages/NotFoundPage'
import TaiKhoanPage from './pages/admin/tai-khoan/TaiKhoanPage'
import LopHocPage from './pages/admin/lop-hoc/LopHocPage'
import TreEmPage from './pages/admin/tre-em/TreEmPage'
import ThucDonAdminPage from './pages/admin/thuc-don/ThucDonPage'
import HocPhiAdminPage from './pages/admin/hoc-phi/HocPhiPage'
import TongQuanPage from './pages/admin/tong-quan/TongQuanPage'
import LopCuaToiPage from './pages/giao-vien/LopCuaToiPage'
import DiemDanhPage from './pages/giao-vien/diem-danh/DiemDanhPage'
import SoLienLacGvPage from './pages/giao-vien/so-lien-lac/SoLienLacPage'
import DonTuGvPage from './pages/giao-vien/don-tu/DonTuPage'
import SucKhoeGvPage from './pages/giao-vien/suc-khoe/SucKhoePage'
import TrangChuPhuHuynhPage from './pages/phu-huynh/TrangChuPage'
import ThongBaoPhuHuynhPage from './pages/phu-huynh/ThongBaoPage'
import SoLienLacPhPage from './pages/phu-huynh/so-lien-lac/SoLienLacPage'
import DonTuPhPage from './pages/phu-huynh/don-tu/DonTuPage'
import ThucDonPhPage from './pages/phu-huynh/thuc-don/ThucDonPage'
import TangTruongPage from './pages/phu-huynh/tang-truong/TangTruongPage'
import HocPhiPhPage from './pages/phu-huynh/hoc-phi/HocPhiPage'
import ProtectedRoute from './routes/ProtectedRoute'
import { ADMIN_MENU, PARENT_EXTRA, PARENT_TABS, TEACHER_MENU } from './routes/menus'

// Màn hình đã làm xong, theo key trong menus.jsx; còn lại hiện ComingSoon kèm ngày dự kiến
const ADMIN_PAGES = {
  'tong-quan': <TongQuanPage />,
  'tai-khoan': <TaiKhoanPage />,
  'lop-hoc': <LopHocPage />,
  'tre-em': <TreEmPage />,
  'thuc-don': <ThucDonAdminPage />,
  'hoc-phi': <HocPhiAdminPage />,
  'thong-bao': <ThongBaoAdminPage />,
}

const TEACHER_PAGES = {
  'lop-cua-toi': <LopCuaToiPage />,
  'diem-danh': <DiemDanhPage />,
  'so-lien-lac': <SoLienLacGvPage />,
  'don-tu': <DonTuGvPage />,
  'suc-khoe': <SucKhoeGvPage />,
}

const PARENT_PAGES = {
  'trang-chu': <TrangChuPhuHuynhPage />,
  'thong-bao': <ThongBaoPhuHuynhPage />,
  'so-lien-lac': <SoLienLacPhPage />,
  'don-tu': <DonTuPhPage />,
  'thuc-don': <ThucDonPhPage />,
  'tang-truong': <TangTruongPage />,
  'hoc-phi': <HocPhiPhPage />,
  'tai-khoan': <HoSoCaNhanPage />,
}

function menuRoutes(items, pages = {}) {
  return items.map((item) => (
    <Route
      key={item.key}
      path={item.path}
      element={pages[item.key] ?? <ComingSoon title={item.label} day={item.day} />}
    />
  ))
}

export default function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<HomePage />} />
        <Route path="tin-tuc" element={<TinTucPage />} />
        <Route path="tin-tuc/:ma" element={<TinChiTietPage />} />
      </Route>
      <Route path="/dang-nhap" element={<LoginPage />} />
      <Route path="/quen-mat-khau" element={<QuenMatKhauPage />} />

      <Route element={<ProtectedRoute vaiTro="Admin" />}>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Navigate to="tong-quan" replace />} />
          {menuRoutes(ADMIN_MENU, ADMIN_PAGES)}
          <Route path="ho-so" element={<HoSoCaNhanPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute vaiTro="GiaoVien" />}>
        <Route path="/giao-vien" element={<TeacherLayout />}>
          <Route index element={<Navigate to="lop-cua-toi" replace />} />
          {menuRoutes(TEACHER_MENU, TEACHER_PAGES)}
          <Route path="ho-so" element={<HoSoCaNhanPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute vaiTro="PhuHuynh" />}>
        <Route path="/phu-huynh" element={<ParentLayout />}>
          <Route index element={<Navigate to="trang-chu" replace />} />
          {menuRoutes([...PARENT_TABS, ...PARENT_EXTRA], PARENT_PAGES)}
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
