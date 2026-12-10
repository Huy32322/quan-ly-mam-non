import dayjs from 'dayjs'
import { CheckSquareOutlined, DollarOutlined, MedicineBoxOutlined, NotificationOutlined } from '@ant-design/icons'

const BIEU_TUONG = {
  DiemDanh: <CheckSquareOutlined />,
  HocPhi: <DollarOutlined />,
  DanThuoc: <MedicineBoxOutlined />,
}

/** Hôm nay: "07:45"; năm nay: "09/12 07:45"; cũ hơn: "09/12/2025". */
function thoiGianNgan(chuoi) {
  const t = dayjs(chuoi)
  if (t.isSame(dayjs(), 'day')) return t.format('HH:mm')
  if (t.isSame(dayjs(), 'year')) return t.format('DD/MM HH:mm')
  return t.format('DD/MM/YYYY')
}

/** Một dòng thông báo; chưa đọc thì nền nhạt + chấm xanh. Bấm vào => onChon(tb). */
export default function MucThongBao({ tb, onChon, gon = false }) {
  return (
    <button type="button" className={`muc-thong-bao${tb.daDoc ? '' : ' chua-doc'}`} onClick={() => onChon?.(tb)}>
      <span className="muc-thong-bao-icon">{BIEU_TUONG[tb.loaiThongBao] ?? <NotificationOutlined />}</span>
      <span className="muc-thong-bao-than">
        <span className="muc-thong-bao-tieu-de">{tb.tieuDe}</span>
        <span className={gon ? 'muc-thong-bao-noi-dung gon' : 'muc-thong-bao-noi-dung'}>{tb.noiDung}</span>
        <span className="muc-thong-bao-gio">{thoiGianNgan(tb.ngayTao)}</span>
      </span>
      {!tb.daDoc && <span className="muc-thong-bao-cham" aria-label="Chưa đọc" />}
    </button>
  )
}
