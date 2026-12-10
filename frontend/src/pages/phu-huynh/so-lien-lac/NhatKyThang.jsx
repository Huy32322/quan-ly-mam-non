import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Empty, Image, Input, Spin } from 'antd'
import { LeftOutlined, RightOutlined } from '@ant-design/icons'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'

const SO_NGAY_PHAN_HOI = 7

function PhanHoi({ con, so, onXong }) {
  const { message } = App.useApp()
  const [dangSua, setDangSua] = useState(!so.phanHoiPhuHuynh)
  const [noiDung, setNoiDung] = useState(so.phanHoiPhuHuynh ?? '')
  const [dangGui, setDangGui] = useState(false)
  const conHan = !dayjs(so.ngay).isBefore(dayjs().subtract(SO_NGAY_PHAN_HOI, 'day'), 'day')

  const gui = async () => {
    setDangGui(true)
    try {
      await phuHuynhApi.phanHoi(con.maTre, so.maNhatKy, noiDung)
      message.success('Đã gửi phản hồi cho cô')
      setDangSua(false)
      onXong()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangGui(false)
    }
  }

  if (!dangSua || !conHan) {
    if (!so.phanHoiPhuHuynh) return null
    return (
      <div className="phan-hoi-cua-toi">
        <span><strong>Bạn phản hồi:</strong> {so.phanHoiPhuHuynh}</span>
        {conHan && <Button type="link" size="small" onClick={() => setDangSua(true)}>Sửa</Button>}
      </div>
    )
  }
  return (
    <div style={{ display: 'flex', gap: 8, marginTop: 10, alignItems: 'flex-end' }}>
      <Input.TextArea autoSize={{ minRows: 1, maxRows: 4 }} maxLength={500} placeholder="Nhắn lại cho cô..."
        value={noiDung} onChange={(e) => setNoiDung(e.target.value)} aria-label={`Phản hồi ngày ${dayjs(so.ngay).format('DD/MM')}`} />
      <Button type="primary" loading={dangGui} disabled={!noiDung.trim() || noiDung.trim() === (so.phanHoiPhuHuynh ?? '')}
        onClick={gui}>Gửi</Button>
    </div>
  )
}

function TheNgay({ con, so, onXong }) {
  const dong = [['Ăn', so.tinhTrangAn], ['Ngủ', so.tinhTrangNgu], ['Vệ sinh', so.tinhTrangVeSinh]].filter(([, v]) => v)
  return (
    <div className="the-so-lien-lac" data-ngay={so.ngay}>
      <div className="the-so-lien-lac-dau">
        <strong>{dayjs(so.ngay).format('dddd, DD/MM')}</strong>
        <span>Cô {so.tenGiaoVien}</span>
      </div>
      {dong.length > 0 && (
        <div className="tinh-trang">
          {dong.map(([nhan, v]) => <span key={nhan}><em>{nhan}</em>{v}</span>)}
        </div>
      )}
      {so.nhanXetGiaoVien && <p className="nhan-xet">{so.nhanXetGiaoVien}</p>}
      {so.album.length > 0 && (
        <Image.PreviewGroup>
          <div className="luoi-anh">
            {so.album.map((url) => (
              <Image key={url} src={url} alt={`Ảnh ngày ${dayjs(so.ngay).format('DD/MM')}`} height={96}
                style={{ objectFit: 'cover' }} width="100%" />
            ))}
          </div>
        </Image.PreviewGroup>
      )}
      <PhanHoi key={so.phanHoiPhuHuynh ?? ''} con={con} so={so} onXong={onXong} />
    </div>
  )
}

/** Sổ liên lạc theo tháng, mới nhất trước; cô ghi / đăng ảnh thì tự tải lại. */
export default function NhatKyThang({ con }) {
  const [thang, setThang] = useState(() => dayjs().format('YYYY-MM'))
  const hamTai = useCallback(() => phuHuynhApi.getSoLienLac(con.maTre, thang), [con.maTre, thang])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && taiLai())
  const thangNay = dayjs().format('YYYY-MM')

  return (
    <div>
      <div className="chon-thang">
        <Button type="text" icon={<LeftOutlined />} aria-label="Tháng trước"
          onClick={() => setThang(dayjs(thang).subtract(1, 'month').format('YYYY-MM'))} />
        <strong>Tháng {dayjs(thang).format('MM/YYYY')}</strong>
        <Button type="text" icon={<RightOutlined />} aria-label="Tháng sau" disabled={thang >= thangNay}
          onClick={() => setThang(dayjs(thang).add(1, 'month').format('YYYY-MM'))} />
      </div>
      {loi && <Alert type="error" showIcon title={loi.message} />}
      <Spin spinning={dangTai && !data}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12, minHeight: 80 }}>
          {data?.length === 0 && <Empty description="Tháng này chưa có sổ liên lạc" />}
          {(data ?? []).map((so) => <TheNgay key={so.maNhatKy} con={con} so={so} onXong={taiLai} />)}
        </div>
      </Spin>
    </div>
  )
}
