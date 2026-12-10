import { Empty, Typography } from 'antd'
import { Bar, BarChart, LabelList, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CHU, CHU_PHU, MAU_1 } from './bieuDo'

function GoiY({ active, payload, tong }) {
  if (!active || !payload?.length) return null
  const d = payload[0].payload
  return (
    <div className="goi-y-bieu-do">
      <div>{d.danhGia}</div>
      <strong>{d.soTre} trẻ</strong>
      <div>{tong ? Math.round((d.soTre * 100) / tong) : 0}% số trẻ đã đo</div>
    </div>
  )
}

/** Hình ngang bo 4px ở đầu dữ liệu (bên phải), vuông ở trục gốc. */
function Thanh({ x, y, width, height, fill }) {
  if (!width || width <= 0) return <g />
  const r = Math.min(4, width, height / 2)
  return (
    <path fill={fill}
      d={`M${x},${y} L${x + width - r},${y} Q${x + width},${y} ${x + width},${y + r} L${x + width},${y + height - r} Q${x + width},${y + height} ${x + width - r},${y + height} L${x},${y + height} Z`} />
  )
}

/** Phân loại BMI theo lần đo gần nhất của trẻ đang học: 1 chuỗi, số ở đầu thanh. */
export default function BieuDoTheChat({ theChat }) {
  const tong = theChat.ds.reduce((a, d) => a + d.soTre, 0)
  if (tong === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có số đo sức khỏe nào" />
  }
  return (
    <>
      <figure className="bieu-do-tq" aria-label="Biểu đồ phân loại thể chất theo BMI">
        <ResponsiveContainer width="100%" height={theChat.ds.length * 38 + 8}>
          <BarChart data={theChat.ds} layout="vertical" margin={{ top: 4, right: 40, bottom: 4, left: 0 }}>
            <XAxis type="number" hide allowDecimals={false} />
            <YAxis type="category" dataKey="danhGia" width={130} tick={{ fill: CHU_PHU, fontSize: 12 }} axisLine={false}
              tickLine={false} />
            <Tooltip content={<GoiY tong={tong} />} cursor={{ fill: 'rgba(0, 0, 0, 0.04)' }} isAnimationActive={false} />
            <Bar dataKey="soTre" fill={MAU_1} maxBarSize={20} isAnimationActive={false} shape={(p) => <Thanh {...p} />}>
              <LabelList dataKey="soTre" position="right" fill={CHU} fontSize={12} fontWeight={600} />
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </figure>
      <Typography.Text type="secondary" style={{ fontSize: 12 }}>
        Theo lần đo gần nhất của {tong} trẻ
        {theChat.soTreChuaDo > 0 && ` · ${theChat.soTreChuaDo} trẻ chưa có số đo`}.
        Đánh giá tham khảo, trẻ dưới 24 tháng không tự phân loại.
      </Typography.Text>
    </>
  )
}
