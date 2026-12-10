import { useState } from 'react'
import { Alert, App, Button, Form, Input, InputNumber, Modal, Popconfirm, Space, Table, Tooltip } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'
import { moTaThang } from '../../../utils/tuoi'

export default function KhoiLopTab() {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(adminApi.getKhoiLop)
  const [dangSua, setDangSua] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const moForm = (r) => {
    form.resetFields()
    if (r) form.setFieldsValue(r)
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
      if (dangSua.maKhoi) await adminApi.suaKhoiLop(dangSua.maKhoi, v)
      else await adminApi.taoKhoiLop(v)
      message.success(dangSua.maKhoi ? 'Đã cập nhật khối lớp' : `Đã tạo ${v.tenKhoi}`)
      setDangSua(null)
      taiLai()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const xoa = async (r) => {
    try {
      await adminApi.xoaKhoiLop(r.maKhoi)
      message.success(`Đã xóa ${r.tenKhoi}`)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    { title: 'Tên khối', dataIndex: 'tenKhoi' },
    { title: 'Độ tuổi', key: 'tuoi', render: (_, r) => `${moTaThang(r.doTuoiTu)} – ${moTaThang(r.doTuoiDen)}` },
    { title: 'Theo tháng', key: 'thang', render: (_, r) => `${r.doTuoiTu} – ${r.doTuoiDen} tháng` },
    {
      title: 'Thao tác',
      key: 'thao-tac',
      width: 120,
      render: (_, r) => (
        <Space size={4}>
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${r.tenKhoi}`} onClick={() => moForm(r)} />
          </Tooltip>
          <Popconfirm title={`Xóa ${r.tenKhoi}?`} description="Chỉ xóa được khối chưa có lớp nào." okText="Xóa"
            okButtonProps={{ danger: true }} onConfirm={() => xoa(r)}>
            <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${r.tenKhoi}`} />
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', marginBottom: 16 }}>
        <Button type="primary" icon={<PlusOutlined />} style={{ marginLeft: 'auto' }} onClick={() => moForm(null)}>
          Thêm khối
        </Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 16 }} />}
      <Table rowKey="maKhoi" columns={cot} dataSource={data} loading={dangTai} pagination={false} />

      <Modal open={!!dangSua} title={dangSua?.maKhoi ? `Sửa ${dangSua.tenKhoi}` : 'Thêm khối lớp'} okText="Lưu"
        confirmLoading={dangGui} onOk={luu} onCancel={() => setDangSua(null)} forceRender mask={{ closable: false }}>
        <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item name="tenKhoi" label="Tên khối" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên khối' }]}>
            <Input />
          </Form.Item>
          <Space size="large">
            <Form.Item name="doTuoiTu" label="Độ tuổi từ (tháng)" rules={[{ required: true, message: 'Bắt buộc' }]}>
              <InputNumber min={3} max={72} />
            </Form.Item>
            <Form.Item name="doTuoiDen" label="Độ tuổi đến (tháng)" dependencies={['doTuoiTu']} rules={[
              { required: true, message: 'Bắt buộc' },
              ({ getFieldValue }) => ({
                validator: (_, v) => (v == null || v >= getFieldValue('doTuoiTu') ? Promise.resolve()
                  : Promise.reject(new Error('Phải ≥ độ tuổi từ'))),
              }),
            ]}>
              <InputNumber min={3} max={72} />
            </Form.Item>
          </Space>
        </Form>
      </Modal>
    </>
  )
}
