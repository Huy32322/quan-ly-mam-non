import { Navigate, Route, Routes } from 'react-router-dom'
import PublicLayout from './layouts/PublicLayout'
import AdminLayout from './layouts/AdminLayout'
import TeacherLayout from './layouts/TeacherLayout'
import ParentLayout from './layouts/ParentLayout'
import HomePage from './pages/public/HomePage'
import LoginPage from './pages/auth/LoginPage'
import ComingSoon from './components/ComingSoon'
import NotFoundPage from './pages/NotFoundPage'
import ProtectedRoute from './routes/ProtectedRoute'
import { ADMIN_MENU, PARENT_EXTRA, PARENT_TABS, TEACHER_MENU } from './routes/menus'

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

      <Route element={<ProtectedRoute vaiTro="Admin" />}>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Navigate to="tong-quan" replace />} />
          {placeholderRoutes(ADMIN_MENU)}
        </Route>
      </Route>

      <Route element={<ProtectedRoute vaiTro="GiaoVien" />}>
        <Route path="/giao-vien" element={<TeacherLayout />}>
          <Route index element={<Navigate to="lop-cua-toi" replace />} />
          {placeholderRoutes(TEACHER_MENU)}
        </Route>
      </Route>

      <Route element={<ProtectedRoute vaiTro="PhuHuynh" />}>
        <Route path="/phu-huynh" element={<ParentLayout />}>
          <Route index element={<Navigate to="trang-chu" replace />} />
          {placeholderRoutes([...PARENT_TABS, ...PARENT_EXTRA])}
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
