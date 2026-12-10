/** Bảng số liệu dưới biểu đồ (mặc định thu gọn): cho người không đọc được màu / cần số chính xác. */
export default function XemDangBang({ cot, dong }) {
  return (
    <details className="xem-dang-bang">
      <summary>Xem dạng bảng</summary>
      <table className="bang-so-lieu">
        <thead>
          <tr>{cot.map((c, i) => <th key={c} style={{ textAlign: i === 0 ? 'left' : 'right' }}>{c}</th>)}</tr>
        </thead>
        <tbody>
          {dong.map((d) => (
            <tr key={d[0]}>{d.map((o, i) => <td key={i} style={{ textAlign: i === 0 ? 'left' : 'right' }}>{o}</td>)}</tr>
          ))}
        </tbody>
      </table>
    </details>
  )
}
