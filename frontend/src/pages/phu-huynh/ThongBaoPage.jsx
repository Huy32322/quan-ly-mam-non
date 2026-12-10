import { Alert, Button, Empty, Spin, Typography } from 'antd'
import MucThongBao from '../../components/thong-bao/MucThongBao'
import useHopThu from '../../components/thong-bao/useHopThu'

/** Hộp thư thông báo của phụ huynh (mở từ chuông trên thanh đầu trang). */
export default function ThongBaoPage() {
  const { ds, dangTai, loi, conNua, xemThem, danhDau, docTatCa } = useHopThu(20)
  const coChuaDoc = ds.some((t) => !t.daDoc)

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>Thông báo</Typography.Title>
        <Button size="small" disabled={!coChuaDoc} onClick={docTatCa}>Đọc tất cả</Button>
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Spin spinning={dangTai && ds.length === 0}>
        <div className="khung-thong-bao" style={{ minHeight: 120 }}>
          {ds.length === 0 && !dangTai && <Empty description="Chưa có thông báo nào" style={{ padding: 24 }} />}
          {ds.map((tb) => <MucThongBao key={tb.maThongBao} tb={tb} onChon={danhDau} />)}
        </div>
      </Spin>
      {conNua && (
        <Button block style={{ marginTop: 12 }} onClick={xemThem} loading={dangTai}>Xem thêm</Button>
      )}
    </div>
  )
}
