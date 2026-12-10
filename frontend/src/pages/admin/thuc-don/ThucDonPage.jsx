import { useCallback, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, App, Button, Popconfirm, Table, Typography } from 'antd'
import { CopyOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import ChonTuan from '../../../components/ChonTuan'
import { dauTuan, NGAY } from '../../../utils/tuan'
import ThucDonModal from './ThucDonModal'

function OThucDon({ td }) {
  return (
    <div className="o-thuc-don">
      <div><em>Sáng</em>{td.buaSang}</div>
      <div><em>Trưa</em>{td.buaTrua}</div>
      <div><em>Xế</em>{td.buaXe}</div>
      {(td.tongCalo || td.ghiChu) && (
        <div className="o-thuc-don-phu">{[td.tongCalo && `${td.tongCalo} kcal`, td.ghiChu].filter(Boolean).join(' · ')}</div>
      )}
    </div>
  )
}

/** Admin - Thực đơn: lưới tuần (thứ 2 - 6) x khối; ngày đã qua chỉ xem. ?tuan= trên URL giữ tuần đang xem. */
export default function ThucDonPage() {
  const { message } = App.useApp()
  const [params, setParams] = useSearchParams()
  const tuan = dauTuan(params.get('tuan') || dayjs())
  const doiTuan = (t) => setParams({ tuan: t }, { replace: true })
  const hamTai = useCallback(() => adminApi.getThucDonTuan(tuan), [tuan])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [sua, setSua] = useState(null) // { ngay, khoi, thucDon }
  const [dangChep, setDangChep] = useState(false)
  const homNay = dayjs().format(NGAY)

  const dsKhoi = data?.dsKhoi ?? []
  const ngayTrongTuan = [0, 1, 2, 3, 4].map((i) => dayjs(tuan).add(i, 'day').format(NGAY))
  const tim = (ngay, maKhoi) => data?.ds.find((t) => t.ngayApDung === ngay && t.maKhoi === maKhoi)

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

  const cot = [
    {
      title: 'Ngày',
      key: 'ngay',
      width: 120,
      fixed: 'left',
      render: (_, ngay) => (
        <div className={ngay === homNay ? 'ngay-hom-nay' : undefined}>
          <div className="viet-hoa-dau" style={{ fontWeight: 600 }}>{dayjs(ngay).format('dddd')}</div>
          <div style={{ color: '#8a9a93' }}>{dayjs(ngay).format('DD/MM')}{ngay === homNay ? ' · hôm nay' : ''}</div>
        </div>
      ),
    },
    ...dsKhoi.map((k) => ({
      title: k.tenKhoi,
      key: k.maKhoi,
      render: (_, ngay) => {
        const td = tim(ngay, k.maKhoi)
        const daQua = ngay < homNay
        if (!td) {
          return daQua ? <Typography.Text type="secondary">Không có</Typography.Text> : (
            <Button type="dashed" size="small" icon={<PlusOutlined />} aria-label={`Thêm thực đơn ${k.tenKhoi} ngày ${dayjs(ngay).format('DD/MM')}`}
              onClick={() => setSua({ ngay, khoi: k, thucDon: null })}>Thêm</Button>
          )
        }
        return (
          <div className="o-thuc-don-khung">
            <OThucDon td={td} />
            {!daQua && (
              <Button type="text" size="small" icon={<EditOutlined />} className="nut-sua-thuc-don"
                aria-label={`Sửa thực đơn ${k.tenKhoi} ngày ${dayjs(ngay).format('DD/MM')}`}
                onClick={() => setSua({ ngay, khoi: k, thucDon: td })} />
            )}
          </div>
        )
      },
    })),
  ]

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
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey={(ngay) => ngay} columns={cot} dataSource={data ? ngayTrongTuan : []} loading={dangTai}
        pagination={false} bordered size="small" className="bang-thuc-don" scroll={{ x: 900 }} />
      {sua && (
        <ThucDonModal ngay={sua.ngay} khoi={sua.khoi} dsKhoi={dsKhoi} thucDon={sua.thucDon}
          onClose={() => setSua(null)} onXong={() => { setSua(null); taiLai() }} />
      )}
    </>
  )
}
