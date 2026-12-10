import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, App, Avatar, Button, Descriptions, Form, Input, Skeleton, Tag, Upload } from 'antd'
import { CameraOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons'
import taiKhoanApi from '../../api/taiKhoanApi'
import { useAuth } from '../../auth/authContext'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'
import { hienLoi } from '../../utils/loiForm'
import nenAnh from '../../utils/nenAnh'
import DoiMatKhauForm from './DoiMatKhauForm'

const TEN_VAI_TRO = { Admin: 'Quản trị viên', GiaoVien: 'Giáo viên', PhuHuynh: 'Phụ huynh' }
const NGAY = 'DD/MM/YYYY'

function thongTinTheoVaiTro(hs) {
  if (hs.vaiTro === 'GiaoVien') {
    return [
      { key: 'gt', label: 'Giới tính', children: hs.gioiTinh },
      { key: 'ns', label: 'Ngày sinh', children: hs.ngaySinh && dayjs(hs.ngaySinh).format(NGAY) },
      { key: 'cm', label: 'Chuyên môn', children: hs.chuyenMon },
      { key: 'vl', label: 'Ngày vào làm', children: hs.ngayVaoLam && dayjs(hs.ngayVaoLam).format(NGAY) },
    ]
  }
  if (hs.vaiTro === 'PhuHuynh') return [{ key: 'qh', label: 'Quan hệ với trẻ', children: hs.quanHeVoiTre }]
  return []
}

/** Hồ sơ cá nhân (mọi vai trò): ảnh đại diện, email nhận mã quên mật khẩu, địa chỉ (phụ huynh), đổi mật khẩu. */
export default function HoSoCaNhanPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const { capNhatNguoiDung, dangXuat } = useAuth()
  const { data: hs, loi, taiLai } = useTaiDuLieu(taiKhoanApi.getHoSo)
  const [form] = Form.useForm()
  const [dangLuu, setDangLuu] = useState(false)
  const [dangTaiAnh, setDangTaiAnh] = useState(false)
  const laPhuHuynh = hs?.vaiTro === 'PhuHuynh'

  useEffect(() => {
    if (hs) form.setFieldsValue({ email: hs.email ?? '', diaChi: hs.diaChi ?? '', ngheNghiep: hs.ngheNghiep ?? '' })
  }, [hs, form])

  const luu = async (v) => {
    setDangLuu(true)
    try {
      await taiKhoanApi.capNhatHoSo(laPhuHuynh ? v : { email: v.email })
      message.success('Đã lưu thông tin')
      taiLai()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangLuu(false)
    }
  }

  const doiAnh = useCallback(async (file) => {
    setDangTaiAnh(true)
    try {
      const moi = await taiKhoanApi.doiAnhDaiDien(await nenAnh(file))
      capNhatNguoiDung({ anhDaiDien: moi.anhDaiDien })
      message.success('Đã đổi ảnh đại diện')
      taiLai()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangTaiAnh(false)
    }
    return false
  }, [capNhatNguoiDung, message, taiLai])

  const onDangXuat = async () => {
    await dangXuat()
    navigate('/dang-nhap', { replace: true })
  }

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (!hs) return <Skeleton active avatar />

  return (
    <div className={laPhuHuynh ? 'ho-so ho-so-hep' : 'ho-so'}>
      <section className="ho-so-the ho-so-dau">
        <Avatar size={88} src={hs.anhDaiDien} icon={<UserOutlined />} alt={`Ảnh đại diện ${hs.hoTen}`} />
        <div className="ho-so-ten">
          <h2>{hs.hoTen}</h2>
          <Tag color="green">{TEN_VAI_TRO[hs.vaiTro]}</Tag>
          <div className="phu">Tên đăng nhập: <strong>{hs.tenDangNhap}</strong> · SĐT: {hs.soDienThoai}</div>
          <Upload accept="image/jpeg,image/png,image/webp" showUploadList={false} beforeUpload={doiAnh}>
            <Button size="small" icon={<CameraOutlined />} loading={dangTaiAnh} style={{ marginTop: 8 }}>
              Đổi ảnh đại diện
            </Button>
          </Upload>
        </div>
      </section>

      <section className="ho-so-the">
        <h3>Thông tin liên hệ</h3>
        {thongTinTheoVaiTro(hs).length > 0 && (
          <Descriptions column={1} size="small" items={thongTinTheoVaiTro(hs)} style={{ marginBottom: 12 }} />
        )}
        <Form form={form} layout="vertical" onFinish={luu} requiredMark={false}>
          <Form.Item name="email" label="Email" extra="Dùng để nhận mã xác nhận khi quên mật khẩu"
            rules={[{ type: 'email', message: 'Email không hợp lệ' }, { max: 100, message: 'Email tối đa 100 ký tự' }]}>
            <Input autoComplete="email" inputMode="email" placeholder="vd: me.be.an@gmail.com" />
          </Form.Item>
          {laPhuHuynh && (
            <>
              <Form.Item name="diaChi" label="Địa chỉ"
                rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập địa chỉ' }, { max: 255 }]}>
                <Input.TextArea autoSize={{ minRows: 1, maxRows: 3 }} />
              </Form.Item>
              <Form.Item name="ngheNghiep" label="Nghề nghiệp" rules={[{ max: 100 }]}>
                <Input />
              </Form.Item>
            </>
          )}
          <Button type="primary" htmlType="submit" loading={dangLuu}>Lưu thông tin</Button>
        </Form>
        <p className="phu" style={{ marginTop: 12, marginBottom: 0 }}>
          Họ tên và số điện thoại đăng nhập do nhà trường quản lý: liên hệ văn phòng nếu cần thay đổi.
        </p>
      </section>

      <section className="ho-so-the">
        <h3>Đổi mật khẩu</h3>
        <DoiMatKhauForm />
      </section>

      {laPhuHuynh && (
        <Button block danger icon={<LogoutOutlined />} onClick={onDangXuat} style={{ marginBottom: 16 }}>
          Đăng xuất
        </Button>
      )}
    </div>
  )
}
