import { useCallback } from 'react'
import { Link, useParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Result, Skeleton } from 'antd'
import publicApi from '../../api/publicApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'

/** Một tin tức đầy đủ (giữ xuống dòng như khi admin soạn). */
export default function TinChiTietPage() {
  const { ma } = useParams()
  const hamTai = useCallback(() => publicApi.getTin(ma), [ma])
  const { data: tin, loi } = useTaiDuLieu(hamTai)
  return (
    <section className="section">
      <div className="container tin-chi-tiet">
        <Link to="/tin-tuc">← Tất cả tin tức</Link>
        {loi && <Result status="404" title="Không tìm thấy tin" subTitle={loi.message} />}
        {!tin && !loi && <Skeleton active />}
        {tin && (
          <article>
            <h1>{tin.tieuDe}</h1>
            <div className="ngay">Đăng ngày {dayjs(tin.ngayTao).format('DD/MM/YYYY')}</div>
            <div className="noi-dung">{tin.noiDung}</div>
          </article>
        )}
      </div>
    </section>
  )
}
