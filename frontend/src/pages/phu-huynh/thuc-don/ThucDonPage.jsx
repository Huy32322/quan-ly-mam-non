import { useCallback } from 'react'
import { useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Empty, Segmented, Spin, Tag, Typography } from 'antd'
import { WarningOutlined } from '@ant-design/icons'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import ChonTuan from '../../../components/ChonTuan'
import { dauTuan, NGAY } from '../../../utils/tuan'
import useConDangChon from '../useConDangChon'

function TheNgay({ td, laHomNay }) {
  return (
    <div className={`the-thuc-don${laHomNay ? ' hom-nay' : ''}`} data-ngay={td.ngayApDung}>
      <div className="the-thuc-don-dau">
        <strong className="viet-hoa-dau">{dayjs(td.ngayApDung).format('dddd, DD/MM')}</strong>
        {laHomNay && <Tag color="green">Hôm nay</Tag>}
        {td.tongCalo && <span className="calo">{td.tongCalo} kcal</span>}
      </div>
      <div className="bua"><em className="nhan-bua sang">Sáng</em><span>{td.buaSang}</span></div>
      <div className="bua"><em className="nhan-bua trua">Trưa</em><span>{td.buaTrua}</span></div>
      <div className="bua"><em className="nhan-bua xe">Xế</em><span>{td.buaXe}</span></div>
      {td.ghiChu && <div className="ghi-chu-thuc-don">{td.ghiChu}</div>}
      {td.canhBaoDiUng.length > 0 && (
        <div className="canh-bao-di-ung">
          <WarningOutlined /> Có món chứa: {td.canhBaoDiUng.join(', ')}. Bé bị dị ứng, phụ huynh vui lòng nhắc cô.
        </div>
      )}
    </div>
  )
}

/** Phụ huynh - Thực đơn tuần theo khối lớp của con, nhắc món có thể gây dị ứng. ?tuan= & ?con= trên URL. */
export default function ThucDonPage() {
  const { ds, conChon, chonCon, loi, dangTai } = useConDangChon()
  const [params, setParams] = useSearchParams()
  const tuan = dauTuan(params.get('tuan') || dayjs())
  const doiTuan = (t) => {
    const moi = new URLSearchParams(params)
    moi.set('tuan', t)
    setParams(moi, { replace: true })
  }
  const maTre = conChon?.maTre
  const hamTai = useCallback(() => (maTre ? phuHuynhApi.getThucDon(maTre, tuan) : Promise.resolve(null)), [maTre, tuan])
  const td = useTaiDuLieu(hamTai)
  const homNay = dayjs().format(NGAY)

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!conChon) return <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />

  const dsNgay = td.data?.ds ?? []
  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>
        Thực đơn{td.data?.tenKhoi ? ` ${td.data.tenKhoi}` : ''}
      </Typography.Title>
      {ds.length > 1 && (
        <Segmented block value={conChon.maTre} onChange={chonCon} style={{ marginBottom: 8 }}
          options={ds.map((c) => ({ value: c.maTre, label: c.biDanh || c.hoTen.split(' ').pop() }))} />
      )}
      <ChonTuan tuan={tuan} onChange={doiTuan} gon />
      {td.data?.tienSuDiUng && (
        <Alert type="warning" showIcon style={{ marginBottom: 12 }} title={`${conChon.hoTen}: ${td.data.tienSuDiUng}`} />
      )}
      {td.loi && <Alert type="error" showIcon title={td.loi.message} />}
      <Spin spinning={td.dangTai}>
        {!td.dangTai && dsNgay.length === 0 ? (
          <Empty description="Nhà trường chưa đăng thực đơn tuần này" image={Empty.PRESENTED_IMAGE_SIMPLE} />
        ) : (
          dsNgay.map((t) => <TheNgay key={t.maThucDon} td={t} laHomNay={t.ngayApDung === homNay} />)
        )}
      </Spin>
    </div>
  )
}
