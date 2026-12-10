// Gợi ý nhanh cho các ô tình trạng (vẫn gõ tự do được, tối đa 100 ký tự)
export const GOI_Y = {
  tinhTrangAn: ['Ăn hết suất', 'Ăn được một nửa', 'Ăn ít, cô động viên thêm', 'Không ăn'],
  tinhTrangNgu: ['Ngủ ngon', 'Ngủ ít', 'Không ngủ'],
  tinhTrangVeSinh: ['Bình thường', 'Đi vệ sinh 2 lần', 'Đi ngoài lỏng', 'Tè dầm'],
}

export const MAC_DINH = { tinhTrangAn: 'Ăn hết suất', tinhTrangNgu: 'Ngủ ngon', tinhTrangVeSinh: 'Bình thường' }

export const TRUONG = ['tinhTrangAn', 'tinhTrangNgu', 'tinhTrangVeSinh', 'nhanXetGiaoVien']

/** Trẻ vắng ngày đó (đã điểm danh vắng) thì không ghi sổ / gắn ảnh. */
export const vang = (dong) => !!dong.trangThaiDiemDanh && dong.trangThaiDiemDanh !== 'Có mặt'
