import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, App, Button, Card, Form, Input, Result } from 'antd'
import { MailOutlined } from '@ant-design/icons'
import Brand from '../../components/Brand'
import authApi from '../../api/authApi'
import { hienLoi } from '../../utils/loiForm'

const CHO_GUI_LAI = 60

/**
 * Quên mật khẩu: (1) nhập tên đăng nhập / SĐT / email -> mã 6 số gửi tới email của tài khoản,
 * (2) nhập mã + mật khẩu mới. Bước 1 luôn báo giống nhau (không cho biết tài khoản có tồn tại không).
 */
export default function QuenMatKhauPage() {
  const { message } = App.useApp()
  const [form1] = Form.useForm()
  const [form2] = Form.useForm()
  const [dinhDanh, setDinhDanh] = useState(null)
  const [dangGui, setDangGui] = useState(false)
  const [conLai, setConLai] = useState(0)
  const [xong, setXong] = useState(false)

  useEffect(() => {
    if (conLai <= 0) return undefined
    const t = setTimeout(() => setConLai((s) => s - 1), 1000)
    return () => clearTimeout(t)
  }, [conLai])

  const guiMa = async (giaTri) => {
    setDangGui(true)
    try {
      await authApi.quenMatKhau(giaTri)
      setDinhDanh(giaTri)
      setConLai(CHO_GUI_LAI)
    } catch (err) {
      hienLoi(err, { form: form1, message })
    } finally {
      setDangGui(false)
    }
  }

  const datLai = async ({ maOtp, matKhauMoi }) => {
    setDangGui(true)
    try {
      await authApi.datLaiMatKhau({ dinhDanh, maOtp: maOtp.trim(), matKhauMoi })
      setXong(true)
    } catch (err) {
      hienLoi(err, { form: form2, message })
    } finally {
      setDangGui(false)
    }
  }

  let noiDung
  if (xong) {
    noiDung = (
      <Result status="success" title="Đã đặt lại mật khẩu"
        subTitle="Các thiết bị đang đăng nhập đã được đăng xuất. Hãy đăng nhập bằng mật khẩu mới."
        extra={<Link to="/dang-nhap"><Button type="primary">Đăng nhập</Button></Link>} />
    )
  } else if (!dinhDanh) {
    noiDung = (
      <>
        <h2 className="tieu-de-the">Quên mật khẩu</h2>
        <p className="phu">Nhập tên đăng nhập, số điện thoại hoặc email. Mã xác nhận sẽ được gửi tới email đã đăng ký
          của tài khoản.</p>
        {/* key: 2 bước khác Form, không để React dùng lại Form của bước trước (form2 sẽ không được gắn) */}
        <Form key="buoc-1" form={form1} layout="vertical" size="large" requiredMark={false} disabled={dangGui}
          onFinish={(v) => guiMa(v.dinhDanh.trim())}>
          <Form.Item name="dinhDanh" label="Tên đăng nhập, số điện thoại hoặc email"
            rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên đăng nhập, số điện thoại hoặc email' }]}>
            <Input prefix={<MailOutlined />} autoComplete="username" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={dangGui}>Gửi mã xác nhận</Button>
        </Form>
      </>
    )
  } else {
    noiDung = (
      <>
        <h2 className="tieu-de-the">Đặt lại mật khẩu</h2>
        <Alert type="info" showIcon style={{ marginBottom: 16 }}
          title="Nếu thông tin đúng và tài khoản đã đăng ký email, mã 6 số đã được gửi tới email đó."
          description="Mã có hiệu lực 10 phút. Không thấy email? Kiểm tra hộp thư Spam hoặc liên hệ nhà trường." />
        <Form key="buoc-2" form={form2} layout="vertical" size="large" onFinish={datLai} requiredMark={false} disabled={dangGui}>
          <Form.Item name="maOtp" label="Mã xác nhận"
            rules={[{ required: true, message: 'Vui lòng nhập mã xác nhận' },
              { pattern: /^\s*\d{6}\s*$/, message: 'Mã xác nhận gồm 6 chữ số' }]}>
            <Input inputMode="numeric" autoComplete="one-time-code" maxLength={6} placeholder="6 chữ số" />
          </Form.Item>
          <Form.Item name="matKhauMoi" label="Mật khẩu mới"
            rules={[{ required: true, message: 'Vui lòng nhập mật khẩu mới' },
              { min: 6, max: 72, message: 'Mật khẩu mới từ 6 đến 72 ký tự' }]}>
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Form.Item name="xacNhan" label="Nhập lại mật khẩu mới" dependencies={['matKhauMoi']}
            rules={[{ required: true, message: 'Vui lòng nhập lại mật khẩu mới' },
              ({ getFieldValue }) => ({
                validator: (_, v) => (!v || v === getFieldValue('matKhauMoi')
                  ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại không khớp'))),
              })]}>
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={dangGui}>Đặt lại mật khẩu</Button>
        </Form>
        <div className="quen-mk-chan">
          <Button type="link" disabled={conLai > 0 || dangGui} onClick={() => guiMa(dinhDanh)}>
            {conLai > 0 ? `Gửi lại mã sau ${conLai} giây` : 'Gửi lại mã'}
          </Button>
          <Button type="link" onClick={() => { setDinhDanh(null); form2.resetFields() }}>Đổi tài khoản</Button>
        </div>
      </>
    )
  }

  return (
    <div className="trang-xac-thuc">
      <Card style={{ width: '100%', maxWidth: 420 }}>
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: 16 }}>
          <Brand />
        </div>
        {noiDung}
        <div style={{ marginTop: 12, textAlign: 'center' }}>
          <Link to="/dang-nhap">← Quay lại đăng nhập</Link>
        </div>
      </Card>
    </div>
  )
}
