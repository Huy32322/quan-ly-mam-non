import { Empty } from 'antd'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { tienVN } from '../../../utils/hocPhi'
import { CHU_PHU, duongCot, LUOI, MAU_1, MAU_2, tienGon, vachDep } from './bieuDo'
import XemDangBang from './XemDangBang'

const KHE = 2 // khe màu nền giữa 2 đoạn của cột chồng (không vẽ viền quanh đoạn)

/**
 * 1 đoạn của cột chồng. Đoạn "đã thu" (dưới) nhường KHE px phía trên nếu còn đoạn "còn phải thu";
 * đầu trên cùng của cột bo 4px, gốc vuông.
 */
function Doan({ x, y, width, height, fill, payload, tren }) {
  if (!height || height <= 0) return <g />
  const conDoanTren = !tren && Number(payload.conLai) > 0
  const h = conDoanTren ? Math.max(0, height - KHE) : height
  const y0 = conDoanTren ? y + KHE : y
  return <path d={duongCot(x, y0, width, h, conDoanTren ? 0 : 4)} fill={fill} />
}

function GoiY({ active, payload }) {
  if (!active || !payload?.length) return null
  const d = payload[0].payload
  return (
    <div className="goi-y-bieu-do">
      <div>Tháng {d.thang}/{d.nam}</div>
      {d.soHoaDon === 0 ? <strong>Chưa chốt sổ</strong> : (
        <>
          <strong>Phải thu {tienVN(d.phaiThu)}</strong>
          <div><span className="o-mau" style={{ background: MAU_1 }} />Đã thu {tienVN(d.daThu)}</div>
          <div><span className="o-mau" style={{ background: MAU_2 }} />Còn phải thu {tienVN(d.conLai)}</div>
          <div>{d.soHoaDon} hóa đơn</div>
        </>
      )}
    </div>
  )
}

/** Học phí 6 tháng gần nhất: cột chồng đã thu + còn phải thu = phải thu (cùng 1 đơn vị tiền, 1 trục). */
export default function BieuDoHocPhi({ ds }) {
  if (ds.every((d) => d.soHoaDon === 0)) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa chốt sổ học phí tháng nào trong 6 tháng gần đây" />
  }
  const data = ds.map((d) => ({ ...d, nhan: `${d.thang}/${d.nam}` }))
  const vach = vachDep(Math.max(...ds.map((d) => Number(d.phaiThu))))
  return (
    <>
      <div className="chu-giai" aria-hidden="true">
        <span><span className="o-mau" style={{ background: MAU_1 }} />Đã thu</span>
        <span><span className="o-mau" style={{ background: MAU_2 }} />Còn phải thu</span>
      </div>
      <figure className="bieu-do-tq" aria-label="Biểu đồ học phí 6 tháng gần nhất: đã thu và còn phải thu">
        <ResponsiveContainer width="100%" height={230}>
          <BarChart data={data} margin={{ top: 8, right: 12, bottom: 0, left: 0 }} barCategoryGap="30%">
            <CartesianGrid vertical={false} stroke={LUOI} />
            <XAxis dataKey="nhan" tick={{ fill: CHU_PHU, fontSize: 11 }} axisLine={{ stroke: LUOI }} tickLine={false} />
            <YAxis domain={[0, vach.at(-1)]} ticks={vach} tickFormatter={tienGon} width={56} tick={{ fill: CHU_PHU, fontSize: 11 }} axisLine={false}
              tickLine={false} />
            <Tooltip content={<GoiY />} cursor={{ fill: 'rgba(0, 0, 0, 0.04)' }} isAnimationActive={false} />
            <Bar dataKey="daThu" name="Đã thu" stackId="hp" fill={MAU_1} maxBarSize={24} isAnimationActive={false}
              shape={(p) => <Doan {...p} />} />
            <Bar dataKey="conLai" name="Còn phải thu" stackId="hp" fill={MAU_2} maxBarSize={24} isAnimationActive={false}
              shape={(p) => <Doan {...p} tren />} />
          </BarChart>
        </ResponsiveContainer>
      </figure>
      <XemDangBang cot={['Tháng', 'Hóa đơn', 'Phải thu', 'Đã thu', 'Còn phải thu']}
        dong={[...data].reverse().map((d) => (d.soHoaDon
          ? [d.nhan, d.soHoaDon, tienVN(d.phaiThu), tienVN(d.daThu), tienVN(d.conLai)]
          : [d.nhan, 'Chưa chốt sổ', '—', '—', '—']))} />
    </>
  )
}
