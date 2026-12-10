import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Popconfirm, Table, Typography } from 'antd'
import { DeleteOutlined, EditOutlined, ExportOutlined, PlusOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import TinTucModal from './TinTucModal'

const KICH_THUOC = 10

/** Tin đăng trang chủ (công khai): đăng, sửa, xóa. */
export default function TinTrangChuTab() {
  const { message } = App.useApp()
  const [trang, setTrang] = useState(0)
  const [moTin, setMoTin] = useState(null) // null: đóng; {}: đăng mới; tin: sửa
  const hamTai = useCallback(() => adminApi.getTinTuc(trang, KICH_THUOC), [trang])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)

  const xoa = async (t) => {
    try {
      await adminApi.xoaTin(t.maThongBao)
      message.success(`Đã xóa tin "${t.tieuDe}"`)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const cot = [
    { title: 'Ngày đăng', dataIndex: 'ngayTao', width: 120, render: (t) => dayjs(t).format('DD/MM/YYYY') },
    { title: 'Tiêu đề', dataIndex: 'tieuDe', width: 280 },
    {
      title: 'Nội dung',
      dataIndex: 'noiDung',
      render: (n) => <Typography.Paragraph ellipsis={{ rows: 2 }} style={{ marginBottom: 0 }}>{n}</Typography.Paragraph>,
    },
    {
      title: '',
      key: 'thao-tac',
      width: 150,
      align: 'right',
      render: (_, t) => (
        <span style={{ display: 'inline-flex', gap: 4 }}>
          <Button type="text" icon={<ExportOutlined />} href={`/tin-tuc/${t.maThongBao}`} target="_blank" rel="noreferrer"
            aria-label={`Xem tin ${t.tieuDe} trên trang chủ`} />
          <Button type="text" icon={<EditOutlined />} onClick={() => setMoTin(t)} aria-label={`Sửa tin ${t.tieuDe}`} />
          <Popconfirm title="Xóa tin này khỏi trang chủ?" okText="Xóa" okButtonProps={{ danger: true }} cancelText="Không"
            onConfirm={() => xoa(t)}>
            <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa tin ${t.tieuDe}`} />
          </Popconfirm>
        </span>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', marginBottom: 12 }}>
        <Typography.Text type="secondary">Tin hiện trên trang chủ cho mọi người, mới nhất trước.</Typography.Text>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setMoTin({})} style={{ marginLeft: 'auto' }}>
          Đăng tin mới
        </Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey="maThongBao" columns={cot} dataSource={data?.items ?? []} loading={dangTai}
        locale={{ emptyText: 'Chưa có tin nào' }}
        pagination={{ current: trang + 1, pageSize: KICH_THUOC, total: data?.tongSo ?? 0, showSizeChanger: false,
          onChange: (p) => setTrang(p - 1) }} />
      {moTin && (
        <TinTucModal tin={moTin.maThongBao ? moTin : null} onClose={() => setMoTin(null)}
          onXong={() => { setMoTin(null); taiLai() }} />
      )}
    </>
  )
}
