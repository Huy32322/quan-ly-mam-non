import dayjs from 'dayjs'
import { Empty } from 'antd'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CHU, CHU_PHU, LUOI, MAU_1, phanTram } from './bieuDo'
import XemDangBang from './XemDangBang'

function GoiY({ active, payload }) {
  if (!active || !payload?.length) return null
  const d = payload[0].payload
  return (
    <div className="goi-y-bieu-do">
      <div>{dayjs(d.ngay).format('dddd, DD/MM/YYYY').replace(/^./, (c) => c.toUpperCase())}</div>
      <strong>{phanTram(d.tiLe)} có mặt</strong>
      <div>{d.coMat}/{d.soDiemDanh} trẻ được điểm danh</div>
    </div>
  )
}

/** Nhãn chỉ ở điểm cuối (ngày gần nhất). */
function NhanCuoi({ x, y, index, value, tong }) {
  if (index !== tong - 1) return null
  return (
    <text x={x} y={y - 12} textAnchor="end" fill={CHU} fontSize={12} fontWeight={600}>{phanTram(value)}</text>
  )
}

/** Tỉ lệ có mặt toàn trường theo ngày (1 đường, không cần chú giải; tiêu đề ở thẻ bao ngoài). */
export default function BieuDoChuyenCan({ ds }) {
  if (!ds.length) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có ngày điểm danh nào trong năm học" />
  }
  const thapNhat = Math.min(...ds.map((d) => d.tiLe))
  const gan = Math.max(0, Math.floor((thapNhat - 5) / 10) * 10)
  const duoi = 100 - gan > 60 ? 0 : gan
  // Vạch trục tròn: bước 5% nếu khoảng hẹp, 10% / 20% nếu rộng
  const buoc = 100 - duoi <= 30 ? 5 : 100 - duoi <= 60 ? 10 : 20
  const vach = Array.from({ length: (100 - duoi) / buoc + 1 }, (_, i) => duoi + i * buoc)
  return (
    <>
      <figure className="bieu-do-tq" aria-label={`Biểu đồ tỉ lệ có mặt ${ds.length} ngày học gần nhất`}>
        <ResponsiveContainer width="100%" height={230}>
          <LineChart data={ds} margin={{ top: 24, right: 20, bottom: 0, left: 0 }}>
            <CartesianGrid vertical={false} stroke={LUOI} />
            <XAxis dataKey="ngay" tickFormatter={(v) => dayjs(v).format('DD/MM')} tick={{ fill: CHU_PHU, fontSize: 11 }}
              axisLine={{ stroke: LUOI }} tickLine={false} minTickGap={18} padding={{ left: 8, right: 8 }} />
            <YAxis domain={[duoi, 100]} ticks={vach} tickFormatter={(v) => `${v}%`} width={44}
              tick={{ fill: CHU_PHU, fontSize: 11 }} axisLine={false} tickLine={false} />
            <Tooltip content={<GoiY />} cursor={{ stroke: '#bdbdbd' }} isAnimationActive={false} />
            <Line type="monotone" dataKey="tiLe" stroke={MAU_1} strokeWidth={2} strokeLinecap="round" isAnimationActive={false}
              dot={(p) => (p.index === ds.length - 1
                ? <circle key={p.index} cx={p.cx} cy={p.cy} r={4} fill={MAU_1} stroke="#fff" strokeWidth={2} />
                : <g key={p.index} />)}
              activeDot={{ r: 5, fill: MAU_1, stroke: '#fff', strokeWidth: 2 }}
              label={(p) => <NhanCuoi key={p.index} {...p} tong={ds.length} />} />
          </LineChart>
        </ResponsiveContainer>
      </figure>
      <XemDangBang cot={['Ngày', 'Có mặt', 'Được điểm danh', 'Tỉ lệ']}
        dong={[...ds].reverse().map((d) => [dayjs(d.ngay).format('DD/MM/YYYY'), d.coMat, d.soDiemDanh, phanTram(d.tiLe)])} />
    </>
  )
}
