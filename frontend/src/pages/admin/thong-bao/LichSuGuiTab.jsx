import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, Button, Progress, Segmented, Table, Tag, Typography } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'

const LOAI_THONG_BAO = {
  NoiBo: { ten: 'Nội bộ', mau: 'blue' },
  DiemDanh: { ten: 'Điểm danh', mau: 'green' },
  HocPhi: { ten: 'Học phí', mau: 'gold' },
  DanThuoc: { ten: 'Dặn thuốc', mau: 'magenta' },
}
const LOC = [{ value: '', label: 'Tất cả' }, ...Object.entries(LOAI_THONG_BAO).map(([value, l]) => ({ value, label: l.ten }))]
const KICH_THUOC = 10

function phamVi(d) {
  if (d.tenLop) return `Lớp ${d.tenLop}`
  if (d.tenKhoi) return d.tenKhoi
  return d.soNguoiNhan === 1 ? 'Cá nhân' : 'Toàn trường'
}

function nguoiNhan(d) {
  const phan = []
  if (d.soPhuHuynh) phan.push(`${d.soPhuHuynh} phụ huynh`)
  if (d.soGiaoVien) phan.push(`${d.soGiaoVien} giáo viên`)
  const khac = d.soNguoiNhan - d.soPhuHuynh - d.soGiaoVien
  if (khac) phan.push(`${khac} quản trị`)
  return phan.join(' · ')
}

/** Mọi đợt gửi (admin gửi và hệ thống tự gửi), mới nhất trước, kèm tỉ lệ đã đọc. */
export default function LichSuGuiTab() {
  const [loai, setLoai] = useState('')
  const [trang, setTrang] = useState(0)
  const hamTai = useCallback(() => adminApi.getDotGui(loai || undefined, trang, KICH_THUOC), [loai, trang])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)

  const cot = [
    { title: 'Thời gian', dataIndex: 'ngayTao', width: 150, render: (t) => dayjs(t).format('HH:mm DD/MM/YYYY') },
    {
      title: 'Tiêu đề',
      dataIndex: 'tieuDe',
      render: (t, d) => (
        <>
          <div>{t}</div>
          {d.soTieuDe > 1 && <Typography.Text type="secondary" style={{ fontSize: 12 }}>Mỗi người 1 nội dung riêng</Typography.Text>}
        </>
      ),
    },
    {
      title: 'Loại',
      dataIndex: 'loaiThongBao',
      width: 110,
      render: (l) => <Tag color={LOAI_THONG_BAO[l]?.mau}>{LOAI_THONG_BAO[l]?.ten ?? l}</Tag>,
    },
    { title: 'Phạm vi', key: 'pv', width: 150, render: (_, d) => phamVi(d) },
    { title: 'Người nhận', key: 'nn', width: 220, render: (_, d) => nguoiNhan(d) },
    {
      title: 'Đã đọc',
      key: 'dd',
      width: 190,
      render: (_, d) => (
        <div className="da-doc">
          <Progress percent={Math.round((100 * d.soDaDoc) / d.soNguoiNhan)} size="small" showInfo={false} />
          <span className="so-tien">{d.soDaDoc}/{d.soNguoiNhan}</span>
        </div>
      ),
    },
  ]

  return (
    <>
      <div style={{ display: 'flex', gap: 12, alignItems: 'center', marginBottom: 12, flexWrap: 'wrap' }}>
        <Segmented options={LOC} value={loai} onChange={(v) => { setLoai(v); setTrang(0) }} />
        <Button icon={<ReloadOutlined />} onClick={taiLai} style={{ marginLeft: 'auto' }}>Tải lại</Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey="maDotGui" columns={cot} dataSource={data?.items ?? []} loading={dangTai} size="middle"
        className="bang-dot-gui" locale={{ emptyText: 'Chưa có đợt gửi nào' }}
        pagination={{ current: trang + 1, pageSize: KICH_THUOC, total: data?.tongSo ?? 0, showSizeChanger: false,
          onChange: (p) => setTrang(p - 1) }} />
    </>
  )
}
