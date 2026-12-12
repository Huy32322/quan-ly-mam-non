import iconNang from '../assets/wish-angle/nang.svg'
import laTrangTri from '../assets/wish-angle/la-trang-tri.svg'

/** Phần trang trí cuối menu dọc (admin, giáo viên): khẩu hiệu, mặt trời, cụm lá. Chỉ hiện khi menu mở rộng. */
export default function TrangTriMenu() {
  return (
    <div className="trang-tri-menu" aria-hidden="true">
      <img className="trang-tri-menu-la" src={laTrangTri} alt="" width={150} height={142} />
      <img className="trang-tri-menu-nang" src={iconNang} alt="" width={30} height={30} />
      <p className="trang-tri-menu-chu">Ươm mầm hôm nay,<br />vững bước tương lai</p>
    </div>
  )
}
