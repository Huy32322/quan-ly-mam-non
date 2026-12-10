import { Navigate, Route, Routes } from 'react-router-dom'
import PublicLayout from './layouts/PublicLayout'
import AdminLayout from './layouts/AdminLayout'
import TeacherLayout from './layouts/TeacherLayout'
import ParentLayout from './layouts/ParentLayout'
import HomePage from './pages/public/HomePage'
import LoginPage from './pages/auth/LoginPage'
import ComingSoon from './components/ComingSoon'
import NotFoundPage from './pages/NotFoundPage'
import { ADMIN_MENU, TEACHER_MENU, PARENT_TABS } from './routes/menus'

/**
 * Bản đồ route của 4 phân hệ. Ngày 2 sẽ bọc /admin, /giao-vien, /phu-huynh
 * bằng <ProtectedRoute role="..."> để kiểm tra đăng nhập + vai trò.
 */
function placeholderRoutes(items) {
  return items.map((item) => (
    <Route
      key={item.key}
      path={item.path}
      element={<ComingSoon title={item.label} day={item.day} />}
    />
  ))
}

export default function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<HomePage />} />
      </Route>
      <Route path="/dang-nhap" element={<LoginPage />} />

      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<Navigate to="tong-quan" replace />} />
        {placeholderRoutes(ADMIN_MENU)}
      </Route>

      <Route path="/giao-vien" element={<TeacherLayout />}>
        <Route index element={<Navigate to="lop-cua-toi" replace />} />
        {placeholderRoutes(TEACHER_MENU)}
      </Route>

      <Route path="/phu-huynh" element={<ParentLayout />}>
        <Route index element={<Navigate to="trang-chu" replace />} />
        {placeholderRoutes(PARENT_TABS)}
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
