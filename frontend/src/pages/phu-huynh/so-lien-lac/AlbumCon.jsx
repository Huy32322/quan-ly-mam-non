import { useCallback } from 'react'
import dayjs from 'dayjs'
import { Alert, Empty, Image, Spin } from 'antd'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'

/** Tất cả ảnh cô đã gắn cho bé, mới nhất trước, nhóm theo ngày. */
export default function AlbumCon({ con }) {
  const hamTai = useCallback(() => phuHuynhApi.getAlbum(con.maTre), [con.maTre])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && taiLai())

  const nhom = []
  for (const anh of data ?? []) {
    const cuoi = nhom[nhom.length - 1]
    if (cuoi?.ngay === anh.ngay) cuoi.ds.push(anh)
    else nhom.push({ ngay: anh.ngay, ds: [anh] })
  }

  return (
    <div>
      {loi && <Alert type="error" showIcon title={loi.message} />}
      <Spin spinning={dangTai && !data}>
        <div style={{ minHeight: 80 }}>
          {data?.length === 0 && <Empty description="Chưa có ảnh nào của bé" />}
          <Image.PreviewGroup>
            {nhom.map((n) => (
              <section key={n.ngay} className="album-ngay">
                <div className="album-ngay-tieu-de">{dayjs(n.ngay).format('dddd, DD/MM/YYYY')}</div>
                <div className="luoi-anh">
                  {n.ds.map((a) => (
                    <Image key={a.url} src={a.url} alt={`Ảnh của ${con.hoTen}`} height={110} width="100%"
                      style={{ objectFit: 'cover' }} />
                  ))}
                </div>
              </section>
            ))}
          </Image.PreviewGroup>
        </div>
      </Spin>
    </div>
  )
}
