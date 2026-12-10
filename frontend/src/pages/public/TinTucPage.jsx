import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Card, Col, Empty, Row, Skeleton, Typography } from 'antd'
import publicApi from '../../api/publicApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'

/** Tất cả tin tức & sự kiện của trường (50 tin mới nhất). */
export default function TinTucPage() {
  const hamTai = useCallback(() => publicApi.getTinTuc(50), [])
  const { data, loi } = useTaiDuLieu(hamTai)
  return (
    <section className="section">
      <div className="container">
        <h2>Tin tức & Sự kiện</h2>
        {loi && <Alert type="error" showIcon title={loi.message} />}
        {!data && !loi && <Skeleton active />}
        {data?.length === 0 && <Empty description="Chưa có tin nào" />}
        <Row gutter={[16, 16]}>
          {data?.map((t) => (
            <Col key={t.maThongBao} xs={24} md={12} lg={8}>
              <Link to={`/tin-tuc/${t.maThongBao}`} className="the-tin">
                <Card hoverable style={{ height: '100%' }}>
                  <Typography.Text type="secondary">{dayjs(t.ngayTao).format('DD/MM/YYYY')}</Typography.Text>
                  <Typography.Title level={5} style={{ marginTop: 8 }}>{t.tieuDe}</Typography.Title>
                  <Typography.Paragraph ellipsis={{ rows: 3 }} style={{ marginBottom: 0 }}>{t.noiDung}</Typography.Paragraph>
                </Card>
              </Link>
            </Col>
          ))}
        </Row>
      </div>
    </section>
  )
}
