import { useCallback, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Button, DatePicker, Empty, Input, Segmented, Select, Table, Tag, Tooltip, Typography } from 'antd'
import { CalculatorOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { LOAI_TINH_PHI, thangVN, tienVN, TRANG_THAI_HD } from '../../../utils/hocPhi'
import ChotSoModal from './ChotSoModal'

const LOC = ['Tất cả', 'Chưa thanh toán', 'Chờ xác nhận', 'Đã thanh toán', 'Quá hạn']

function ChiTiet({ hd }) {
  return (
    <table className="bang-chi-tiet-hd">
      <thead>
        <tr><th>Khoản thu</th><th>Cách tính</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr>
      </thead>
      <tbody>
        {hd.chiTiet.map((c) => (
          <tr key={c.maKhoanThu}>
            <td>{c.tenKhoanThu}</td>
            <td>{LOAI_TINH_PHI[c.loaiTinhPhi]?.nhan}</td>
            <td>{c.loaiTinhPhi === 'TheoNgayAn' ? `${c.soLuong} ngày` : c.soLuong}</td>
            <td className="so-tien">{tienVN(c.donGiaApDung)}</td>
            <td className="so-tien">{tienVN(c.thanhTien)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

/**
 * Hóa đơn 1 tháng: tổng hợp theo lớp (bấm tên lớp để lọc) + danh sách hóa đơn mở rộng xem chi tiết.
 * ?thang=YYYY-MM (mặc định tháng trước), ?lop= trên URL.
 */
export default function HoaDonThangTab() {
  const [params, setParams] = useSearchParams()
  const thamSoThang = dayjs(`${params.get('thang')}-01`)
  const thang = thamSoThang.isValid() ? thamSoThang : dayjs().subtract(1, 'month').startOf('month')
  const t = thang.month() + 1
  const n = thang.year()
  const maLop = params.get('lop') ? Number(params.get('lop')) : null
  const datThamSo = (moi) => {
    const p = new URLSearchParams(params)
    Object.entries(moi).forEach(([k, v]) => (v == null ? p.delete(k) : p.set(k, v)))
    setParams(p, { replace: true })
  }

  const hamTai = useCallback(() => adminApi.getHoaDonThang(t, n, maLop ?? undefined), [t, n, maLop])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [loc, setLoc] = useState('Tất cả')
  const [tuKhoa, setTuKhoa] = useState('')
  const [moChot, setMoChot] = useState(false)

  const dsLop = data?.dsLop ?? []
  const lop = dsLop.find((l) => l.maLop === maLop) ?? null
  const ds = useMemo(() => {
    const k = tuKhoa.trim().toLowerCase()
    return (data?.ds ?? []).filter((h) => (loc === 'Tất cả' || (loc === 'Quá hạn' ? h.quaHan : h.trangThaiThanhToan === loc))
      && (!k || h.hoTen.toLowerCase().includes(k) || h.maHocSinh.toLowerCase().includes(k)))
  }, [data, loc, tuKhoa])
  const dem = (l) => (data?.ds ?? []).filter((h) => (l === 'Quá hạn' ? h.quaHan : l === 'Tất cả' || h.trangThaiThanhToan === l)).length

  const tong = dsLop.reduce((a, l) => ({
    soHoaDon: a.soHoaDon + l.soHoaDon,
    siSo: a.siSo + l.siSo,
    phaiThu: a.phaiThu + l.tongPhaiThu,
    daThu: a.daThu + l.daThu,
    conLai: a.conLai + l.conLai,
  }), { soHoaDon: 0, siSo: 0, phaiThu: 0, daThu: 0, conLai: 0 })

  const cotLop = [
    {
      title: 'Lớp',
      dataIndex: 'tenLop',
      render: (ten, l) => (
        <Button type="link" size="small" style={{ padding: 0, fontWeight: l.maLop === maLop ? 600 : 400 }}
          onClick={() => datThamSo({ lop: l.maLop === maLop ? null : l.maLop })}>{ten}</Button>
      ),
    },
    { title: 'Khối', dataIndex: 'tenKhoi', width: 140 },
    { title: 'Sĩ số', dataIndex: 'siSo', width: 80, align: 'right' },
    { title: 'Hóa đơn', dataIndex: 'soHoaDon', width: 90, align: 'right' },
    { title: 'Phải thu', dataIndex: 'tongPhaiThu', width: 150, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    { title: 'Đã thu', dataIndex: 'daThu', width: 150, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    { title: 'Còn lại', dataIndex: 'conLai', width: 150, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    {
      title: 'Tình trạng',
      key: 'tinh-trang',
      width: 260,
      render: (_, l) => (l.soHoaDon === 0 ? <Typography.Text type="secondary">Chưa chốt sổ</Typography.Text> : (
        <span className="tinh-trang-lop">
          {l.soChuaThanhToan > 0 && <Tag color="orange">{l.soChuaThanhToan} chưa thu</Tag>}
          {l.soChoXacNhan > 0 && <Tag color="processing">{l.soChoXacNhan} chờ xác nhận</Tag>}
          {l.soDaThanhToan > 0 && <Tag color="success">{l.soDaThanhToan} đã thu</Tag>}
        </span>
      )),
    },
  ]

  const cotHoaDon = [
    { title: 'Mã HĐ', dataIndex: 'maHoaDon', width: 80, render: (m) => `#${m}` },
    {
      title: 'Trẻ',
      dataIndex: 'hoTen',
      render: (ten, h) => (
        <div>
          <div style={{ fontWeight: 500 }}>{ten}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{h.maHocSinh}</Typography.Text>
        </div>
      ),
    },
    { title: 'Lớp', dataIndex: 'tenLop', width: 190 },
    { title: 'Ngày ăn', dataIndex: 'soNgayAnThucTe', width: 90, align: 'right' },
    { title: 'Tổng tiền', dataIndex: 'tongTien', width: 150, align: 'right', render: (v) => <strong className="so-tien">{tienVN(v)}</strong> },
    {
      title: 'Hạn nộp',
      dataIndex: 'hanThanhToan',
      width: 110,
      render: (han, h) => <span style={{ color: h.quaHan ? '#cf1322' : undefined }}>{dayjs(han).format('DD/MM/YYYY')}</span>,
    },
    {
      title: 'Trạng thái',
      dataIndex: 'trangThaiThanhToan',
      width: 190,
      render: (tt, h) => (
        <>
          <Tag color={TRANG_THAI_HD[tt]}>{tt}</Tag>
          {h.quaHan && <Tag color="error">Quá hạn</Tag>}
        </>
      ),
    },
  ]

  const nutChot = (
    <Button type="primary" icon={<CalculatorOutlined />} disabled={!data?.chotDuoc} onClick={() => setMoChot(true)}>
      Chốt sổ tháng {thangVN(t, n)}
    </Button>
  )

  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 16, flexWrap: 'wrap' }}>
        <DatePicker picker="month" format="MM/YYYY" value={thang} allowClear={false} aria-label="Chọn tháng"
          onChange={(d) => datThamSo({ thang: d.format('YYYY-MM'), lop: null })} />
        <Select style={{ width: 200 }} value={maLop ?? 0} aria-label="Chọn lớp"
          options={[{ value: 0, label: 'Tất cả lớp' }, ...dsLop.map((l) => ({ value: l.maLop, label: l.tenLop }))]}
          onChange={(v) => datThamSo({ lop: v || null })} />
        <div style={{ marginLeft: 'auto' }}>
          {data && !data.chotDuoc ? <Tooltip title={data.lyDoKhongChot}>{nutChot}</Tooltip> : nutChot}
        </div>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {data?.thangHienTai && (
        <Alert type="info" showIcon style={{ marginBottom: 12 }}
          title="Tháng đang diễn ra: số ngày ăn mới tính đến hôm nay, nên chốt lại khi hết tháng." />
      )}

      <Table rowKey="maLop" columns={cotLop} dataSource={dsLop} loading={dangTai} pagination={false} size="small"
        className="bang-tong-hop-lop" style={{ marginBottom: 20 }}
        rowClassName={(l) => (l.maLop === maLop ? 'dong-dang-chon' : '')}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={data?.lyDoKhongChot ?? 'Không có lớp'} /> }}
        summary={() => dsLop.length > 1 && (
          <Table.Summary.Row className="dong-tong">
            <Table.Summary.Cell index={0} colSpan={2}>Toàn trường</Table.Summary.Cell>
            <Table.Summary.Cell index={2} align="right">{tong.siSo}</Table.Summary.Cell>
            <Table.Summary.Cell index={3} align="right">{tong.soHoaDon}</Table.Summary.Cell>
            <Table.Summary.Cell index={4} align="right"><span className="so-tien">{tienVN(tong.phaiThu)}</span></Table.Summary.Cell>
            <Table.Summary.Cell index={5} align="right"><span className="so-tien">{tienVN(tong.daThu)}</span></Table.Summary.Cell>
            <Table.Summary.Cell index={6} align="right"><span className="so-tien">{tienVN(tong.conLai)}</span></Table.Summary.Cell>
            <Table.Summary.Cell index={7} />
          </Table.Summary.Row>
        )} />

      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12, flexWrap: 'wrap' }}>
        <Typography.Title level={5} style={{ margin: 0 }}>
          Hóa đơn tháng {thangVN(t, n)}{lop ? ` · ${lop.tenLop}` : ''}
        </Typography.Title>
        <Segmented value={loc} onChange={setLoc} options={LOC.map((l) => ({ value: l, label: `${l} (${dem(l)})` }))} />
        <Input.Search allowClear placeholder="Tìm tên hoặc mã học sinh" style={{ width: 240, marginLeft: 'auto' }}
          onChange={(e) => setTuKhoa(e.target.value)} />
      </div>
      <Table rowKey="maHoaDon" columns={cotHoaDon} dataSource={ds} loading={dangTai} size="middle"
        pagination={{ pageSize: 20, hideOnSinglePage: true, showSizeChanger: false }}
        expandable={{ expandedRowRender: (h) => <ChiTiet hd={h} /> }}
        locale={{
          emptyText: data && data.ds.length === 0
            ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={`Chưa chốt sổ tháng ${thangVN(t, n)}${lop ? ` cho lớp ${lop.tenLop}` : ''}`} />
            : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có hóa đơn phù hợp" />,
        }} />
      {moChot && data && (
        <ChotSoModal bang={data} lop={lop} onClose={() => setMoChot(false)}
          onXong={() => { setMoChot(false); taiLai() }} />
      )}
    </>
  )
}
