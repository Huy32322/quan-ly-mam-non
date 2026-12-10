import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Drawer, Image, Input, Spin, Tag, Typography, Upload } from 'antd'
import { DownloadOutlined, UploadOutlined } from '@ant-design/icons'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { hienLoi } from '../../../utils/loiForm'
import nenAnh from '../../../utils/nenAnh'
import luuFile from '../../../utils/taiFile'
import { thangVN, tienVN, TRANG_THAI_GD, TRANG_THAI_HD } from '../../../utils/hocPhi'

const GIO = 'HH:mm DD/MM/YYYY'

function DongThongTin({ nhan, children }) {
  return (
    <div className="tt-dong">
      <span className="nhan">{nhan}</span>
      <span className="gia-tri">{children}</span>
    </div>
  )
}

function GuiBienLai({ maTre, maHoaDon, onXong }) {
  const { message } = App.useApp()
  const [anh, setAnh] = useState([])
  const [ghiChu, setGhiChu] = useState('')
  const [dangGui, setDangGui] = useState(false)

  const gui = async () => {
    if (!anh[0]) {
      message.warning('Vui lòng chọn ảnh biên lai chuyển khoản')
      return
    }
    setDangGui(true)
    try {
      await phuHuynhApi.guiBienLai(maTre, maHoaDon, { anh: await nenAnh(anh[0].originFileObj), ghiChu: ghiChu.trim() })
      message.success('Đã gửi biên lai, nhà trường sẽ xác nhận sớm')
      setAnh([])
      setGhiChu('')
      onXong()
    } catch (err) {
      hienLoi(err, { message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <section className="tt-khoi">
      <h4>Đã chuyển khoản? Gửi ảnh biên lai</h4>
      <Upload listType="picture" maxCount={1} accept="image/jpeg,image/png,image/webp" fileList={anh}
        beforeUpload={() => false} onChange={({ fileList }) => setAnh(fileList.slice(-1))}>
        <Button icon={<UploadOutlined />}>Chọn ảnh chụp màn hình chuyển khoản</Button>
      </Upload>
      <Input.TextArea value={ghiChu} onChange={(e) => setGhiChu(e.target.value)} maxLength={255} autoSize={{ minRows: 1, maxRows: 3 }}
        placeholder="Ghi chú (VD: chuyển từ tài khoản của bố)" style={{ margin: '10px 0' }} aria-label="Ghi chú biên lai" />
      <Button type="primary" block loading={dangGui} onClick={gui}>Gửi biên lai</Button>
    </section>
  )
}

/**
 * Thanh toán 1 hóa đơn (mở từ thẻ hóa đơn, ?hd= trên URL): mã VietQR đã điền sẵn số tiền + nội dung,
 * gửi ảnh biên lai, theo dõi trạng thái duyệt, tải biên lai PDF khi đã thanh toán.
 */
export default function ThanhToanDrawer({ maTre, maHoaDon, onClose, onDoi }) {
  const { message } = App.useApp()
  const hamTai = useCallback(() => phuHuynhApi.getThanhToan(maTre, maHoaDon), [maTre, maHoaDon])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [dangTaiPdf, setDangTaiPdf] = useState(false)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'HocPhi' && taiLai())

  const hd = data?.hoaDon
  const ck = data?.chuyenKhoan
  const choDuyet = data?.dsGiaoDich.find((g) => g.trangThaiGiaoDich === 'Chờ xác nhận')

  const taiPdf = async () => {
    setDangTaiPdf(true)
    try {
      luuFile(await phuHuynhApi.taiBienLai(maTre, maHoaDon), `bien-lai-hoc-phi-${hd.thang}-${hd.nam}.pdf`)
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangTaiPdf(false)
    }
  }

  return (
    <Drawer open placement="bottom" size="92%" onClose={onClose} className="drawer-thanh-toan"
      title={hd ? `Học phí tháng ${thangVN(hd.thang, hd.nam)}` : 'Thanh toán học phí'}>
      {loi && <Alert type="error" showIcon title={loi.message} />}
      <Spin spinning={dangTai}>
        {hd && (
          <>
            <div className="tt-tong">
              <div>
                <div className="so-tien">{tienVN(hd.tongTien)}</div>
                <div className="phu">{hd.hoTen} · {hd.tenLop} · hạn {dayjs(hd.hanThanhToan).format('DD/MM/YYYY')}</div>
              </div>
              <Tag color={TRANG_THAI_HD[hd.trangThaiThanhToan]}>{hd.trangThaiThanhToan}</Tag>
            </div>

            {hd.trangThaiThanhToan === 'Đã thanh toán' && (
              <Alert type="success" showIcon style={{ marginBottom: 14 }}
                title={`Đã thanh toán lúc ${dayjs(hd.ngayThanhToan).format(GIO)}`}
                description={(
                  <Button icon={<DownloadOutlined />} loading={dangTaiPdf} onClick={taiPdf} style={{ marginTop: 6 }}>
                    Tải biên lai (PDF)
                  </Button>
                )} />
            )}
            {choDuyet && (
              <Alert type="info" showIcon style={{ marginBottom: 14 }}
                title="Nhà trường đang đối chiếu biên lai"
                description={`Đã gửi lúc ${dayjs(choDuyet.thoiGianTao).format(GIO)}. Bạn sẽ nhận thông báo khi được xác nhận.`} />
            )}

            {ck && data.guiBienLaiDuoc && (
              <section className="tt-khoi">
                <h4>Chuyển khoản bằng mã VietQR</h4>
                <div className="tt-qr">
                  <img src={ck.anhQr} alt={`Mã VietQR học phí tháng ${thangVN(hd.thang, hd.nam)}`} width={260} height={260} />
                </div>
                <Typography.Paragraph type="secondary" style={{ fontSize: 12, textAlign: 'center' }}>
                  Mở ứng dụng ngân hàng, chọn quét mã QR: số tiền và nội dung đã điền sẵn.
                </Typography.Paragraph>
                <DongThongTin nhan="Ngân hàng">{ck.tenNganHang}</DongThongTin>
                <DongThongTin nhan="Số tài khoản"><Typography.Text copyable>{ck.soTaiKhoan}</Typography.Text></DongThongTin>
                <DongThongTin nhan="Chủ tài khoản">{ck.chuTaiKhoan}</DongThongTin>
                <DongThongTin nhan="Số tiền">
                  <Typography.Text copyable={{ text: String(Math.round(ck.soTien)) }}>{tienVN(ck.soTien)}</Typography.Text>
                </DongThongTin>
                <DongThongTin nhan="Nội dung"><Typography.Text copyable strong>{ck.noiDung}</Typography.Text></DongThongTin>
              </section>
            )}
            {data.guiBienLaiDuoc && (
              <GuiBienLai maTre={maTre} maHoaDon={maHoaDon} onXong={() => { taiLai(); onDoi() }} />
            )}

            {data.dsGiaoDich.length > 0 && (
              <section className="tt-khoi">
                <h4>Lịch sử thanh toán</h4>
                {data.dsGiaoDich.map((g) => (
                  <div key={g.maGiaoDich} className="tt-giao-dich">
                    {g.anhMinhChung
                      ? <Image src={g.anhMinhChung} width={48} height={48} alt="Ảnh biên lai" style={{ objectFit: 'cover', borderRadius: 6 }} />
                      : <div className="tt-tien-mat">Tiền mặt</div>}
                    <div className="noi-dung">
                      <div>
                        <Tag color={TRANG_THAI_GD[g.trangThaiGiaoDich]}>{g.trangThaiGiaoDich}</Tag>
                        <span className="so-tien">{tienVN(g.soTien)}</span>
                      </div>
                      <div className="phu">
                        {g.phuongThuc === 'TienMat' ? 'Nộp tại văn phòng' : 'Chuyển khoản'} · {dayjs(g.thoiGianTao).format(GIO)}
                      </div>
                      {g.ghiChu && <div className={g.trangThaiGiaoDich === 'Từ chối' ? 'ghi-chu tu-choi' : 'ghi-chu'}>{g.ghiChu}</div>}
                    </div>
                  </div>
                ))}
              </section>
            )}
          </>
        )}
      </Spin>
    </Drawer>
  )
}
