import { useState } from 'react'
import { Alert, App, Button, Popconfirm, Table, Tag, Tooltip, Typography } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { LOAI_TINH_PHI, tienVN } from '../../../utils/hocPhi'
import KhoanThuModal from './KhoanThuModal'

/** Danh mục khoản thu. Khoản đã nằm trong hóa đơn không xóa được, chỉ ngừng áp dụng. */
export default function KhoanThuTab() {
  const { message } = App.useApp()
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(adminApi.getKhoanThu)
  const [sua, setSua] = useState(null) // { khoan } | { khoan: null } khi thêm

  const xoa = async (k) => {
    try {
      await adminApi.xoaKhoanThu(k.maKhoanThu)
      message.success(`Đã xóa khoản thu "${k.tenKhoanThu}"`)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    {
      title: 'Khoản thu',
      dataIndex: 'tenKhoanThu',
      render: (ten, k) => <span style={{ fontWeight: 500, color: k.dangApDung ? undefined : '#64748b' }}>{ten}</span>,
    },
    {
      title: 'Cách tính',
      dataIndex: 'loaiTinhPhi',
      width: 190,
      render: (loai) => <Tag color={LOAI_TINH_PHI[loai]?.mau}>{LOAI_TINH_PHI[loai]?.nhan ?? loai}</Tag>,
    },
    {
      title: 'Đơn giá',
      dataIndex: 'donGia',
      width: 170,
      align: 'right',
      render: (gia, k) => (
        <span className="so-tien">{tienVN(gia)}{k.loaiTinhPhi === 'TheoNgayAn' ? ' / ngày' : ' / tháng'}</span>
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'dangApDung',
      width: 150,
      render: (ad) => (ad ? <Tag color="success">Đang áp dụng</Tag> : <Tag>Ngừng áp dụng</Tag>),
    },
    {
      title: '',
      key: 'thao-tac',
      width: 110,
      align: 'right',
      render: (_, k) => (
        <>
          <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${k.tenKhoanThu}`}
            onClick={() => setSua({ khoan: k })} />
          {k.daSuDung ? (
            <Tooltip title="Đã nằm trong hóa đơn, chỉ có thể ngừng áp dụng">
              <Button type="text" icon={<DeleteOutlined />} disabled aria-label={`Xóa ${k.tenKhoanThu}`} />
            </Tooltip>
          ) : (
            <Popconfirm title={`Xóa khoản thu "${k.tenKhoanThu}"?`} okText="Xóa" cancelText="Không"
              onConfirm={() => xoa(k)}>
              <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${k.tenKhoanThu}`} />
            </Popconfirm>
          )}
        </>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 12 }}>
        <Typography.Text type="secondary">
          Khoản đang áp dụng được đưa vào hóa đơn ở lần chốt sổ tiếp theo. Đổi đơn giá không làm thay đổi hóa đơn đã thu.
        </Typography.Text>
        <Button type="primary" icon={<PlusOutlined />} style={{ marginLeft: 'auto' }}
          onClick={() => setSua({ khoan: null })}>Thêm khoản thu</Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey="maKhoanThu" columns={cot} dataSource={data ?? []} loading={dangTai} pagination={false}
        size="middle" style={{ maxWidth: 960 }} />
      {sua && (
        <KhoanThuModal khoan={sua.khoan} onClose={() => setSua(null)} onXong={() => { setSua(null); taiLai() }} />
      )}
    </>
  )
}
