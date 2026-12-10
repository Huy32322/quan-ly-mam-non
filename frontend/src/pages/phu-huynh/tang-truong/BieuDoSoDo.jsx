import dayjs from 'dayjs'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { soVN } from '../../../utils/bmi'
import { moTaThang } from '../../../utils/tuoi'

// Màu dữ liệu: ô màu 1 của bảng màu biểu đồ (đã kiểm tra độ tương phản / độ bão hòa trên nền trắng);
// chữ dùng màu chữ, không dùng màu dữ liệu.
const MAU = '#257de0'
const LUOI = '#e7e7e7'
const CHU_PHU = '#666666'

function GoiY({ active, payload, donVi }) {
  if (!active || !payload?.length) return null
  const d = payload[0].payload
  return (
    <div className="goi-y-bieu-do">
      <div>{dayjs(d.ngayDo).format('DD/MM/YYYY')} · {moTaThang(d.tuoiThang)}</div>
      <strong>{soVN(payload[0].value, 2)} {donVi}</strong>
    </div>
  )
}

/** Nhãn giá trị chỉ ở điểm cuối (lần đo mới nhất). */
function NhanCuoi({ x, y, index, value, tong, donVi }) {
  if (index !== tong - 1) return null
  return (
    <text x={x} y={y - 12} textAnchor="end" fill="#191919" fontSize={12} fontWeight={600}>
      {soVN(value, 1)} {donVi}
    </text>
  )
}

/** 1 chỉ số (chiều cao hoặc cân nặng) theo ngày đo: 1 đường, không cần chú giải; tiêu đề nằm ở thẻ bao ngoài. */
export default function BieuDoSoDo({ ds, truong, donVi, tieuDe }) {
  const giaTri = ds.map((d) => d[truong])
  const min = Math.min(...giaTri)
  const max = Math.max(...giaTri)
  const dem = Math.max(1, (max - min) * 0.25)
  return (
    <figure className="bieu-do" aria-label={`Biểu đồ ${tieuDe}`}>
      <figcaption>{tieuDe}</figcaption>
      <ResponsiveContainer width="100%" height={190}>
        <LineChart data={ds} margin={{ top: 22, right: 16, bottom: 0, left: -8 }}>
          <CartesianGrid vertical={false} stroke={LUOI} />
          <XAxis dataKey="ngayDo" tickFormatter={(v) => dayjs(v).format('DD/MM')} tick={{ fill: CHU_PHU, fontSize: 11 }}
            axisLine={{ stroke: LUOI }} tickLine={false} padding={{ left: 12, right: 12 }} />
          <YAxis domain={[Math.floor(min - dem), Math.ceil(max + dem)]} allowDecimals={false} width={44}
            tick={{ fill: CHU_PHU, fontSize: 11 }} axisLine={false} tickLine={false} tickCount={4} />
          <Tooltip content={<GoiY donVi={donVi} />} cursor={{ stroke: LUOI }} isAnimationActive={false} />
          <Line type="monotone" dataKey={truong} stroke={MAU} strokeWidth={2} strokeLinecap="round" strokeLinejoin="round"
            dot={{ r: 4, fill: MAU, stroke: '#fff', strokeWidth: 2 }} activeDot={{ r: 6, fill: MAU, stroke: '#fff', strokeWidth: 2 }}
            isAnimationActive={false}
            label={(p) => <NhanCuoi key={p.index} {...p} tong={ds.length} donVi={donVi} />} />
        </LineChart>
      </ResponsiveContainer>
    </figure>
  )
}
