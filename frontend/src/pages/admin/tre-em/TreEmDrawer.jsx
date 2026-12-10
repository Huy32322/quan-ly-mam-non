import { useEffect, useState } from 'react'
import { App, Avatar, Button, DatePicker, Drawer, Form, Input, Radio, Select, Space, Typography, Upload } from 'antd'
import { CameraOutlined, UserOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'
import ChonPhuHuynh from './ChonPhuHuynh'
import { guiCoXacNhanTuoi, nhanLop } from './tienIch'

const NGAY = 'DD/MM/YYYY'
const KIEU_ANH = ['image/jpeg', 'image/png', 'image/webp']
const ANH_TOI_DA = 5 * 1024 * 1024

/**
 * Thêm / sửa hồ sơ trẻ. `tre` = null khi thêm mới.
 * Ảnh chọn xong chỉ xem trước; bấm Lưu thì lưu hồ sơ rồi mới tải ảnh lên (trẻ mới cần có mã trước).
 */
export default function TreEmDrawer({ tre, dsLop, maLopMacDinh, onClose, onDaLuu }) {
  const { message, modal } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)
  const [anhMoi, setAnhMoi] = useState(null) // { file, xemTruoc }

  useEffect(() => () => anhMoi && URL.revokeObjectURL(anhMoi.xemTruoc), [anhMoi])

  const giaTriDau = tre
    ? { ...tre, ngaySinh: dayjs(tre.ngaySinh) }
    : { gioiTinh: 'Nam', maLop: maLopMacDinh }

  const optionsLop = dsLop.map((l) => ({ value: l.maLop, label: nhanLop(l) }))
  if (tre && !optionsLop.some((o) => o.value === tre.maLop)) {
    optionsLop.unshift({ value: tre.maLop, label: `${tre.tenLop} – ${tre.tenKhoi} (${tre.tenNamHoc})` })
  }

  const chonAnh = (file) => {
    if (!KIEU_ANH.includes(file.type)) message.error('Chỉ nhận ảnh JPG, PNG hoặc WEBP')
    else if (file.size > ANH_TOI_DA) message.error('Ảnh tối đa 5MB')
    else setAnhMoi({ file, xemTruoc: URL.createObjectURL(file) })
    return Upload.LIST_IGNORE // không tự tải lên, không giữ danh sách file
  }

  const luu = async () => {
    let v
    try {
      v = await form.validateFields()
    } catch {
      return
    }
    const body = { ...v, ngaySinh: v.ngaySinh.format('YYYY-MM-DD') }
    setDangGui(true)
    try {
      const kq = await guiCoXacNhanTuoi(modal, (boQuaCanhBaoTuoi) => (tre
        ? adminApi.suaTreEm(tre.maTre, { ...body, boQuaCanhBaoTuoi })
        : adminApi.taoTreEm({ ...body, boQuaCanhBaoTuoi })))
      if (!kq) return // admin chọn lại lớp

      let loiAnh = null
      if (anhMoi) {
        try {
          await adminApi.taiAnhTre(kq.maTre, anhMoi.file)
        } catch (err) {
          loiAnh = err
        }
      }
      message.success(tre ? `Đã cập nhật hồ sơ ${kq.hoTen}` : `Đã thêm trẻ ${kq.hoTen} – mã ${kq.maHocSinh}`)
      if (loiAnh) message.warning(`Hồ sơ đã lưu nhưng chưa tải được ảnh: ${loiAnh.message}`)
      onDaLuu()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Drawer open size={560} onClose={onClose}
      title={tre ? `Hồ sơ ${tre.hoTen} – ${tre.maHocSinh}` : 'Thêm hồ sơ trẻ'}
      footer={(
        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
          <Button onClick={onClose}>Hủy</Button>
          <Button type="primary" loading={dangGui} onClick={luu}>Lưu</Button>
        </div>
      )}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 20 }}>
        <Avatar size={88} src={anhMoi?.xemTruoc ?? tre?.anhDaiDien ?? undefined} icon={<UserOutlined />} alt="Ảnh đại diện" />
        <div>
          <Upload accept=".jpg,.jpeg,.png,.webp" showUploadList={false} beforeUpload={chonAnh}>
            <Button icon={<CameraOutlined />}>{tre?.anhDaiDien || anhMoi ? 'Đổi ảnh' : 'Chọn ảnh'}</Button>
          </Upload>
          <Typography.Paragraph type="secondary" style={{ margin: '6px 0 0', fontSize: 12 }}>
            {anhMoi ? `Đã chọn: ${anhMoi.file.name} – sẽ tải lên khi bấm Lưu` : 'JPG, PNG hoặc WEBP, tối đa 5MB'}
          </Typography.Paragraph>
        </div>
      </div>

      <Form form={form} layout="vertical" initialValues={giaTriDau}>
        <Space size="middle" align="start" style={{ display: 'flex' }}>
          <Form.Item name="hoTen" label="Họ tên" style={{ width: 300 }}
            rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ tên' }]}>
            <Input maxLength={100} />
          </Form.Item>
          <Form.Item name="biDanh" label="Tên ở nhà" style={{ width: 180 }}>
            <Input maxLength={50} />
          </Form.Item>
        </Space>
        <Space size="large" align="start">
          <Form.Item name="ngaySinh" label="Ngày sinh" rules={[{ required: true, message: 'Vui lòng chọn ngày sinh' }]}>
            <DatePicker format={NGAY} disabledDate={(d) => !d.isBefore(dayjs(), 'day')} />
          </Form.Item>
          <Form.Item name="gioiTinh" label="Giới tính" rules={[{ required: true }]}>
            <Radio.Group options={['Nam', 'Nữ']} />
          </Form.Item>
        </Space>
        <Form.Item name="maLop" label="Lớp" rules={[{ required: true, message: 'Vui lòng chọn lớp' }]}
          extra={tre ? 'Đổi lớp nhiều trẻ cùng lúc (lên lớp cuối năm): chọn trẻ trong bảng rồi bấm "Chuyển / lên lớp".' : undefined}>
          <Select options={optionsLop} placeholder="Chọn lớp" />
        </Form.Item>
        <Form.Item name="maPhuHuynh" label="Phụ huynh" rules={[{ required: true, message: 'Vui lòng chọn phụ huynh' }]}
          extra="Chưa có tài khoản phụ huynh? Tạo ở mục Tài khoản & Nhân sự trước.">
          <ChonPhuHuynh banDau={tre && {
            maPhuHuynh: tre.maPhuHuynh, hoTen: tre.tenPhuHuynh, quanHeVoiTre: tre.quanHePhuHuynh, soDienThoai: tre.sdtPhuHuynh,
          }} />
        </Form.Item>
        <Form.Item name="tienSuDiUng" label="Tiền sử dị ứng"
          extra="Giáo viên và bếp sẽ thấy cảnh báo này khi điểm danh, lên thực đơn.">
          <Input.TextArea rows={2} maxLength={500} showCount placeholder="VD: Dị ứng tôm, cua" />
        </Form.Item>
        <Form.Item name="nguoiDuaDonChoPhep" label="Người được phép đưa đón">
          <Input.TextArea rows={2} maxLength={500} showCount placeholder="VD: Bà ngoại Trần Thị B – 0909 xxx xxx" />
        </Form.Item>
      </Form>
    </Drawer>
  )
}
