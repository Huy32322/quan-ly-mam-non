import { useCallback, useState } from 'react'
import { Alert, App, Button, Drawer, Empty, Form, Popconfirm, Select, Spin, Tag, Typography } from 'antd'
import { DeleteOutlined, UserAddOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'

const CHU_NHIEM = 'Giáo viên chủ nhiệm'
const VAI_TRO = [{ value: CHU_NHIEM }, { value: 'Giáo viên phụ' }]

/** Phân công giáo viên cho một lớp. Mọi quy tắc (1 chủ nhiệm/lớp...) do backend kiểm tra và báo lỗi rõ ràng. */
export default function PhanCongDrawer({ lop, onClose, onThayDoi }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)

  const taiPhanCong = useCallback(() => adminApi.getPhanCong(lop.maLop), [lop.maLop])
  const phanCong = useTaiDuLieu(taiPhanCong)
  const taiGiaoVien = useCallback(() => adminApi.getGiaoVien({ hoatDong: true, kichThuoc: 100 }), [])
  const giaoVien = useTaiDuLieu(taiGiaoVien)

  const daCo = new Set((phanCong.data ?? []).map((p) => p.maGiaoVien))
  const coChuNhiem = (phanCong.data ?? []).some((p) => p.vaiTroLop === CHU_NHIEM)
  const luaChonGv = (giaoVien.data?.items ?? [])
    .filter((g) => !daCo.has(g.maGiaoVien))
    .map((g) => ({
      value: g.maGiaoVien,
      label: g.lopPhuTrach.length ? `${g.hoTen} (đang dạy: ${g.lopPhuTrach.join(', ')})` : g.hoTen,
    }))

  const them = async (v) => {
    setDangGui(true)
    try {
      await adminApi.phanCong(lop.maLop, v)
      message.success('Đã phân công giáo viên')
      form.resetFields()
      phanCong.taiLai()
      giaoVien.taiLai()
      onThayDoi()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const huy = async (p) => {
    try {
      await adminApi.huyPhanCong(p.maPhanCong)
      message.success(`Đã hủy phân công ${p.hoTenGiaoVien}`)
      phanCong.taiLai()
      giaoVien.taiLai()
      onThayDoi()
    } catch (err) {
      message.error(err.message)
    }
  }

  return (
    <Drawer open title={`Phân công giáo viên – ${lop.tenLop}`} size={520} onClose={onClose}>
      {phanCong.loi && <Alert type="error" showIcon title={phanCong.loi.message} style={{ marginBottom: 16 }} />}
      {/* Không dùng antd List: đã bị đánh dấu ngừng hỗ trợ ở antd 6 */}
      <Spin spinning={phanCong.dangTai}>
        {(phanCong.data ?? []).length === 0 && !phanCong.dangTai && <Empty description="Lớp chưa có giáo viên" />}
        {(phanCong.data ?? []).map((p) => (
          <div key={p.maPhanCong} data-testid="phan-cong" style={{ display: 'flex', alignItems: 'center',
            justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid #f0f0f0' }}>
            <div>
              <Typography.Text strong>{p.hoTenGiaoVien}</Typography.Text>
              <div><Tag color={p.vaiTroLop === CHU_NHIEM ? 'green' : 'default'}>{p.vaiTroLop}</Tag></div>
            </div>
            <Popconfirm title={`Hủy phân công ${p.hoTenGiaoVien}?`}
              description="Giáo viên sẽ không còn xem/điểm danh được lớp này." okText="Hủy phân công"
              okButtonProps={{ danger: true }} cancelText="Không" onConfirm={() => huy(p)}>
              <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Hủy phân công ${p.hoTenGiaoVien}`} />
            </Popconfirm>
          </div>
        ))}
      </Spin>

      <Form form={form} layout="vertical" onFinish={them} style={{ marginTop: 24 }}
        initialValues={{ vaiTroLop: coChuNhiem ? 'Giáo viên phụ' : CHU_NHIEM }} key={coChuNhiem ? 'co-cn' : 'chua-cn'}>
        <Form.Item name="maGiaoVien" label="Giáo viên" rules={[{ required: true, message: 'Vui lòng chọn giáo viên' }]}>
          <Select showSearch={{ optionFilterProp: 'label' }} placeholder="Chọn giáo viên đang hoạt động"
            options={luaChonGv} loading={giaoVien.dangTai} />
        </Form.Item>
        <Form.Item name="vaiTroLop" label="Vai trò trong lớp" rules={[{ required: true }]}>
          <Select options={VAI_TRO} />
        </Form.Item>
        <Button type="primary" htmlType="submit" icon={<UserAddOutlined />} loading={dangGui}>Phân công</Button>
      </Form>
    </Drawer>
  )
}
