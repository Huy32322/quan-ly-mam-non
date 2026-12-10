import { useState } from 'react'
import dayjs from 'dayjs'
import { App, Button, Checkbox, Form, Input, InputNumber, Modal, Popconfirm } from 'antd'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'

/**
 * Soạn / sửa thực đơn 1 ngày của 1 khối. Có thể lưu giống hệt cho các khối khác cùng ngày
 * (thực đơn các khối thường giống nhau, chỉ khác cách chế biến).
 */
export default function ThucDonModal({ ngay, khoi, dsKhoi, thucDon, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangLuu, setDangLuu] = useState(false)
  const khoiKhac = dsKhoi.filter((k) => k.maKhoi !== khoi.maKhoi)

  const luu = async ({ apDungThem = [], ...v }) => {
    setDangLuu(true)
    try {
      for (const maKhoi of [khoi.maKhoi, ...apDungThem]) {
        await adminApi.luuThucDon({ ...v, maKhoi, ngayApDung: ngay })
      }
      message.success(apDungThem.length ? `Đã lưu thực đơn cho ${apDungThem.length + 1} khối` : 'Đã lưu thực đơn')
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangLuu(false)
    }
  }

  const xoa = async () => {
    try {
      await adminApi.xoaThucDon(thucDon.maThucDon)
      message.success('Đã xóa thực đơn')
      onXong()
    } catch (err) {
      message.error(err.message)
    }
  }

  return (
    <Modal open title={`Thực đơn ${khoi.tenKhoi} - ${dayjs(ngay).format('dddd, DD/MM/YYYY')}`} onCancel={onClose}
      mask={{ closable: false }} width={560}
      footer={[
        thucDon && (
          <Popconfirm key="xoa" title="Xóa thực đơn ngày này?" okText="Xóa" cancelText="Không" onConfirm={xoa}>
            <Button danger style={{ float: 'left' }}>Xóa</Button>
          </Popconfirm>
        ),
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="luu" type="primary" loading={dangLuu} onClick={() => form.submit()}>Lưu thực đơn</Button>,
      ]}>
      <Form form={form} layout="vertical" onFinish={luu} requiredMark={false}
        initialValues={thucDon ?? { tongCalo: null }}>
        {[['buaSang', 'Bữa sáng', 'VD: Phở bò, sữa tươi'], ['buaTrua', 'Bữa trưa', 'VD: Cơm, cá sốt cà, canh bí đỏ, chuối'],
          ['buaXe', 'Bữa xế', 'VD: Bánh flan, sữa chua']].map(([ten, nhan, goiY]) => (
          <Form.Item key={ten} name={ten} label={nhan}
            rules={[{ required: true, whitespace: true, message: `Vui lòng nhập ${nhan.toLowerCase()}` }]}>
            <Input.TextArea autoSize={{ minRows: 1, maxRows: 3 }} maxLength={255} placeholder={goiY} />
          </Form.Item>
        ))}
        <div style={{ display: 'flex', gap: 12 }}>
          <Form.Item name="tongCalo" label="Tổng năng lượng (kcal)" style={{ width: 190 }}>
            <InputNumber min={1} max={3000} style={{ width: '100%' }} placeholder="VD: 1150" />
          </Form.Item>
          <Form.Item name="ghiChu" label="Ghi chú" style={{ flex: 1 }}>
            <Input maxLength={255} placeholder="VD: Chế biến mềm cho trẻ nhà trẻ" />
          </Form.Item>
        </div>
        {khoiKhac.length > 0 && (
          <Form.Item name="apDungThem" label="Lưu giống hệt cho khối khác (ghi đè thực đơn đã có của ngày này)"
            style={{ marginBottom: 0 }}>
            <Checkbox.Group options={khoiKhac.map((k) => ({ value: k.maKhoi, label: k.tenKhoi }))} />
          </Form.Item>
        )}
      </Form>
    </Modal>
  )
}
