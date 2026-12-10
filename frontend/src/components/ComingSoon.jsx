import { Result, Tag } from 'antd'
import { ToolOutlined } from '@ant-design/icons'

/** Màn hình giữ chỗ cho các chức năng chưa làm, ghi rõ ngày sẽ hoàn thiện theo kế hoạch. */
export default function ComingSoon({ title, day }) {
  return (
    <Result
      icon={<ToolOutlined style={{ color: '#1f7a5c' }} />}
      title={title}
      subTitle="Chức năng đang được xây dựng"
      extra={day ? <Tag color="green">Kế hoạch: Ngày {day}</Tag> : null}
    />
  )
}
