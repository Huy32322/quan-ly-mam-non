import anhLop from '../assets/wish-angle/lop-hoc.jpg'
import iconNang from '../assets/wish-angle/nang.svg'

/**
 * Khối chào đầu trang (trang đầu của admin và giáo viên): tên trang, lời chào, mô tả; ảnh lớp học trong khung bo
 * góc bên phải. mucTrang là tiêu đề trang (heading); children (VD ngày hôm nay) và phai (nút thao tác, VD "Tải lại")
 * nằm chung một hàng dưới lời chào.
 */
export default function LoiChao({ mucTrang, xinChao, moTa, phai, children }) {
  return (
    <section className="loi-chao">
      <div className="loi-chao-chu">
        <h2 className="loi-chao-muc">{mucTrang}</h2>
        <p className="loi-chao-ten">{xinChao}</p>
        {moTa && <p className="loi-chao-mo-ta">{moTa}</p>}
        {(children || phai) && <div className="loi-chao-hang">{children}{phai}</div>}
      </div>
      <div className="loi-chao-anh" aria-hidden="true">
        <img src={anhLop} alt="" />
        <span className="loi-chao-khau-hieu">
          <img src={iconNang} alt="" width={16} height={16} />Mỗi ngày đến trường là một ngày vui!
        </span>
      </div>
    </section>
  )
}
