import { useCallback, useState } from 'react'
import { Alert, App, Button, Form, Input, InputNumber, Modal, Popconfirm, Progress, Select, Space, Table, Tag, Tooltip, Typography } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined, TeamOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'
import PhanCongDrawer from './PhanCongDrawer'

const CHU_NHIEM = 'Giáo viên chủ nhiệm'
const taiDanhMuc = () => Promise.all([adminApi.getNamHoc(), adminApi.getKhoiLop()])

export default function LopHocTab() {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const danhMuc = useTaiDuLieu(taiDanhMuc)
  const [namHoc, khoiLop] = danhMuc.data ?? [[], []]
  const [maNamChon, setMaNamChon] = useState(null)
  const maNamHoc = maNamChon ?? namHoc.find((n) => n.dangHienHanh)?.maNamHoc ?? namHoc[0]?.maNamHoc

  const taiLop = useCallback(() => (maNamHoc ? adminApi.getLopHoc(maNamHoc) : Promise.resolve([])), [maNamHoc])
  const lop = useTaiDuLieu(taiLop)
  const [dangSua, setDangSua] = useState(null)
  const [dangGui, setDangGui] = useState(false)
  const [phanCongLop, setPhanCongLop] = useState(null)

  const moForm = (r) => {
    form.resetFields()
    form.setFieldsValue(r ?? { siSoToiDa: 25, maKhoi: khoiLop[0]?.maKhoi })
    setDangSua(r || {})
  }

  const luu = async () => {
    let v
    try {
      v = await form.validateFields()
    } catch {
      return
    }
    setDangGui(true)
    try {
      if (dangSua.maLop) await adminApi.suaLopHoc(dangSua.maLop, v)
      else await adminApi.taoLopHoc({ ...v, maNamHoc })
      message.success(dangSua.maLop ? 'Đã cập nhật lớp' : `Đã tạo lớp ${v.tenLop}`)
      setDangSua(null)
      lop.taiLai()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const xoa = async (r) => {
    try {
      await adminApi.xoaLopHoc(r.maLop)
      message.success(`Đã xóa lớp ${r.tenLop}`)
      lop.taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    { title: 'Lớp', dataIndex: 'tenLop', width: 130, render: (v) => <Typography.Text strong>{v}</Typography.Text> },
    { title: 'Khối', dataIndex: 'tenKhoi', width: 120 },
    { title: 'Phòng', dataIndex: 'phongHoc', width: 90 },
    {
      title: 'Sĩ số',
      key: 'si-so',
      width: 170,
      render: (_, r) => (
        <Tooltip title={`${r.siSo} trẻ đang học / tối đa ${r.siSoToiDa}`}>
          <Progress percent={Math.round((r.siSo * 100) / r.siSoToiDa)} size="small"
            format={() => `${r.siSo}/${r.siSoToiDa}`} status={r.siSo >= r.siSoToiDa ? 'exception' : 'normal'} />
        </Tooltip>
      ),
    },
    {
      title: 'Chủ nhiệm',
      key: 'chu-nhiem',
      render: (_, r) => r.giaoVien.find((g) => g.vaiTroLop === CHU_NHIEM)?.hoTenGiaoVien
        ?? <Tag color="orange">Chưa có</Tag>,
    },
    {
      title: 'Giáo viên phụ',
      key: 'gv-phu',
      render: (_, r) => r.giaoVien.filter((g) => g.vaiTroLop !== CHU_NHIEM).map((g) => g.hoTenGiaoVien).join(', ') || '–',
    },
    {
      title: 'Thao tác',
      key: 'thao-tac',
      width: 190,
      render: (_, r) => (
        <Space size={4}>
          <Button size="small" icon={<TeamOutlined />} onClick={() => setPhanCongLop(r)}
            aria-label={`Phân công ${r.tenLop}`}>Phân công</Button>
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${r.tenLop}`} onClick={() => moForm(r)} />
          </Tooltip>
          <Popconfirm title={`Xóa lớp ${r.tenLop}?`} description="Chỉ xóa được lớp chưa có hồ sơ trẻ." okText="Xóa"
            okButtonProps={{ danger: true }} onConfirm={() => xoa(r)}>
            <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${r.tenLop}`} />
          </Popconfirm>
        </Space>
      ),
    },
  ]

  const loi = danhMuc.loi || lop.loi
  return (
    <>
      <div style={{ display: 'flex', gap: 12, marginBottom: 16, alignItems: 'center' }}>
        <span>Năm học:</span>
        <Select value={maNamHoc} style={{ width: 240 }} loading={danhMuc.dangTai} aria-label="Chọn năm học"
          options={namHoc.map((n) => ({ value: n.maNamHoc, label: n.dangHienHanh ? `${n.tenNamHoc} (hiện hành)` : n.tenNamHoc }))}
          onChange={setMaNamChon} />
        <Button type="primary" icon={<PlusOutlined />} style={{ marginLeft: 'auto' }} disabled={!maNamHoc}
          onClick={() => moForm(null)}>
          Thêm lớp
        </Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 16 }} />}
      {!danhMuc.dangTai && namHoc.length === 0 && (
        <Alert type="info" showIcon title="Chưa có năm học nào. Hãy tạo năm học ở tab Năm học trước." style={{ marginBottom: 16 }} />
      )}
      <Table rowKey="maLop" columns={cot} dataSource={lop.data} loading={lop.dangTai || danhMuc.dangTai} pagination={false} />

      <Modal open={!!dangSua} title={dangSua?.maLop ? `Sửa lớp ${dangSua.tenLop}` : 'Thêm lớp'} okText="Lưu"
        confirmLoading={dangGui} onOk={luu} onCancel={() => setDangSua(null)} forceRender mask={{ closable: false }}>
        <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item name="tenLop" label="Tên lớp" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên lớp' }]}>
            <Input placeholder="VD: Lá 2" />
          </Form.Item>
          <Form.Item name="maKhoi" label="Khối" rules={[{ required: true, message: 'Vui lòng chọn khối' }]}>
            <Select options={khoiLop.map((k) => ({ value: k.maKhoi, label: k.tenKhoi }))} />
          </Form.Item>
          <Space size="large">
            <Form.Item name="siSoToiDa" label="Sĩ số tối đa" rules={[{ required: true, message: 'Bắt buộc' }]}>
              <InputNumber min={1} max={60} />
            </Form.Item>
            <Form.Item name="phongHoc" label="Phòng học">
              <Input placeholder="P.203" />
            </Form.Item>
          </Space>
        </Form>
      </Modal>

      {phanCongLop && (
        <PhanCongDrawer lop={phanCongLop} onClose={() => setPhanCongLop(null)} onThayDoi={lop.taiLai} />
      )}
    </>
  )
}
