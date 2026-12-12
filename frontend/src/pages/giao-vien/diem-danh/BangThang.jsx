import { useCallback, useState } from 'react'
import { Alert, DatePicker, Table, Tag, Tooltip, Typography } from 'antd'
import dayjs from 'dayjs'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import NutXuatExcel from '../../../components/NutXuatExcel'
import { khongDau } from '../../../utils/taiFile'
import { CO_MAT, CO_PHEP, KHONG_PHEP } from './tienIch'

// Ký hiệu như sổ điểm danh giấy: ✓ có mặt (gạch dưới = không ăn bán trú), P có phép, K không phép
const KY_HIEU = {
  [CO_MAT]: { chu: '✓', mau: '#0f766e' },
  [CO_PHEP]: { chu: 'P', mau: '#d46b08' },
  [KHONG_PHEP]: { chu: 'K', mau: '#cf1322' },
}
const THU = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7']

/** Bảng điểm danh cả tháng của lớp (chỉ xem), có tổng có mặt / vắng / suất ăn từng trẻ. */
export default function BangThang({ maLop }) {
  const [thang, setThang] = useState(() => dayjs().format('YYYY-MM'))
  const hamTai = useCallback(() => giaoVienApi.getDiemDanhThang(maLop, thang), [maLop, thang])
  const { data, loi, dangTai } = useTaiDuLieu(hamTai)

  const soNgay = data?.soNgay ?? dayjs(thang).daysInMonth()
  const cotNgay = Array.from({ length: soNgay }, (_, i) => {
    const ngay = i + 1
    const thu = dayjs(`${thang}-01`).date(ngay).day()
    const cuoiTuan = thu === 0 || thu === 6
    return {
      title: <div style={{ lineHeight: 1.1, fontSize: 11 }}>{THU[thu]}<br /><b>{ngay}</b></div>,
      key: `n${ngay}`,
      width: 34,
      align: 'center',
      onCell: () => ({ style: { background: cuoiTuan ? '#f5f5f5' : undefined, padding: '6px 0' } }),
      onHeaderCell: () => ({ style: { background: cuoiTuan ? '#ececec' : undefined, padding: '4px 0' } }),
      render: (_, h) => {
        const o = h.ngay.find((x) => x.ngay === ngay)
        if (!o) return null
        const k = KY_HIEU[o.trangThai]
        return (
          <Tooltip title={`${ngay}/${thang.slice(5)}: ${o.trangThai}${o.trangThai === CO_MAT && !o.coAnBanTru ? ', không ăn bán trú' : ''}`}>
            <span style={{ color: k.mau, fontWeight: 600, textDecoration: o.trangThai === CO_MAT && !o.coAnBanTru ? 'underline' : undefined }}>
              {k.chu}
            </span>
          </Tooltip>
        )
      },
    }
  })

  const cot = [
    {
      title: 'Trẻ',
      key: 'tre',
      width: 190,
      fixed: 'left',
      render: (_, h) => (
        <div style={{ lineHeight: 1.25 }}>
          <Typography.Text strong style={{ fontSize: 13 }}>{h.hoTen}</Typography.Text>
          {!h.conTrongLop && <Tag style={{ marginLeft: 4, fontSize: 11 }}>Đã rời lớp</Tag>}
        </div>
      ),
    },
    ...cotNgay,
    { title: 'Có mặt', dataIndex: 'soCoMat', width: 66, align: 'center', fixed: 'right' },
    { title: 'Có phép', dataIndex: 'soVangCoPhep', width: 66, align: 'center', fixed: 'right' },
    { title: 'Không phép', dataIndex: 'soVangKhongPhep', width: 78, align: 'center', fixed: 'right' },
    { title: 'Suất ăn', dataIndex: 'soBuaAn', width: 66, align: 'center', fixed: 'right' },
  ]

  return (
    <>
      <div style={{ display: 'flex', gap: 16, alignItems: 'center', marginBottom: 12, flexWrap: 'wrap' }}>
        <DatePicker picker="month" value={dayjs(`${thang}-01`)} format="[Tháng] MM/YYYY" allowClear={false}
          aria-label="Tháng" disabledDate={(d) => d.isAfter(dayjs(), 'month')}
          onChange={(d) => d && setThang(d.format('YYYY-MM'))} />
        <Typography.Text type="secondary" style={{ fontSize: 13 }}>
          <b style={{ color: KY_HIEU[CO_MAT].mau }}>✓</b> có mặt (<u>gạch dưới</u>: không ăn bán trú) ·{' '}
          <b style={{ color: KY_HIEU[CO_PHEP].mau }}>P</b> vắng có phép ·{' '}
          <b style={{ color: KY_HIEU[KHONG_PHEP].mau }}>K</b> vắng không phép
        </Typography.Text>
        <NutXuatExcel style={{ marginLeft: 'auto' }} disabled={!data}
          tai={() => giaoVienApi.xuatDiemDanhThang(maLop, thang)}
          tenFile={`diem-danh-${khongDau(data?.tenLop ?? 'lop')}-${thang}.xlsx`} />
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey="maTre" columns={cot} dataSource={data?.ds} loading={dangTai} pagination={false}
        size="small" bordered scroll={{ x: 'max-content' }} className="bang-thang" />
    </>
  )
}
