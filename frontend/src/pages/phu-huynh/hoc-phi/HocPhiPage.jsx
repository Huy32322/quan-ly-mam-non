import { useCallback } from 'react'
import dayjs from 'dayjs'
import { Alert, Empty, Segmented, Spin, Tag, Typography } from 'antd'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { thangVN, tienVN, TRANG_THAI_HD } from '../../../utils/hocPhi'
import useConDangChon from '../useConDangChon'

function TheHoaDon({ hd }) {
  const daThu = hd.trangThaiThanhToan === 'Đã thanh toán'
  return (
    <div className={`the-hoa-don${hd.quaHan ? ' qua-han' : ''}`} data-thang={`${hd.nam}-${hd.thang}`}>
      <div className="the-hoa-don-dau">
        <strong>Tháng {thangVN(hd.thang, hd.nam)}</strong>
        <span className="lop">{hd.tenLop}</span>
        <Tag color={TRANG_THAI_HD[hd.trangThaiThanhToan]} style={{ marginLeft: 'auto', marginRight: 0 }}>
          {hd.trangThaiThanhToan}
        </Tag>
      </div>
      <div className="the-hoa-don-tong">
        <span className="so-tien">{tienVN(hd.tongTien)}</span>
        <span className={`han${hd.quaHan ? ' tre' : ''}`}>
          {daThu ? `Đã nộp ${dayjs(hd.ngayThanhToan).format('DD/MM/YYYY')}`
            : `${hd.quaHan ? 'Quá hạn' : 'Hạn nộp'} ${dayjs(hd.hanThanhToan).format('DD/MM/YYYY')}`}
        </span>
      </div>
      <ul className="the-hoa-don-dong">
        {hd.chiTiet.map((c) => (
          <li key={c.maKhoanThu}>
            <span>
              {c.tenKhoanThu}
              {c.loaiTinhPhi === 'TheoNgayAn' && (
                <em>{c.soLuong} ngày × {tienVN(c.donGiaApDung)}</em>
              )}
            </span>
            <span className="so-tien">{tienVN(c.thanhTien)}</span>
          </li>
        ))}
      </ul>
      <div className="the-hoa-don-chan">
        Mã hóa đơn #{hd.maHoaDon} · {hd.soNgayAnThucTe} ngày ăn bán trú
        {hd.chiTiet.every((c) => c.loaiTinhPhi === 'TheoNgayAn')
          && ' · phí cố định tính ở lớp bé học nhiều ngày hơn'}
      </div>
    </div>
  )
}

/** Phụ huynh - Học phí của con: tổng còn phải đóng + hóa đơn từng tháng (mới nhất trước). ?con= trên URL. */
export default function HocPhiPage() {
  const { ds, conChon, chonCon, loi, dangTai } = useConDangChon()
  const maTre = conChon?.maTre
  const hamTai = useCallback(() => (maTre ? phuHuynhApi.getHocPhi(maTre) : Promise.resolve(null)), [maTre])
  const hp = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'HocPhi' && hp.taiLai())

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!conChon) return <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />

  const dsHd = hp.data?.ds ?? []
  const conNo = Number(hp.data?.tongConNo ?? 0)
  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>Học phí</Typography.Title>
      {ds.length > 1 && (
        <Segmented block value={conChon.maTre} onChange={chonCon} style={{ marginBottom: 12 }}
          options={ds.map((c) => ({ value: c.maTre, label: c.biDanh || c.hoTen.split(' ').pop() }))} />
      )}
      {hp.loi && <Alert type="error" showIcon title={hp.loi.message} />}
      <Spin spinning={hp.dangTai}>
        {hp.data && dsHd.length > 0 && (
          <div className={`tong-hoc-phi${conNo > 0 ? '' : ' het-no'}`}>
            <div className="nhan">{conNo > 0 ? `Còn phải đóng cho bé ${hp.data.hoTen.split(' ').pop()}` : 'Đã đóng đủ học phí'}</div>
            <div className="so-tien">{tienVN(conNo)}</div>
            {hp.data.soQuaHan > 0 && <div className="qua-han">{hp.data.soQuaHan} hóa đơn đã quá hạn</div>}
            {conNo > 0 && <div className="huong-dan">Phụ huynh vui lòng nộp tại văn phòng nhà trường trước hạn.</div>}
          </div>
        )}
        {!hp.dangTai && hp.data && dsHd.length === 0 ? (
          <Empty description="Chưa có hóa đơn học phí nào" image={Empty.PRESENTED_IMAGE_SIMPLE} />
        ) : (
          dsHd.map((hd) => <TheHoaDon key={hd.maHoaDon} hd={hd} />)
        )}
      </Spin>
    </div>
  )
}
