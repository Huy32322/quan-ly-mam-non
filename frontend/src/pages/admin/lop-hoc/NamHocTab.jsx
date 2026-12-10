import { useState } from 'react'
import { Alert, App, Button, DatePicker, Form, Input, Modal, Popconfirm, Space, Table, Tag, Tooltip } from 'antd'
import { CheckCircleOutlined, DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'

const NGAY = 'DD/MM/YYYY'

export default function NamHocTab() {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(adminApi.getNamHoc)
  const [dangSua, setDangSua] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const moForm = (r) => {
    form.resetFields()
    if (r) form.setFieldsValue({ tenNamHoc: r.tenNamHoc, khoang: [dayjs(r.ngayBatDau), dayjs(r.ngayKetThuc)] })
    else {
      // Gợi ý năm học kế tiếp: 05/09 năm sau đến 31/05 năm sau nữa
      const namCuoi = Math.max(dayjs().year() - 1, ...(data ?? []).map((n) => Number(n.tenNamHoc.slice(0, 4))))
      form.setFieldsValue({
        tenNamHoc: `${namCuoi + 1}-${namCuoi + 2}`,
        khoang: [dayjs(`${namCuoi + 1}-09-05`), dayjs(`${namCuoi + 2}-05-31`)],
      })
    }
    setDangSua(r || {})
  }

  const luu = async () => {
    let v
    try {
      v = await form.validateFields()
    } catch {
      return
    }
    const body = {
      tenNamHoc: v.tenNamHoc.trim(),
      ngayBatDau: v.khoang[0].format('YYYY-MM-DD'),
      ngayKetThuc: v.khoang[1].format('YYYY-MM-DD'),
    }
    setDangGui(true)
    try {
      if (dangSua.maNamHoc) await adminApi.suaNamHoc(dangSua.maNamHoc, body)
      else await adminApi.taoNamHoc(body)
      message.success(dangSua.maNamHoc ? 'Đã cập nhật năm học' : `Đã tạo năm học ${body.tenNamHoc}`)
      setDangSua(null)
      taiLai()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const thucHien = async (hanhDong, thongBao) => {
    try {
      await hanhDong()
      message.success(thongBao)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    { title: 'Năm học', dataIndex: 'tenNamHoc', render: (v, r) => <Space>{v}{r.dangHienHanh && <Tag color="green">Hiện hành</Tag>}</Space> },
    { title: 'Bắt đầu', dataIndex: 'ngayBatDau', render: (v) => dayjs(v).format(NGAY) },
    { title: 'Kết thúc', dataIndex: 'ngayKetThuc', render: (v) => dayjs(v).format(NGAY) },
    { title: 'Số lớp', dataIndex: 'soLop', align: 'center' },
    {
      title: 'Thao tác',
      key: 'thao-tac',
      width: 260,
      render: (_, r) => (
        <Space size={4}>
          {!r.dangHienHanh && (
            <Popconfirm title={`Đặt ${r.tenNamHoc} làm năm học hiện hành?`}
              description="Các màn hình điểm danh, học phí... sẽ chuyển sang năm học này." okText="Đặt hiện hành"
              onConfirm={() => thucHien(() => adminApi.datNamHienHanh(r.maNamHoc), `${r.tenNamHoc} là năm học hiện hành`)}>
              <Button size="small" icon={<CheckCircleOutlined />}>Đặt hiện hành</Button>
            </Popconfirm>
          )}
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${r.tenNamHoc}`} onClick={() => moForm(r)} />
          </Tooltip>
          <Popconfirm title={`Xóa năm học ${r.tenNamHoc}?`} okText="Xóa" okButtonProps={{ danger: true }}
            onConfirm={() => thucHien(() => adminApi.xoaNamHoc(r.maNamHoc), `Đã xóa năm học ${r.tenNamHoc}`)}>
            <Tooltip title={r.dangHienHanh || r.soLop > 0 ? 'Chỉ xóa được năm học chưa có lớp và không hiện hành' : 'Xóa'}>
              <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${r.tenNamHoc}`}
                disabled={r.dangHienHanh || r.soLop > 0} />
            </Tooltip>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', marginBottom: 16 }}>
        <Button type="primary" icon={<PlusOutlined />} style={{ marginLeft: 'auto' }} onClick={() => moForm(null)}>
          Thêm năm học
        </Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 16 }} />}
      <Table rowKey="maNamHoc" columns={cot} dataSource={data} loading={dangTai} pagination={false} />

      <Modal open={!!dangSua} title={dangSua?.maNamHoc ? `Sửa năm học ${dangSua.tenNamHoc}` : 'Thêm năm học'}
        okText="Lưu" confirmLoading={dangGui} onOk={luu} onCancel={() => setDangSua(null)} forceRender mask={{ closable: false }}>
        <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item name="tenNamHoc" label="Tên năm học" rules={[
            { required: true, message: 'Vui lòng nhập tên năm học' },
            { pattern: /^\d{4}-\d{4}$/, message: 'Có dạng 2026-2027' },
          ]}>
            <Input placeholder="2027-2028" />
          </Form.Item>
          <Form.Item name="khoang" label="Thời gian" rules={[{ required: true, message: 'Vui lòng chọn thời gian' }]}>
            <DatePicker.RangePicker format={NGAY} style={{ width: '100%' }} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  )
}
