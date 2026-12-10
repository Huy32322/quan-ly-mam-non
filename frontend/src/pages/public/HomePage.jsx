import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Button, Card, Col, Empty, Row, Skeleton, Tag, Typography } from 'antd'
import { EnvironmentOutlined, MailOutlined, PhoneOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import publicApi from '../../api/publicApi'

const { Paragraph, Title, Text } = Typography

const MO_TA_KHOI = {
  'Nhà trẻ': 'Làm quen môi trường tập thể, phát triển vận động và ngôn ngữ đầu đời.',
  'Khối Mầm': 'Khám phá thế giới qua giác quan, hình thành nề nếp sinh hoạt.',
  'Khối Chồi': 'Phát triển tư duy, kỹ năng giao tiếp và làm việc nhóm.',
  'Khối Lá': 'Chuẩn bị tâm thế vào lớp 1: tiền đọc viết, tiền toán, tự lập.',
}

const CO_SO_VAT_CHAT = [
  { icon: '🏫', title: 'Phòng học chuẩn', text: 'Rộng rãi, thoáng mát, đồ dùng an toàn cho trẻ.' },
  { icon: '🍲', title: 'Bếp ăn một chiều', text: 'Thực đơn dinh dưỡng theo từng độ tuổi, công khai hằng tuần.' },
  { icon: '🌳', title: 'Sân chơi ngoài trời', text: 'Khu vận động, vườn rau và góc thiên nhiên cho bé.' },
  { icon: '📱', title: 'Kết nối phụ huynh', text: 'Sổ liên lạc điện tử, điểm danh và thông báo theo thời gian thực.' },
]

function thangTuoi(thang) {
  return thang % 12 === 0 ? `${thang / 12} tuổi` : `${thang} tháng`
}

export default function HomePage() {
  const [khoiLop, setKhoiLop] = useState(null)
  const [tinTuc, setTinTuc] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    Promise.all([publicApi.getKhoiLop(), publicApi.getTinTuc(6)])
      .then(([khoi, tin]) => {
        setKhoiLop(khoi)
        setTinTuc(tin)
      })
      .catch((err) => setLoi(err.message))
  }, [])

  return (
    <>
      <section className="hero">
        <div className="container">
          <Tag color="green" style={{ marginBottom: 16 }}>Tuyển sinh năm học 2027-2028</Tag>
          <h1>Nơi mỗi ngày đến trường là một ngày vui</h1>
          <p>
            Trường Mầm non Hoa Nắng chăm sóc và giáo dục trẻ từ 12 tháng đến 6 tuổi với triết lý
            “Học qua chơi – Lớn lên bằng yêu thương”. Phụ huynh theo dõi con mỗi ngày ngay trên điện thoại.
          </p>
          <Link to="/dang-nhap">
            <Button type="primary" size="large">Đăng nhập cổng thông tin</Button>
          </Link>
        </div>
      </section>

      <div className="container">
        {loi && <Alert type="error" showIcon title="Không tải được dữ liệu" description={loi}
          style={{ marginTop: 24 }} />}
      </div>

      <section className="section">
        <div className="container">
          <h2>Chương trình theo độ tuổi</h2>
          {khoiLop === null && !loi ? <Skeleton active /> : (
            <Row gutter={[16, 16]}>
              {(khoiLop || []).map((k) => (
                <Col key={k.maKhoi} xs={24} sm={12} lg={6}>
                  <Card style={{ height: '100%' }}>
                    <Title level={4} style={{ marginTop: 0 }}>{k.tenKhoi}</Title>
                    <Tag color="gold">{thangTuoi(k.doTuoiTu)} – {thangTuoi(k.doTuoiDen)}</Tag>
                    <Paragraph style={{ marginTop: 12, marginBottom: 0 }}>{MO_TA_KHOI[k.tenKhoi]}</Paragraph>
                  </Card>
                </Col>
              ))}
            </Row>
          )}
        </div>
      </section>

      <section className="section" style={{ background: '#fff' }}>
        <div className="container">
          <h2>Cơ sở vật chất</h2>
          <Row gutter={[16, 16]}>
            {CO_SO_VAT_CHAT.map((c) => (
              <Col key={c.title} xs={24} sm={12} lg={6}>
                <div style={{ fontSize: 32 }}>{c.icon}</div>
                <Title level={5}>{c.title}</Title>
                <Text type="secondary">{c.text}</Text>
              </Col>
            ))}
          </Row>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="dau-muc">
            <h2>Tin tức & Sự kiện</h2>
            <Link to="/tin-tuc">Xem tất cả tin →</Link>
          </div>
          {tinTuc === null && !loi ? <Skeleton active /> : (tinTuc || []).length === 0 ? <Empty /> : (
            <Row gutter={[16, 16]}>
              {tinTuc.map((t) => (
                <Col key={t.maThongBao} xs={24} md={12} lg={8}>
                  <Link to={`/tin-tuc/${t.maThongBao}`} className="the-tin">
                    <Card hoverable style={{ height: '100%' }}>
                      <Text type="secondary">{dayjs(t.ngayTao).format('DD/MM/YYYY')}</Text>
                      <Title level={5} style={{ marginTop: 8 }}>{t.tieuDe}</Title>
                      <Paragraph ellipsis={{ rows: 3 }} style={{ marginBottom: 0 }}>{t.noiDung}</Paragraph>
                    </Card>
                  </Link>
                </Col>
              ))}
            </Row>
          )}
        </div>
      </section>

      <section className="section" style={{ background: '#fff' }}>
        <div className="container">
          <h2>Liên hệ tuyển sinh</h2>
          <Paragraph><EnvironmentOutlined /> 123 Đường Hoa Nắng, Phường 1, TP. Hồ Chí Minh</Paragraph>
          <Paragraph><PhoneOutlined /> 028 3800 0000 (giờ hành chính)</Paragraph>
          <Paragraph><MailOutlined /> tuyensinh@hoanang.test</Paragraph>
        </div>
      </section>
    </>
  )
}
