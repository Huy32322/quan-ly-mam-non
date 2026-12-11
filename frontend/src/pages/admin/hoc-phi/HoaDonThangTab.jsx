import { useCallback, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, App, Button, DatePicker, Empty, Input, Popconfirm, Segmented, Select, Table, Tag, Tooltip, Typography } from 'antd'
import { BellOutlined, CalculatorOutlined, DownloadOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { LOAI_TINH_PHI, thangVN, tienVN, TRANG_THAI_HD } from '../../../utils/hocPhi'
import luuFile, { khongDau } from '../../../utils/taiFile'
import NutXuatExcel from '../../../components/NutXuatExcel'
import ChotSoModal from './ChotSoModal'
import LichSuGiaoDich from './LichSuGiaoDich'
import ThuTienMatModal from './ThuTienMatModal'

const LOC = ['Tất cả', 'Chưa thanh toán', 'Chờ xác nhận', 'Đã thanh toán', 'Quá hạn']

function ChiTiet({ hd }) {
  return (
    <div className="mo-rong-hd">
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
    <LichSuGiaoDich maHoaDon={hd.maHoaDon} />
    </div>
  )
}

/**
 * Hóa đơn 1 tháng: tổng hợp theo lớp (bấm tên lớp để lọc) + danh sách hóa đơn mở rộng xem chi tiết và giao dịch.
 * Thu tiền mặt / tải biên lai PDF ngay trên dòng. ?thang=YYYY-MM (mặc định tháng trước), ?lop= trên URL.
 */
export default function HoaDonThangTab({ onDoi }) {
  const { message } = App.useApp()
  const [params, setParams] = useSearchParams()
  // Kiểm định dạng trước khi parse: dayjs("null-01") vẫn "hợp lệ" (ra 01/2001) khi URL không có ?thang
  const thangTrenUrl = params.get('thang') ?? ''
  const thang = /^\d{4}-(0[1-9]|1[0-2])$/.test(thangTrenUrl)
    ? dayjs(`${thangTrenUrl}-01`)
    : dayjs().subtract(1, 'month').startOf('month')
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
  const [thuTien, setThuTien] = useState(null)
  const [dangTaiPdf, setDangTaiPdf] = useState(null)
  const [dangNhac, setDangNhac] = useState(false)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'HocPhi' && taiLai())

  const taiPdf = async (h) => {
    setDangTaiPdf(h.maHoaDon)
    try {
      luuFile(await adminApi.taiBienLai(h.maHoaDon), `bien-lai-HD${h.maHoaDon}.pdf`)
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangTaiPdf(null)
    }
  }

  const nhacHan = async () => {
    setDangNhac(true)
    try {
      const kq = await adminApi.nhacHanHocPhi()
      message.success(kq.soThu ? `Đã gửi ${kq.soThu} thông báo nhắc hạn` : 'Không có hóa đơn nào cần nhắc hôm nay')
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangNhac(false)
    }
  }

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
    { title: 'Khối', dataIndex: 'tenKhoi', width: 110 },
    { title: 'Sĩ số', dataIndex: 'siSo', width: 64, align: 'right' },
    { title: 'Hóa đơn', dataIndex: 'soHoaDon', width: 80, align: 'right' },
    { title: 'Phải thu', dataIndex: 'tongPhaiThu', width: 130, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    { title: 'Đã thu', dataIndex: 'daThu', width: 130, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    { title: 'Còn lại', dataIndex: 'conLai', width: 130, align: 'right', render: (v) => <span className="so-tien">{tienVN(v)}</span> },
    {
      title: 'Tình trạng',
      key: 'tinh-trang',
      width: 220,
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
    { title: 'Mã HĐ', dataIndex: 'maHoaDon', width: 72, render: (m) => `#${m}` },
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
    { title: 'Lớp', dataIndex: 'tenLop', width: 130 },
    { title: 'Ngày ăn', dataIndex: 'soNgayAnThucTe', width: 80, align: 'right' },
    { title: 'Tổng tiền', dataIndex: 'tongTien', width: 130, align: 'right', render: (v) => <strong className="so-tien">{tienVN(v)}</strong> },
    {
      title: 'Hạn nộp',
      dataIndex: 'hanThanhToan',
      width: 110,
      render: (han, h) => <span style={{ color: h.quaHan ? '#cf1322' : undefined }}>{dayjs(han).format('DD/MM/YYYY')}</span>,
    },
    {
      title: 'Trạng thái',
      dataIndex: 'trangThaiThanhToan',
      width: 180,
      render: (tt, h) => (
        <>
          <Tag color={TRANG_THAI_HD[tt]}>{tt}</Tag>
          {h.quaHan && <Tag color="error">Quá hạn</Tag>}
        </>
      ),
    },
    {
      title: '',
      key: 'thao-tac',
      width: 140,
      align: 'right',
      render: (_, h) => {
        if (h.trangThaiThanhToan === 'Chưa thanh toán') {
          return <Button size="small" onClick={() => setThuTien(h)} aria-label={`Thu tiền mặt ${h.hoTen}`}>Thu tiền mặt</Button>
        }
        if (h.trangThaiThanhToan === 'Chờ xác nhận') {
          return <Button size="small" type="link" onClick={() => setParams({ tab: 'duyet' }, { replace: true })}>Duyệt biên lai</Button>
        }
        return (
          <Button size="small" icon={<DownloadOutlined />} loading={dangTaiPdf === h.maHoaDon} onClick={() => taiPdf(h)}
            aria-label={`Tải biên lai ${h.hoTen}`}>Biên lai</Button>
        )
      },
    },
  ]

  const nutChot = (
    <Button type="primary" icon={<CalculatorOutlined />} disabled={!data?.chotDuoc || dangTai} onClick={() => setMoChot(true)}>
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
        <div style={{ marginLeft: 'auto', display: 'flex', gap: 8 }}>
          <NutXuatExcel disabled={!data} tai={() => adminApi.xuatHoaDon(t, n, maLop ?? undefined)}
            tenFile={`hoa-don-${thang.format('YYYY-MM')}${lop ? `-${khongDau(lop.tenLop)}` : ''}.xlsx`} />
          <Popconfirm title="Gửi thông báo nhắc hạn ngay?"
            description="Hóa đơn chưa thanh toán còn 3 ngày đến hạn hoặc vừa quá hạn 1 ngày. Hệ thống cũng tự gửi lúc 8 giờ mỗi sáng."
            okText="Gửi" cancelText="Không" onConfirm={nhacHan}>
            <Button icon={<BellOutlined />} loading={dangNhac}>Gửi nhắc hạn</Button>
          </Popconfirm>
          {data && !data.chotDuoc ? <Tooltip title={data.lyDoKhongChot}>{nutChot}</Tooltip> : nutChot}
        </div>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {data?.thangHienTai && (
        <Alert type="info" showIcon style={{ marginBottom: 12 }}
          title="Tháng đang diễn ra: số ngày ăn mới tính đến hôm nay, nên chốt lại khi hết tháng." />
      )}

      <Table rowKey="maLop" columns={cotLop} dataSource={dsLop} loading={dangTai} pagination={false} size="small" scroll={{ x: 1040 }}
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
      <Table rowKey="maHoaDon" columns={cotHoaDon} dataSource={ds} loading={dangTai} size="middle" scroll={{ x: 1060 }}
        pagination={{ pageSize: 20, hideOnSinglePage: true, showSizeChanger: false }}
        expandable={{ expandedRowRender: (h) => <ChiTiet hd={h} /> }}
        locale={{
          emptyText: data && data.ds.length === 0
            ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={`Chưa chốt sổ tháng ${thangVN(t, n)}${lop ? ` cho lớp ${lop.tenLop}` : ''}`} />
            : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có hóa đơn phù hợp" />,
        }} />
      {thuTien && (
        <ThuTienMatModal hd={thuTien} onClose={() => setThuTien(null)}
          onXong={() => { setThuTien(null); taiLai(); onDoi?.() }} />
      )}
      {moChot && data && (
        // key: lớp đổi khi hộp thoại đang mở (URL đổi trước khi bảng vẽ lại) thì dựng lại, phạm vi mặc định theo lớp mới
        <ChotSoModal key={lop?.maLop ?? 'tat-ca'} bang={data} lop={lop} onClose={() => setMoChot(false)}
          onXong={() => { setMoChot(false); taiLai() }} />
      )}
    </>
  )
}
