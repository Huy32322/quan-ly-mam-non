import { useState } from 'react'
import { Alert, Button, Checkbox, ConfigProvider, Form, Input, Spin } from 'antd'
import { EyeInvisibleOutlined } from '@ant-design/icons'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { trangChuCua, useAuth } from '../../auth/authContext'
import { THEME_CONG_KHAI } from '../public/wishAngle'
import Brand from '../../components/Brand'
import '../public/congKhai.css'
import anhMinhHoa from '../../assets/wish-angle/dang-nhap-minh-hoa.jpg'
import iconAdmin from '../../assets/wish-angle/vai-tro-admin.svg'
import iconGiaoVien from '../../assets/wish-angle/vai-tro-giao-vien.svg'
import iconPhuHuynh from '../../assets/wish-angle/vai-tro-phu-huynh.svg'
import chamVang from '../../assets/wish-angle/cham-vang.svg'
import iconNguoiDung from '../../assets/wish-angle/nguoi-dung.svg'
import iconKhoa from '../../assets/wish-angle/khoa.svg'
import iconHienMatKhau from '../../assets/wish-angle/hien-mat-khau.svg'
import muiTenVao from '../../assets/wish-angle/mui-ten-vao.svg'
import muiTenVe from '../../assets/wish-angle/mui-ten-ve.svg'

/** Ba vai trò; ở chế độ dev bấm vào chip để điền sẵn tài khoản demo (mật khẩu 123456). */
const VAI_TRO = [
  { ten: 'Ban Giám hiệu', icon: iconAdmin, demo: 'admin' },
  { ten: 'Giáo viên', icon: iconGiaoVien, demo: 'gv01' },
  { ten: 'Phụ huynh', icon: iconPhuHuynh, demo: 'ph01' },
]

const icon = (src) => <img src={src} alt="" width={20} height={20} />

/** Cổng đăng nhập tập trung: tự điều hướng vào phân hệ theo vai trò tài khoản. */
export default function LoginPage() {
  const { trangThai, nguoiDung, dangNhap } = useAuth()
  const location = useLocation()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)
  const [loi, setLoi] = useState(null)

  if (trangThai === 'dang-tai') {
    return <Spin fullscreen description="Đang tải..." />
  }
  if (trangThai === 'da-dang-nhap') {
    // Điều hướng sau đăng nhập chỉ đặt ở đây: dangNhap() đổi trạng thái là trang render lại vào nhánh này ngay.
    const trangChu = trangChuCua(nguoiDung.vaiTro)
    const from = location.state?.from
    // Chỉ quay lại trang cũ nếu trang đó thuộc phân hệ của vai trò vừa đăng nhập
    const thuocPhanHe = from === trangChu || from?.startsWith(`${trangChu}/`)
    return <Navigate to={thuocPhanHe ? from : trangChu} replace />
  }

  const onFinish = async ({ dinhDanh, matKhau, ghiNho }) => {
    setDangGui(true)
    setLoi(null)
    try {
      await dangNhap(dinhDanh.trim(), matKhau, !!ghiNho)
    } catch (err) {
      setLoi(err.message)
      setDangGui(false)
    }
  }

  const dienDemo = (ten) => form.setFieldsValue({ dinhDanh: ten, matKhau: '123456' })

  return (
    <ConfigProvider theme={THEME_CONG_KHAI}>
      <div className="wa-trang wa-dang-nhap">
        <aside className="wa-dn-trai">
          <Brand daDu to="/" />

          <div className="wa-dn-giua">
            <h2>Cùng con lớn khôn,<br />cùng nhau kết nối.</h2>
            <p>Gắn kết nhà trường và gia đình,<br />vun đắp những năm tháng đầu đời của con.</p>
            <img className="wa-dn-minh-hoa" src={anhMinhHoa} width={608} height={354}
              alt="Cô giáo đón hai bé đến trường cùng ba mẹ" />
          </div>

          <div className="wa-dn-vai-tro">
            <p>Một hệ thống, ba vai trò đồng hành</p>
            <div className="wa-dn-chip">
              {VAI_TRO.map((v) => (import.meta.env.DEV ? (
                <button key={v.ten} type="button" onClick={() => dienDemo(v.demo)}
                  title={`Điền tài khoản demo ${v.demo} / 123456`}>
                  {icon(v.icon)}{v.ten}
                </button>
              ) : (
                <span key={v.ten}>{icon(v.icon)}{v.ten}</span>
              )))}
            </div>
          </div>
        </aside>

        <main className="wa-dn-phai">
          <div className="wa-dn-hop">
            <div className="wa-dn-chao"><img src={chamVang} alt="" width={7} height={7} />CHÀO MỪNG TRỞ LẠI</div>
            <h1>Đăng nhập Hệ thống</h1>
            <p className="wa-dn-mo-ta">Vui lòng đăng nhập để truy cập cổng thông tin trường mầm non</p>

            {loi && <Alert type="error" showIcon title={loi} style={{ marginBottom: 20 }} />}
            <Form form={form} layout="vertical" size="large" onFinish={onFinish} requiredMark={false}
              disabled={dangGui} initialValues={{ ghiNho: false }}>
              <Form.Item name="dinhDanh" label="Tên đăng nhập hoặc Số điện thoại"
                rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên đăng nhập hoặc số điện thoại' }]}>
                <Input prefix={icon(iconNguoiDung)} placeholder="Nhập tên đăng nhập hoặc số điện thoại"
                  autoComplete="username" />
              </Form.Item>
              <Form.Item name="matKhau" label="Mật khẩu"
                rules={[{ required: true, message: 'Vui lòng nhập mật khẩu' }]}>
                <Input.Password prefix={icon(iconKhoa)} placeholder="Nhập mật khẩu" autoComplete="current-password"
                  iconRender={(hien) => (hien
                    ? <EyeInvisibleOutlined style={{ fontSize: 18, color: '#475569' }} />
                    : icon(iconHienMatKhau))} />
              </Form.Item>
              <div className="wa-dn-hang">
                <Form.Item name="ghiNho" valuePropName="checked" noStyle>
                  <Checkbox>Ghi nhớ đăng nhập</Checkbox>
                </Form.Item>
                <div className="wa-dn-quen">
                  <Link to="/quen-mat-khau">Quên mật khẩu?</Link>
                  <small>(Khôi phục qua Email/OTP)</small>
                </div>
              </div>
              <Button type="primary" htmlType="submit" block loading={dangGui} className="wa-dn-nut"
                iconPlacement="end" icon={dangGui ? undefined : <img src={muiTenVao} alt="" width={19} height={19} />}>
                Đăng nhập
              </Button>
            </Form>

            <Link to="/" className="wa-dn-ve">
              <img src={muiTenVe} alt="" width={18} height={18} />Quay lại Trang chủ nhà trường
            </Link>
          </div>
        </main>
      </div>
    </ConfigProvider>
  )
}
