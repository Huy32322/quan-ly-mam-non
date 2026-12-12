import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Empty, Modal, Skeleton } from 'antd'
import { BellOutlined, ReadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import publicApi from '../../api/publicApi'
import { useAuth, trangChuCua } from '../../auth/authContext'
import { TRUONG } from './wishAngle'
import anhLop from '../../assets/wish-angle/lop-hoc.jpg'
import anhVuon from '../../assets/wish-angle/khu-vuon.jpg'
import anhTin1 from '../../assets/wish-angle/tin-1-co-hoa.jpg'
import anhTin2 from '../../assets/wish-angle/tin-2-kham-suc-khoe.jpg'
import anhTin3 from '../../assets/wish-angle/tin-3-nong-trai.jpg'
import iconKhien from '../../assets/wish-angle/khien.svg'
import iconNang from '../../assets/wish-angle/nang.svg'
import iconTim from '../../assets/wish-angle/trai-tim.svg'
import iconNhaTre from '../../assets/wish-angle/khoi-nha-tre.svg'
import iconMam from '../../assets/wish-angle/khoi-mam.svg'
import iconChoi from '../../assets/wish-angle/khoi-choi.svg'
import iconLa from '../../assets/wish-angle/khoi-la.svg'
import tichXanh from '../../assets/wish-angle/dau-tich-xanh.svg'
import tichLam from '../../assets/wish-angle/dau-tich-lam.svg'
import tichCam from '../../assets/wish-angle/dau-tich-cam.svg'
import muiTenXanh from '../../assets/wish-angle/mui-ten-xanh.svg'
import muiTenLam from '../../assets/wish-angle/mui-ten-lam.svg'
import muiTenCam from '../../assets/wish-angle/mui-ten-cam.svg'
import iconThucDon from '../../assets/wish-angle/tien-ich-thuc-don.svg'
import iconSoLienLac from '../../assets/wish-angle/tien-ich-so-lien-lac.svg'

/** Ảnh minh họa cố định theo thứ tự tin trên trang chủ (tin mới nhất dùng ảnh 1...). */
const ANH_TIN = [anhTin1, anhTin2, anhTin3]

const MAU = {
  xanh: { lop: 'mau-xanh', tich: tichXanh, muiTen: muiTenXanh },
  lam: { lop: 'mau-lam', tich: tichLam, muiTen: muiTenLam },
  cam: { lop: 'mau-cam', tich: tichCam, muiTen: muiTenCam },
}

/** Nội dung giới thiệu từng khối (tên khối và độ tuổi lấy từ CSDL). */
const CHUONG_TRINH = {
  'Nhà trẻ': {
    mau: 'xanh', icon: iconNhaTre,
    y: ['Làm quen nề nếp sinh hoạt', 'Phát triển giác quan, vận động'],
    moTa: 'Bé làm quen môi trường tập thể trong vòng tay cô, phát triển vận động và ngôn ngữ đầu đời.',
    hoatDong: ['Ăn, ngủ, vệ sinh theo nề nếp', 'Trò chơi vận động, cảm giác', 'Nghe kể chuyện, đọc thơ, hát'],
  },
  'Khối Mầm': {
    mau: 'lam', icon: iconMam,
    y: ['Khơi mở ngôn ngữ, sáng tạo', 'Học qua trò chơi và trải nghiệm'],
    moTa: 'Bé khám phá thế giới qua giác quan, mạnh dạn giao tiếp và hình thành thói quen tự phục vụ.',
    hoatDong: ['Góc chơi đóng vai, xây dựng', 'Tạo hình, âm nhạc', 'Khám phá thiên nhiên quanh trường'],
  },
  'Khối Chồi': {
    mau: 'cam', icon: iconChoi,
    y: ['Tư duy khám phá, kỹ năng sống', 'Hợp tác và tự tin thể hiện'],
    moTa: 'Bé phát triển tư duy, kỹ năng giao tiếp và làm việc nhóm qua các dự án nhỏ mỗi tuần.',
    hoatDong: ['Thí nghiệm khoa học vui', 'Kỹ năng sống, an toàn', 'Hoạt động nhóm, biểu diễn'],
  },
  'Khối Lá': {
    mau: 'xanh', icon: iconLa,
    y: ['Sẵn sàng hành trang vào lớp 1', 'Tự lập và yêu thích học tập'],
    moTa: 'Bé chuẩn bị tâm thế vào lớp 1: làm quen chữ cái, chữ số, rèn tính tự lập và nề nếp học tập.',
    hoatDong: ['Làm quen chữ viết, tiền toán', 'Kỹ năng tự phục vụ, tự lập', 'Tham quan, trải nghiệm thực tế'],
  },
}

const CHUONG_TRINH_KHAC = { mau: 'xanh', icon: iconNhaTre, y: [], moTa: '', hoatDong: [] }

const TIEN_ICH = [
  {
    ten: 'Thực đơn tuần theo khối',
    icon: <img src={iconThucDon} alt="" width={24} height={24} />, nen: '#e2f5ee',
    moTa: ['Thực đơn cân bằng theo khối, công bố mỗi tuần.', 'Ba mẹ dễ dàng theo dõi bữa ăn của con.'],
  },
  {
    ten: 'Sổ liên lạc điện tử 2 chiều',
    icon: <img src={iconSoLienLac} alt="" width={24} height={24} />, nen: '#e0f2fe',
    moTa: ['Trao đổi trực tiếp với giáo viên, cập nhật những khoảnh khắc và tiến bộ mỗi ngày.'],
  },
  {
    ten: 'Điểm danh & báo phụ huynh tức thời',
    icon: <BellOutlined />, nen: '#e2f5ee',
    moTa: ['Giờ đến, giờ về của con được báo ngay tới ba mẹ.', 'Mọi thao tác gọn nhẹ trên một hệ thống.'],
  },
]

/** "12–35 tháng" cho nhà trẻ, "3–4 tuổi" cho các khối còn lại (CSDL lưu theo tháng). */
function doTuoi({ doTuoiTu, doTuoiDen }) {
  if (doTuoiDen < 36) return `${doTuoiTu}–${doTuoiDen} tháng`
  return `${Math.floor(doTuoiTu / 12)}–${Math.ceil(doTuoiDen / 12)} tuổi`
}

function TheKhoi({ khoi, onXem }) {
  const ct = CHUONG_TRINH[khoi.tenKhoi] || CHUONG_TRINH_KHAC
  const mau = MAU[ct.mau]
  return (
    <article className={`wa-the-khoi ${mau.lop}`}>
      <div className="wa-the-khoi-dau">
        <span className="wa-o-bieu-tuong"><img src={ct.icon} alt="" width={26} height={26} /></span>
        <span className="wa-tuoi">{doTuoi(khoi)}</span>
      </div>
      <h3>{khoi.tenKhoi}</h3>
      <ul className="wa-gach-dau">
        {ct.y.map((y) => (
          <li key={y}><img src={mau.tich} alt="" width={16} height={16} />{y}</li>
        ))}
      </ul>
      <button type="button" className="wa-lien-ket" onClick={() => onXem(khoi)}
        aria-label={`Khám phá chương trình ${khoi.tenKhoi}`}>
        Khám phá chương trình
        <img src={mau.muiTen} alt="" width={18} height={18} />
      </button>
    </article>
  )
}

function ChiTietKhoi({ khoi }) {
  const ct = CHUONG_TRINH[khoi.tenKhoi] || CHUONG_TRINH_KHAC
  const mau = MAU[ct.mau]
  return (
    <div className={`wa-chi-tiet-khoi ${mau.lop}`}>
      <span className="wa-tuoi">{doTuoi(khoi)}</span>
      {ct.moTa && <p style={{ marginTop: 16 }}>{ct.moTa}</p>}
      <ul className="wa-gach-dau">
        {ct.y.map((y) => (
          <li key={y}><img src={mau.tich} alt="" width={16} height={16} />{y}</li>
        ))}
      </ul>
      {ct.hoatDong.length > 0 && (
        <>
          <h4>Hoạt động tiêu biểu</h4>
          <ul className="wa-gach-dau">
            {ct.hoatDong.map((h) => (
              <li key={h}><img src={mau.tich} alt="" width={16} height={16} />{h}</li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}

export default function HomePage() {
  const { trangThai, nguoiDung } = useAuth()
  const [khoiLop, setKhoiLop] = useState(null)
  const [tinTuc, setTinTuc] = useState(null)
  const [loi, setLoi] = useState(null)
  const [khoiXem, setKhoiXem] = useState(null)

  useEffect(() => {
    Promise.all([publicApi.getKhoiLop(), publicApi.getTinTuc(3)])
      .then(([khoi, tin]) => {
        setKhoiLop(khoi)
        setTinTuc(tin)
      })
      .catch((err) => setLoi(err.message))
  }, [])

  const congVao = trangThai === 'da-dang-nhap' ? trangChuCua(nguoiDung.vaiTro) : '/dang-nhap'
  const dangTai = khoiLop === null && !loi

  return (
    <>
      <section className="wa-hero">
        <div className="wa-khung">
          <div className="wa-hero-chu">
            <span className="wa-vien-nhan">NƠI TUỔI THƠ HẠNH PHÚC BẮT ĐẦU</span>
            <h1>
              Ươm mầm tương lai&nbsp;–<br />
              <em>Kết nối yêu thương</em><br />
              giữa Nhà trường<br />
              &amp; Phụ huynh
            </h1>
            <p className="wa-hero-mo-ta">
              Mỗi em bé là một hạt mầm riêng biệt. Chúng tôi nuôi dưỡng sự tò mò, vun đắp lòng tự tin và cùng
              gia đình tạo nên những năm tháng đầu đời trọn vẹn yêu thương.
            </p>
            <div className="wa-hero-nut">
              <Link to="/#chuong-trinh" className="wa-nut wa-nut-chinh">Tìm hiểu chương trình</Link>
              <Link to={congVao} className="wa-nut wa-nut-phu">Cổng Phụ huynh / Giáo viên</Link>
            </div>
            <div className="wa-cam-ket">
              <img src={iconKhien} alt="" width={19} height={19} />
              An toàn mỗi ngày &nbsp;·&nbsp; Đồng hành cùng ba mẹ
            </div>
          </div>

          <div className="wa-hero-anh">
            <img className="wa-anh-lop" src={anhLop} width={548} height={426}
              alt={`Cô và các bé chơi xếp khối trong lớp học ${TRUONG.tenDayDu}`} />
            <div className="wa-huy-hieu">
              <img src={iconNang} alt="" width={22} height={22} />
              Một khởi đầu hạnh phúc
            </div>
            <div className="wa-the-yeu-thuong">
              <span className="wa-o-tim"><img src={iconTim} alt="" width={24} height={24} /></span>
              <div>
                <strong>Yêu thương &amp; thấu hiểu</strong>
                <span>Từ những điều nhỏ nhất mỗi ngày</span>
              </div>
            </div>
            <img className="wa-anh-vuon" src={anhVuon} width={230} height={170}
              alt="Các bé chăm sóc cây trong khu vườn của trường" />
          </div>
        </div>
      </section>

      {loi && (
        <div className="wa-khung" style={{ marginTop: 24 }}>
          <Alert type="error" showIcon title="Không tải được dữ liệu" description={loi} />
        </div>
      )}

      <section className="wa-chuong-trinh" id="chuong-trinh">
        <div className="wa-khung">
          <p className="wa-nhan-muc">Chương trình học</p>
          <h2 className="wa-tieu-de-muc">Lớn khôn từng ngày, theo cách của con</h2>
          <p className="wa-mo-ta-muc">Lộ trình phù hợp với từng độ tuổi, để con tự tin khám phá thế giới.</p>
          <div className="wa-luoi-khoi">
            {dangTai
              ? [0, 1, 2, 3].map((i) => <div key={i} className="wa-the-khoi"><Skeleton active /></div>)
              : (khoiLop || []).map((k) => <TheKhoi key={k.maKhoi} khoi={k} onXem={setKhoiXem} />)}
          </div>
        </div>
      </section>

      <section className="wa-gioi-thieu" id="gioi-thieu">
        <div className="wa-khung">
          <div className="wa-dau-muc-giua">
            <p className="wa-nhan-muc">Chăm sóc tận tâm · Kết nối thông minh</p>
            <h2 className="wa-tieu-de-muc">Con vui đến lớp, ba mẹ an tâm</h2>
          </div>
          <div className="wa-luoi-tien-ich">
            {TIEN_ICH.map((t) => (
              <article key={t.ten} className="wa-the-tien-ich">
                <span className="wa-o-bieu-tuong" style={{ background: t.nen }}>{t.icon}</span>
                <h3>{t.ten}</h3>
                <p>{t.moTa.map((dong, i) => <span key={dong}>{i > 0 && <br />}{dong}</span>)}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="wa-tin-tuc" id="tin-tuc">
        <div className="wa-khung">
          <div className="wa-dau-muc-ngang">
            <div>
              <p className="wa-nhan-muc">Nhịp sống {TRUONG.ten}</p>
              <h2 className="wa-tieu-de-muc">Bảng tin &amp; Sự kiện chung</h2>
              <p className="wa-mo-ta-muc">Cập nhật những thông tin mới nhất và khoảnh khắc đáng nhớ tại trường.</p>
            </div>
            <Link to="/tin-tuc" className="wa-xem-tat-ca">
              Xem tất cả tin tức <img src={muiTenXanh} alt="" width={18} height={18} />
            </Link>
          </div>
          {dangTai ? (
            <div className="wa-luoi-tin">
              {[0, 1, 2].map((i) => <div key={i} className="wa-the-tin" style={{ padding: 20 }}><Skeleton active /></div>)}
            </div>
          ) : (tinTuc || []).length === 0 ? (
            <Empty description="Chưa có tin tức" style={{ marginTop: 32 }} />
          ) : (
            <div className="wa-luoi-tin">
              {tinTuc.map((t, i) => (
                <Link key={t.maThongBao} to={`/tin-tuc/${t.maThongBao}`} className="wa-the-tin">
                  {ANH_TIN[i]
                    ? <img className="wa-anh-tin" src={ANH_TIN[i]} alt="" width={384} height={184} />
                    : <span className="wa-anh-tin-trong"><ReadOutlined style={{ fontSize: 40, color: '#0f766e' }} /></span>}
                  <div className="wa-than-tin">
                    <div className="wa-dong-tin">
                      <span className="wa-nhan-tin">Thông báo chung</span>
                      <span className="wa-ngay-tin">{dayjs(t.ngayTao).format('DD/MM/YYYY')}</span>
                    </div>
                    <h3>{t.tieuDe}</h3>
                    <p>{t.noiDung}</p>
                    <span className="wa-xem-chi-tiet">
                      Xem chi tiết <img src={muiTenXanh} alt="" width={18} height={18} />
                    </span>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>

      <Modal open={!!khoiXem} title={khoiXem?.tenKhoi} onCancel={() => setKhoiXem(null)} footer={[
        <a key="tu-van" className="wa-nut wa-nut-chinh" href={`tel:${TRUONG.soDienThoai}`}>Tư vấn tuyển sinh</a>,
      ]}>
        {khoiXem && <ChiTietKhoi khoi={khoiXem} />}
      </Modal>
    </>
  )
}
