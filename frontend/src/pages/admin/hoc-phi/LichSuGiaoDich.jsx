import { useCallback } from 'react'
import dayjs from 'dayjs'
import { Image, Spin, Tag, Typography } from 'antd'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { tienVN, TRANG_THAI_GD } from '../../../utils/hocPhi'

/** Lịch sử giao dịch của 1 hóa đơn (mở rộng dòng ở bảng hóa đơn tháng). */
export default function LichSuGiaoDich({ maHoaDon }) {
  const hamTai = useCallback(() => adminApi.getGiaoDichHoaDon(maHoaDon), [maHoaDon])
  const { data, dangTai } = useTaiDuLieu(hamTai)
  return (
    <div className="lich-su-gd">
      <div className="tieu-de-nho">Giao dịch</div>
      <Spin spinning={dangTai} size="small">
        {data?.length === 0 && <Typography.Text type="secondary">Chưa có giao dịch nào</Typography.Text>}
        {data?.map((g) => (
          <div key={g.maGiaoDich} className="dong-gd">
            {g.anhMinhChung && (
              <Image src={g.anhMinhChung} width={36} height={36} alt="Ảnh biên lai" style={{ objectFit: 'cover', borderRadius: 4 }} />
            )}
            <Tag color={TRANG_THAI_GD[g.trangThaiGiaoDich]}>{g.trangThaiGiaoDich}</Tag>
            <span>{g.phuongThuc === 'TienMat' ? 'Tiền mặt' : 'Chuyển khoản'} · {tienVN(g.soTien)}</span>
            <Typography.Text type="secondary">
              gửi {dayjs(g.thoiGianTao).format('HH:mm DD/MM')}
              {g.nguoiXacNhan && ` · ${g.nguoiXacNhan} xử lý ${dayjs(g.thoiGianXacNhan).format('HH:mm DD/MM')}`}
            </Typography.Text>
            {g.ghiChu && <Typography.Text type="secondary" italic>{g.ghiChu}</Typography.Text>}
          </div>
        ))}
      </Spin>
    </div>
  )
}
