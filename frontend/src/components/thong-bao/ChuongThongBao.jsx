import { useNavigate } from 'react-router-dom'
import { Badge, Button, Empty, Popover, Spin } from 'antd'
import { BellOutlined } from '@ant-design/icons'
import { useRealtime } from '../../realtime/realtimeContext'
import MucThongBao from './MucThongBao'
import useHopThu from './useHopThu'

function HopThuNhanh() {
  const { ds, dangTai, conNua, xemThem, danhDau, docTatCa } = useHopThu(8)
  const coChuaDoc = ds.some((t) => !t.daDoc)
  return (
    <div className="hop-thu-nhanh">
      <div className="hop-thu-nhanh-dau">
        <strong>Thông báo</strong>
        <Button type="link" size="small" disabled={!coChuaDoc} onClick={docTatCa}>Đánh dấu đã đọc tất cả</Button>
      </div>
      <Spin spinning={dangTai && ds.length === 0}>
        <div className="hop-thu-nhanh-ds">
          {ds.length === 0 && !dangTai && <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có thông báo" />}
          {ds.map((tb) => <MucThongBao key={tb.maThongBao} tb={tb} onChon={danhDau} gon />)}
          {conNua && <Button type="link" block onClick={xemThem} loading={dangTai}>Xem thêm</Button>}
        </div>
      </Spin>
    </div>
  )
}

/**
 * Chuông thông báo trên thanh đầu trang. Số đỏ = số chưa đọc (cập nhật realtime).
 * - denTrang: bấm chuông thì chuyển sang trang thông báo (phụ huynh, màn hình nhỏ).
 * - Không có denTrang: mở hộp thư nhanh dạng popover (admin, giáo viên).
 */
export default function ChuongThongBao({ denTrang, sang = false }) {
  const navigate = useNavigate()
  const { soChuaDoc, ketNoi } = useRealtime()

  const nut = (
    <button type="button" className="nut-chuong" aria-label="Thông báo" data-ket-noi={ketNoi}
      onClick={denTrang ? () => navigate(denTrang) : undefined}>
      <Badge count={soChuaDoc} size="small" overflowCount={99}>
        <BellOutlined style={{ fontSize: 20, color: sang ? '#fff' : undefined }} />
      </Badge>
    </button>
  )
  if (denTrang) return nut
  return (
    // destroyOnHidden: chỉ tải hộp thư khi mở, đóng là gỡ (lần mở sau tải lại danh sách mới)
    <Popover trigger="click" placement="bottomRight" arrow={false} content={<HopThuNhanh />} destroyOnHidden>
      {nut}
    </Popover>
  )
}
