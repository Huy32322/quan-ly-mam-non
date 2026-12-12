import { useCallback, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, App, Button, Popconfirm, Segmented, Table, Typography } from 'antd'
import { CopyOutlined, EditOutlined, FireOutlined, PlusOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import ChonTuan from '../../../components/ChonTuan'
import { dauTuan, NGAY } from '../../../utils/tuan'
import ThucDonModal from './ThucDonModal'
import iconNhaTre from '../../../assets/wish-angle/khoi-nha-tre.svg'
import iconMam from '../../../assets/wish-angle/khoi-mam.svg'
import iconChoi from '../../../assets/wish-angle/khoi-choi.svg'
import iconLa from '../../../assets/wish-angle/khoi-la.svg'

const BUA = [['buaSang', 'Sáng', 'sang'], ['buaTrua', 'Trưa', 'trua'], ['buaXe', 'Xế', 'xe']]

const iconKhoi = (ten) => (/nhà trẻ/i.test(ten) ? iconNhaTre : /mầm/i.test(ten) ? iconMam : /chồi/i.test(ten) ? iconChoi : iconLa)

function OThucDon({ td }) {
  return (
    <div className="o-thuc-don">
      {BUA.map(([truong, nhan, mau]) => (
        <div key={truong} className="o-thuc-don-bua">
          <em className={`nhan-bua ${mau}`}>{nhan}</em><span>{td[truong]}</span>
        </div>
      ))}
      {(td.tongCalo || td.ghiChu) && (
        <div className="o-thuc-don-phu">
          {td.tongCalo && <span className="nhan-calo"><FireOutlined /> {td.tongCalo} kcal</span>}
          {td.ghiChu && <span>{td.ghiChu}</span>}
        </div>
      )}
    </div>
  )
}

/**
 * Admin - Thực đơn: lưới tuần (thứ 2 - 6) x khối; ngày đã qua chỉ xem. Chọn một khối thì bảng đổi sang
 * Ngày x (Sáng | Trưa | Xế | Năng lượng). ?tuan= và ?khoi= trên URL giữ tuần / khối đang xem.
 */
export default function ThucDonPage() {
  const { message } = App.useApp()
  const [params, setParams] = useSearchParams()
  const tuan = dauTuan(params.get('tuan') || dayjs())
  const khoiUrl = params.get('khoi')
  const doiTuan = (t) => setParams(khoiUrl ? { tuan: t, khoi: khoiUrl } : { tuan: t }, { replace: true })
  const doiKhoi = (v) => setParams(v === 'tat-ca' ? { tuan } : { tuan, khoi: v }, { replace: true })
  const hamTai = useCallback(() => adminApi.getThucDonTuan(tuan), [tuan])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [sua, setSua] = useState(null) // { ngay, khoi, thucDon }
  const [dangChep, setDangChep] = useState(false)
  const homNay = dayjs().format(NGAY)

  const dsKhoi = data?.dsKhoi ?? []
  const ngayTrongTuan = [0, 1, 2, 3, 4].map((i) => dayjs(tuan).add(i, 'day').format(NGAY))
  const tim = (ngay, maKhoi) => data?.ds.find((t) => t.ngayApDung === ngay && t.maKhoi === maKhoi)
  const khoiChon = dsKhoi.find((k) => String(k.maKhoi) === khoiUrl)
  const ddmm = (ngay) => dayjs(ngay).format('DD/MM')

  const nutThem = (ngay, k) => (ngay < homNay ? <Typography.Text type="secondary">Không có</Typography.Text> : (
    <Button type="dashed" size="small" icon={<PlusOutlined />} aria-label={`Thêm thực đơn ${k.tenKhoi} ngày ${ddmm(ngay)}`}
      onClick={() => setSua({ ngay, khoi: k, thucDon: null })}>Thêm</Button>
  ))
  const nutSua = (ngay, k, td) => (ngay < homNay ? null : (
    <Button type="text" size="small" icon={<EditOutlined />} className="nut-sua-thuc-don"
      aria-label={`Sửa thực đơn ${k.tenKhoi} ngày ${ddmm(ngay)}`}
      onClick={() => setSua({ ngay, khoi: k, thucDon: td })} />
  ))

  const saoChep = async () => {
    setDangChep(true)
    try {
      const tuanTruoc = dayjs(tuan).subtract(7, 'day').format(NGAY)
      const kq = await adminApi.saoChepThucDon(tuanTruoc, tuan)
      message.success(kq.soThucDon ? `Đã sao chép ${kq.soThucDon} thực đơn từ tuần trước` : 'Tuần này đã đủ thực đơn, không có gì để sao chép')
      taiLai()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangChep(false)
    }
  }

  const cotNgay = {
    title: 'Ngày',
    key: 'ngay',
    width: 112,
    fixed: 'left',
    render: (_, ngay) => (
      <div className="ngay-thuc-don">
        <div className="viet-hoa-dau ngay-thuc-don-thu">{dayjs(ngay).format('dddd')}</div>
        <span className="ngay-thuc-don-so">{dayjs(ngay).format('DD/MM')}</span>
        {ngay === homNay && <span className="ngay-thuc-don-nhan">Hôm nay</span>}
      </div>
    ),
  }

  const cotTatCa = [
    cotNgay,
    ...dsKhoi.map((k) => ({
      title: <span className="tieu-de-khoi"><img src={iconKhoi(k.tenKhoi)} alt="" width={20} height={20} />{k.tenKhoi}</span>,
      key: k.maKhoi,
      render: (_, ngay) => {
        const td = tim(ngay, k.maKhoi)
        if (!td) return nutThem(ngay, k)
        return (
          <div className="o-thuc-don-khung">
            <OThucDon td={td} />
            {nutSua(ngay, k, td)}
          </div>
        )
      },
    })),
  ]

  // Một khối: mỗi bữa một cột; ngày chưa có thực đơn gộp cả hàng thành một ô "Thêm"
  const cotMotKhoi = (k) => {
    const thieu = (ngay) => !tim(ngay, k.maKhoi)
    const an = (ngay) => (thieu(ngay) ? { colSpan: 0 } : {})
    return [
      cotNgay,
      ...BUA.map(([truong, nhan, mau], i) => ({
        title: <em className={`nhan-bua ${mau}`}>Bữa {nhan.toLowerCase()}</em>,
        key: truong,
        onCell: (ngay) => (thieu(ngay) ? { colSpan: i === 0 ? BUA.length + 2 : 0 } : {}),
        render: (_, ngay) => {
          const td = tim(ngay, k.maKhoi)
          if (!td) return i === 0 ? nutThem(ngay, k) : null
          return <span className="mon-an">{td[truong]}</span>
        },
      })),
      {
        title: 'Năng lượng · ghi chú',
        key: 'calo',
        width: 190,
        onCell: an,
        render: (_, ngay) => {
          const td = tim(ngay, k.maKhoi)
          return td && (
            <div className="o-thuc-don-phu khong-vien">
              {td.tongCalo && <span className="nhan-calo"><FireOutlined /> {td.tongCalo} kcal</span>}
              {td.ghiChu && <span>{td.ghiChu}</span>}
            </div>
          )
        },
      },
      { title: '', key: 'sua', width: 52, onCell: an, render: (_, ngay) => nutSua(ngay, k, tim(ngay, k.maKhoi)) },
    ]
  }

  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 16, flexWrap: 'wrap' }}>
        <Typography.Title level={3} style={{ margin: 0 }}>Thực đơn</Typography.Title>
        <ChonTuan tuan={tuan} onChange={doiTuan} />
        {data?.suaDuoc && (
          <Popconfirm title="Sao chép thực đơn tuần trước vào các ngày còn trống của tuần này?" okText="Sao chép"
            cancelText="Không" onConfirm={saoChep}>
            <Button icon={<CopyOutlined />} loading={dangChep} style={{ marginLeft: 'auto' }}>Sao chép tuần trước</Button>
          </Popconfirm>
        )}
      </div>
      {dsKhoi.length > 0 && (
        <Segmented className="chon-khoi-thuc-don" value={khoiChon ? String(khoiChon.maKhoi) : 'tat-ca'} onChange={doiKhoi}
          options={[
            { value: 'tat-ca', label: 'Tất cả khối' },
            ...dsKhoi.map((k) => ({
              value: String(k.maKhoi),
              label: <span className="tieu-de-khoi"><img src={iconKhoi(k.tenKhoi)} alt="" width={18} height={18} />{k.tenKhoi}</span>,
            })),
          ]} />
      )}
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey={(ngay) => ngay} columns={khoiChon ? cotMotKhoi(khoiChon) : cotTatCa} dataSource={data ? ngayTrongTuan : []} loading={dangTai}
        pagination={false} bordered size="small" className={khoiChon ? 'bang-thuc-don mot-khoi' : 'bang-thuc-don'} scroll={{ x: 900 }}
        rowClassName={(ngay) => (ngay === homNay ? 'dong-hom-nay' : ngay < homNay ? 'dong-da-qua' : '')} />
      {sua && (
        <ThucDonModal ngay={sua.ngay} khoi={sua.khoi} dsKhoi={dsKhoi} thucDon={sua.thucDon}
          onClose={() => setSua(null)} onXong={() => { setSua(null); taiLai() }} />
      )}
    </>
  )
}
