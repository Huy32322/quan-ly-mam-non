import { useCallback, useState } from 'react'
import { App, Button, Form, Input, Popconfirm, Radio, Select } from 'antd'
import { NotificationOutlined, SendOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'

const DOI_TUONG = [
  { value: 'PHU_HUYNH', label: 'Phụ huynh' },
  { value: 'GIAO_VIEN', label: 'Giáo viên' },
  { value: 'TAT_CA', label: 'Phụ huynh và giáo viên' },
]
const PHAM_VI = [
  { value: 'TOAN_TRUONG', label: 'Toàn trường' },
  { value: 'KHOI', label: 'Theo khối' },
  { value: 'LOP', label: 'Theo lớp' },
]
const taiLop = () => adminApi.getLopHoc()

/**
 * Gửi thông báo nội bộ (loại NoiBo) tới phụ huynh / giáo viên của toàn trường, 1 khối hoặc 1 lớp (năm học hiện hành).
 * Mỗi người nhận 1 dòng riêng (đếm được đã đọc), đẩy realtime ngay.
 */
export default function GuiThongBaoTab({ onDaGui }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const khoi = useTaiDuLieu(adminApi.getKhoiLop)
  const lop = useTaiDuLieu(taiLop)
  const [dangGui, setDangGui] = useState(false)
  const doiTuong = Form.useWatch('doiTuong', form)
  const phamVi = Form.useWatch('phamVi', form)
  const maKhoi = Form.useWatch('maKhoi', form)
  const maLop = Form.useWatch('maLop', form)
  const tieuDe = Form.useWatch('tieuDe', form)
  const noiDung = Form.useWatch('noiDung', form)

  const thieuChon = (phamVi === 'KHOI' && !maKhoi) || (phamVi === 'LOP' && !maLop)
  // Xem trước số người nhận mỗi khi đổi phạm vi (useTaiDuLieu bỏ kết quả của lần gọi cũ)
  const hamDem = useCallback(() => (!doiTuong || !phamVi || thieuChon ? Promise.resolve(null)
    : adminApi.demNguoiNhan({ doiTuong, phamVi, maKhoi: phamVi === 'KHOI' ? maKhoi : undefined,
      maLop: phamVi === 'LOP' ? maLop : undefined })), [doiTuong, phamVi, maKhoi, maLop, thieuChon])
  const dem = useTaiDuLieu(hamDem)
  const soNguoiNhan = dem.loi || dem.dangTai ? null : dem.data?.soNguoiNhan ?? null

  const gui = async (v) => {
    setDangGui(true)
    try {
      const kq = await adminApi.guiThongBao({ ...v, tieuDe: v.tieuDe.trim(), noiDung: v.noiDung.trim() })
      message.success(`Đã gửi thông báo tới ${kq.soNguoiNhan} người`)
      form.setFieldsValue({ tieuDe: '', noiDung: '' })
      onDaGui?.()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const tenPhamVi = phamVi === 'LOP' ? `lớp ${lop.data?.find((l) => l.maLop === maLop)?.tenLop ?? ''}`
    : phamVi === 'KHOI' ? (khoi.data?.find((k) => k.maKhoi === maKhoi)?.tenKhoi ?? '') : 'toàn trường'

  return (
    <div className="gui-thong-bao">
      <Form form={form} layout="vertical" onFinish={gui} requiredMark={false}
        initialValues={{ doiTuong: 'PHU_HUYNH', phamVi: 'TOAN_TRUONG' }}>
        <Form.Item name="doiTuong" label="Người nhận">
          <Radio.Group options={DOI_TUONG} />
        </Form.Item>
        <Form.Item name="phamVi" label="Phạm vi">
          <Radio.Group options={PHAM_VI} />
        </Form.Item>
        {phamVi === 'KHOI' && (
          <Form.Item name="maKhoi" label="Khối" rules={[{ required: true, message: 'Vui lòng chọn khối' }]}>
            <Select style={{ maxWidth: 280 }} loading={khoi.dangTai} placeholder="Chọn khối"
              options={(khoi.data ?? []).map((k) => ({ value: k.maKhoi, label: k.tenKhoi }))} />
          </Form.Item>
        )}
        {phamVi === 'LOP' && (
          <Form.Item name="maLop" label="Lớp" rules={[{ required: true, message: 'Vui lòng chọn lớp' }]}>
            <Select style={{ maxWidth: 280 }} loading={lop.dangTai} placeholder="Chọn lớp" showSearch optionFilterProp="label"
              options={(lop.data ?? []).map((l) => ({ value: l.maLop, label: l.tenLop }))} />
          </Form.Item>
        )}
        <Form.Item name="tieuDe" label="Tiêu đề"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tiêu đề' }, { max: 200 }]}>
          <Input maxLength={200} placeholder="VD: Họp phụ huynh cuối học kỳ I" />
        </Form.Item>
        <Form.Item name="noiDung" label="Nội dung"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập nội dung' }]}>
          <Input.TextArea maxLength={4000} showCount autoSize={{ minRows: 4, maxRows: 10 }} />
        </Form.Item>
        <div className="gui-thong-bao-chan">
          <span className="so-nguoi-nhan" aria-live="polite">
            {soNguoiNhan == null ? (dem.dangTai ? 'Đang đếm số người nhận...' : 'Chọn phạm vi để xem số người nhận')
              : soNguoiNhan === 0 ? 'Phạm vi này chưa có người nhận nào'
                : `Sẽ gửi tới ${soNguoiNhan} người (${tenPhamVi})`}
          </span>
          <Popconfirm title={`Gửi thông báo tới ${soNguoiNhan ?? 0} người?`}
            description="Thông báo đến ngay trên ứng dụng của người nhận, không thu hồi được."
            okText="Gửi" cancelText="Không" disabled={!soNguoiNhan}
            onConfirm={() => form.submit()}>
            <Button type="primary" icon={<SendOutlined />} loading={dangGui} disabled={!soNguoiNhan}>Gửi thông báo</Button>
          </Popconfirm>
        </div>
      </Form>

      <aside className="xem-truoc-thong-bao" aria-label="Xem trước thông báo">
        <div className="tieu-de-nho">Xem trước trên điện thoại</div>
        <div className="khung-xem-truoc">
          <span className="muc-thong-bao-icon"><NotificationOutlined /></span>
          <div>
            <div className="tieu-de">{tieuDe?.trim() || 'Tiêu đề thông báo'}</div>
            <div className="noi-dung">{noiDung?.trim() || 'Nội dung thông báo sẽ hiện ở đây.'}</div>
          </div>
        </div>
      </aside>
    </div>
  )
}
