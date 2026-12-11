import { useCallback, useState } from 'react'
import { Alert, App, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag, Tooltip } from 'antd'
import { EditOutlined, KeyOutlined, LockOutlined, PlusOutlined, UnlockOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'
import MatKhauTamModal from './MatKhauTamModal'

const LOC_TRANG_THAI = [
  { value: 'tat-ca', label: 'Tất cả trạng thái' },
  { value: 'true', label: 'Đang hoạt động' },
  { value: 'false', label: 'Đã khóa' },
]

/** Danh sách + tạo/sửa + khóa/đặt lại mật khẩu, dùng chung cho giáo viên và phụ huynh (khác nhau ở `cauHinh`). */
export default function BangTaiKhoan({ cauHinh }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [boLoc, setBoLoc] = useState({ tuKhoa: '', trangThai: 'tat-ca', trang: 0, kichThuoc: 10 })
  const [dangSua, setDangSua] = useState(null) // null: đóng form, {}: tạo mới, bản ghi: sửa
  const [dangGui, setDangGui] = useState(false)
  const [matKhauTam, setMatKhauTam] = useState(null)

  const hamTai = useCallback(() => cauHinh.lay({
    tuKhoa: boLoc.tuKhoa || undefined,
    hoatDong: boLoc.trangThai === 'tat-ca' ? undefined : boLoc.trangThai,
    trang: boLoc.trang,
    kichThuoc: boLoc.kichThuoc,
  }), [cauHinh, boLoc])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)

  const taoMoi = dangSua && !dangSua[cauHinh.khoa]

  const moForm = (banGhi) => {
    form.resetFields()
    form.setFieldsValue(banGhi ? cauHinh.sangForm(banGhi) : cauHinh.giaTriMacDinh)
    setDangSua(banGhi || {})
  }

  const luu = async () => {
    let giaTri
    try {
      giaTri = cauHinh.tuForm(await form.validateFields())
    } catch {
      return // lỗi đã hiện dưới từng ô
    }
    setDangGui(true)
    try {
      if (taoMoi) {
        const kq = await cauHinh.tao(giaTri)
        if (kq.matKhauTam) setMatKhauTam(kq)
        else message.success(`Đã tạo tài khoản ${kq.tenDangNhap}`)
      } else {
        await cauHinh.sua(dangSua[cauHinh.khoa], giaTri)
        message.success(`Đã cập nhật ${cauHinh.ten}`)
      }
      setDangSua(null)
      taiLai()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  const doiTrangThai = async (r) => {
    try {
      await adminApi.doiTrangThaiTaiKhoan(r.maTaiKhoan, !r.hoatDong)
      message.success(r.hoatDong ? `Đã khóa tài khoản ${r.tenDangNhap}` : `Đã mở khóa tài khoản ${r.tenDangNhap}`)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const datLaiMatKhau = async (r) => {
    try {
      setMatKhauTam(await adminApi.datLaiMatKhau(r.maTaiKhoan))
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    ...cauHinh.cot,
    {
      title: 'Trạng thái',
      dataIndex: 'hoatDong',
      width: 120,
      render: (v) => (v ? <Tag color="green">Hoạt động</Tag> : <Tag color="red">Đã khóa</Tag>),
    },
    {
      title: 'Thao tác',
      key: 'thao-tac',
      width: 140,
      render: (_, r) => (
        <Space size={4}>
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${r.tenDangNhap}`} onClick={() => moForm(r)} />
          </Tooltip>
          <Popconfirm
            title={r.hoatDong ? `Khóa tài khoản ${r.tenDangNhap}?` : `Mở khóa tài khoản ${r.tenDangNhap}?`}
            description={r.hoatDong ? 'Người dùng sẽ bị đăng xuất và không đăng nhập được nữa.' : undefined}
            okText={r.hoatDong ? 'Khóa' : 'Mở khóa'}
            okButtonProps={{ danger: r.hoatDong }}
            onConfirm={() => doiTrangThai(r)}>
            <Tooltip title={r.hoatDong ? 'Khóa' : 'Mở khóa'}>
              <Button type="text" danger={r.hoatDong} icon={r.hoatDong ? <LockOutlined /> : <UnlockOutlined />}
                aria-label={`${r.hoatDong ? 'Khóa' : 'Mở khóa'} ${r.tenDangNhap}`} />
            </Tooltip>
          </Popconfirm>
          <Popconfirm
            title={`Đặt lại mật khẩu cho ${r.tenDangNhap}?`}
            description="Mật khẩu cũ hết hiệu lực, người dùng bị đăng xuất."
            okText="Đặt lại"
            onConfirm={() => datLaiMatKhau(r)}>
            <Tooltip title="Đặt lại mật khẩu">
              <Button type="text" icon={<KeyOutlined />} aria-label={`Đặt lại mật khẩu ${r.tenDangNhap}`} />
            </Tooltip>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', gap: 12, marginBottom: 16, flexWrap: 'wrap' }}>
        <Input.Search allowClear placeholder="Tìm theo họ tên, tên đăng nhập, SĐT" style={{ width: 340 }}
          onSearch={(tuKhoa) => setBoLoc((b) => ({ ...b, tuKhoa: tuKhoa.trim(), trang: 0 }))} />
        <Select value={boLoc.trangThai} options={LOC_TRANG_THAI} style={{ width: 180 }}
          onChange={(trangThai) => setBoLoc((b) => ({ ...b, trangThai, trang: 0 }))} />
        <Button type="primary" icon={<PlusOutlined />} style={{ marginLeft: 'auto' }} onClick={() => moForm(null)}>
          Thêm {cauHinh.ten}
        </Button>
      </div>

      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 16 }} />}

      <Table rowKey="maTaiKhoan" columns={cot} dataSource={data?.items} loading={dangTai} scroll={{ x: 880 }}
        pagination={{
          current: boLoc.trang + 1,
          pageSize: boLoc.kichThuoc,
          total: data?.tongSo,
          showSizeChanger: true,
          pageSizeOptions: [10, 20, 50],
          showTotal: (tong) => `${tong} ${cauHinh.ten}`,
          onChange: (trang, kichThuoc) => setBoLoc((b) => ({ ...b, trang: trang - 1, kichThuoc })),
        }} />

      <Modal open={!!dangSua} title={taoMoi ? `Thêm ${cauHinh.ten}` : `Sửa ${cauHinh.ten}: ${dangSua?.tenDangNhap}`}
        okText={taoMoi ? 'Tạo tài khoản' : 'Lưu'} confirmLoading={dangGui} width={620} forceRender
        onOk={luu} onCancel={() => setDangSua(null)} mask={{ closable: false }}>
        <Form form={form} layout="vertical" requiredMark="optional" style={{ marginTop: 16 }}>
          {dangSua && cauHinh.oNhap(taoMoi)}
        </Form>
      </Modal>

      <MatKhauTamModal ketQua={matKhauTam} onClose={() => setMatKhauTam(null)} />
    </>
  )
}
