import { useCallback } from 'react'
import dayjs from 'dayjs'
import { Alert, Empty, Segmented, Spin, Tag, Typography } from 'antd'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { bmiVN, MAU_DANH_GIA, soVN } from '../../../utils/bmi'
import { moTaThang } from '../../../utils/tuoi'
import useConDangChon from '../useConDangChon'
import BieuDoSoDo from './BieuDoSoDo'

function ChiSo({ nhan, moi, cu, truong, donVi }) {
  const chenh = cu ? Math.round((moi[truong] - cu[truong]) * 10) / 10 : null
  return (
    <div className="chi-so">
      <span>{nhan}</span>
      <strong>{soVN(moi[truong], 1)} {donVi}</strong>
      {chenh != null && (
        <em>{chenh > 0 ? '+' : ''}{soVN(chenh, 1)} {donVi} so với {dayjs(cu.ngayDo).format('DD/MM')}</em>
      )}
    </div>
  )
}

function TangTruongCon({ con }) {
  const hamTai = useCallback(() => phuHuynhApi.getTangTruong(con.maTre), [con.maTre])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && tb.tieuDe?.startsWith('Kết quả đo sức khỏe') && taiLai())

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && !data) return <Spin />
  const ds = data?.ds ?? []
  if (ds.length === 0) return <Empty description="Cô chưa nhập số đo nào cho bé" image={Empty.PRESENTED_IMAGE_SIMPLE} />

  const moi = ds[ds.length - 1]
  const cu = ds.length > 1 ? ds[ds.length - 2] : null
  return (
    <div>
      <div className="the-tang-truong">
        <div className="the-tang-truong-dau">
          Lần đo gần nhất: <strong>{dayjs(moi.ngayDo).format('DD/MM/YYYY')}</strong> ({moTaThang(moi.tuoiThang)})
        </div>
        <div className="luoi-chi-so">
          <ChiSo nhan="Chiều cao" moi={moi} cu={cu} truong="chieuCaoCm" donVi="cm" />
          <ChiSo nhan="Cân nặng" moi={moi} cu={cu} truong="canNangKg" donVi="kg" />
          <div className="chi-so">
            <span>BMI</span>
            <strong>{bmiVN(moi.chiSoBMI)}</strong>
            {moi.danhGiaTheChat && <Tag color={MAU_DANH_GIA[moi.danhGiaTheChat] ?? 'blue'}>{moi.danhGiaTheChat}</Tag>}
          </div>
        </div>
      </div>
      <BieuDoSoDo ds={ds} truong="chieuCaoCm" donVi="cm" tieuDe="Chiều cao (cm)" />
      <BieuDoSoDo ds={ds} truong="canNangKg" donVi="kg" tieuDe="Cân nặng (kg)" />

      <h4 className="tieu-de-muc">Các lần đo</h4>
      <table className="bang-so-do">
        <thead>
          <tr><th>Ngày đo</th><th>Cao (cm)</th><th>Nặng (kg)</th><th>BMI</th><th>Đánh giá</th></tr>
        </thead>
        <tbody>
          {[...ds].reverse().map((d) => (
            <tr key={d.maSucKhoe}>
              <td>{dayjs(d.ngayDo).format('DD/MM/YY')}</td>
              <td>{soVN(d.chieuCaoCm, 1)}</td>
              <td>{soVN(d.canNangKg)}</td>
              <td>{bmiVN(d.chiSoBMI)}</td>
              <td>{d.danhGiaTheChat ?? '—'}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <Typography.Paragraph type="secondary" style={{ fontSize: 12, marginTop: 8 }}>
        Đánh giá theo BMI chỉ mang tính tham khảo (ngưỡng gần đúng của WHO cho trẻ 2 - 6 tuổi), không thay cho khám của bác sĩ.
      </Typography.Paragraph>
    </div>
  )
}

/** Phụ huynh - Tăng trưởng: số đo mới nhất, biểu đồ chiều cao / cân nặng và bảng các lần đo. */
export default function TangTruongPage() {
  const { ds, conChon, chonCon, loi, dangTai } = useConDangChon()
  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!conChon) return <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />
  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>Tăng trưởng</Typography.Title>
      {ds.length > 1 && (
        <Segmented block value={conChon.maTre} onChange={chonCon} style={{ marginBottom: 12 }}
          options={ds.map((c) => ({ value: c.maTre, label: c.biDanh || c.hoTen.split(' ').pop() }))} />
      )}
      <TangTruongCon key={conChon.maTre} con={conChon} />
    </div>
  )
}
