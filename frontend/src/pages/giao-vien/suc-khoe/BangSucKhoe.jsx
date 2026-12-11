import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Avatar, Button, InputNumber, Popconfirm, Table, Tag, Typography } from 'antd'
import { DeleteOutlined, UserOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { bmiVN, danhGia, MAU_DANH_GIA, soVN, tinhBmi } from '../../../utils/bmi'
import { moTaThang } from '../../../utils/tuoi'

const TRUONG = ['chieuCaoCm', 'canNangKg']

/** Bảng nhập số đo 1 ngày của lớp. Chỉ gửi trẻ vừa nhập / sửa; đổi lớp / ngày thì tạo lại (bỏ phần chưa lưu). */
export default function BangSucKhoe({ maLop, ngay }) {
  const { message } = App.useApp()
  const hamTai = useCallback(() => giaoVienApi.getSucKhoe(maLop, ngay), [maLop, ngay])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [sua, setSua] = useState({}) // maTre -> { chieuCaoCm, canNangKg }
  const [dangLuu, setDangLuu] = useState(false)

  const ds = data?.ds ?? []
  const choSua = !!data?.duocSua
  const goc = (d) => ({ chieuCaoCm: d.soDo?.chieuCaoCm ?? null, canNangKg: d.soDo?.canNangKg ?? null })
  const giaTri = (d) => sua[d.maTre] ?? goc(d)
  const doi = (d, k, v) => setSua((s) => ({ ...s, [d.maTre]: { ...(s[d.maTre] ?? goc(d)), [k]: v } }))
  const khac = (d) => !!sua[d.maTre] && TRUONG.some((k) => (sua[d.maTre][k] ?? null) !== goc(d)[k])
  const daDoi = ds.filter(khac)

  const luu = async () => {
    const thieu = daDoi.find((d) => TRUONG.some((k) => giaTri(d)[k] == null))
    if (thieu) return message.warning(`Vui lòng nhập đủ chiều cao và cân nặng cho ${thieu.hoTen}`)
    setDangLuu(true)
    try {
      await giaoVienApi.luuSucKhoe(maLop, { ngay, ds: daDoi.map((d) => ({ maTre: d.maTre, ...giaTri(d) })) })
      message.success(`Đã lưu số đo ${daDoi.length} trẻ`)
      setSua({})
      taiLai()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangLuu(false)
    }
  }

  const xoa = async (d) => {
    try {
      await giaoVienApi.xoaSucKhoe(maLop, d.maTre, ngay)
      message.success(`Đã xóa số đo của ${d.hoTen}`)
      setSua(({ [d.maTre]: _bo, ...conLai }) => conLai)
      taiLai()
    } catch (err) {
      message.error(err.message)
    }
  }

  const chenh = (d, k, donVi) => {
    const v = giaTri(d)[k]
    const truoc = d.lanTruoc?.[k]
    if (v == null || truoc == null) return null
    const x = Math.round((v - truoc) * 10) / 10
    return <div className={`chenh-lech${x < 0 ? ' giam' : ''}`}>{x > 0 ? '+' : ''}{soVN(x, 1)} {donVi}</div>
  }

  const cot = [
    {
      title: 'Trẻ',
      key: 'tre',
      width: 210,
      render: (_, d) => (
        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <Avatar size="small" src={d.anhDaiDien ?? undefined} icon={<UserOutlined />} alt={d.hoTen} style={{ flexShrink: 0 }} />
          <div style={{ lineHeight: 1.3 }}>
            <Typography.Text strong>{d.hoTen}</Typography.Text>
            <div style={{ color: '#8a9a93', fontSize: 12 }}>{d.gioiTinh} · {moTaThang(d.tuoiThang)}</div>
          </div>
        </div>
      ),
    },
    {
      title: 'Lần đo trước',
      key: 'truoc',
      width: 170,
      render: (_, d) => d.lanTruoc ? (
        <span style={{ fontSize: 13 }}>
          <Typography.Text type="secondary">{dayjs(d.lanTruoc.ngayDo).format('DD/MM')}: </Typography.Text>
          {soVN(d.lanTruoc.chieuCaoCm, 1)} cm · {soVN(d.lanTruoc.canNangKg)} kg
        </span>
      ) : <Typography.Text type="secondary">Chưa đo</Typography.Text>,
    },
    {
      title: 'Chiều cao (cm)',
      key: 'cao',
      width: 130,
      render: (_, d) => (
        <>
          <InputNumber size="small" min={40} max={150} step={0.1} precision={1} style={{ width: '100%' }}
            value={giaTri(d).chieuCaoCm} onChange={(v) => doi(d, 'chieuCaoCm', v ?? null)} disabled={!choSua}
            aria-label={`Chiều cao ${d.hoTen}`} placeholder="cm" decimalSeparator="," />
          {chenh(d, 'chieuCaoCm', 'cm')}
        </>
      ),
    },
    {
      title: 'Cân nặng (kg)',
      key: 'nang',
      width: 130,
      render: (_, d) => (
        <>
          <InputNumber size="small" min={5} max={60} step={0.1} precision={1} style={{ width: '100%' }}
            value={giaTri(d).canNangKg} onChange={(v) => doi(d, 'canNangKg', v ?? null)} disabled={!choSua}
            aria-label={`Cân nặng ${d.hoTen}`} placeholder="kg" decimalSeparator="," />
          {chenh(d, 'canNangKg', 'kg')}
        </>
      ),
    },
    {
      title: 'BMI',
      key: 'bmi',
      width: 80,
      align: 'center',
      render: (_, d) => bmiVN(tinhBmi(giaTri(d).chieuCaoCm, giaTri(d).canNangKg)) || '—',
    },
    {
      title: 'Đánh giá (tham khảo)',
      key: 'danh-gia',
      render: (_, d) => {
        const dg = khac(d) ? danhGia(tinhBmi(giaTri(d).chieuCaoCm, giaTri(d).canNangKg), d.tuoiThang) : d.soDo?.danhGiaTheChat
        if (!dg) return d.tuoiThang < 24 && giaTri(d).canNangKg ? <Typography.Text type="secondary">Dưới 24 tháng</Typography.Text> : null
        return <Tag color={MAU_DANH_GIA[dg] ?? 'blue'}>{dg}</Tag>
      },
    },
    {
      title: '',
      key: 'xoa',
      width: 48,
      render: (_, d) => d.soDo && choSua && (
        <Popconfirm title={`Xóa số đo ngày này của ${d.hoTen}?`} okText="Xóa" cancelText="Không" onConfirm={() => xoa(d)}>
          <Button type="text" size="small" danger icon={<DeleteOutlined />} aria-label={`Xóa số đo ${d.hoTen}`} />
        </Popconfirm>
      ),
    },
  ]

  return (
    <>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {data && !choSua && <Alert type="info" showIcon title={data.lyDoKhongSua} style={{ marginBottom: 12 }} />}
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12, flexWrap: 'wrap' }}>
        <Tag color="green">Đã đo {data?.daDo ?? 0}/{ds.length}</Tag>
        <Typography.Text type="secondary" style={{ fontSize: 13 }}>
          BMI và đánh giá tự tính theo ngưỡng tham khảo của WHO cho trẻ 2 - 6 tuổi. Phụ huynh được báo khi có số đo mới.
        </Typography.Text>
      </div>
      <Table rowKey="maTre" columns={cot} dataSource={ds} loading={dangTai} pagination={false} size="small"
        tableLayout="fixed" scroll={{ x: 960 }} rowClassName={(d) => (khac(d) ? 'dong-da-doi' : '')} />
      {choSua && (
        <div className="thanh-luu" style={{
          position: 'sticky', bottom: 0, zIndex: 2, display: 'flex', gap: 12, alignItems: 'center', justifyContent: 'flex-end',
          marginTop: 12, padding: '10px 0', background: '#fff', borderTop: '1px solid #e6ece9',
        }}>
          {daDoi.length > 0 && (
            <>
              <Typography.Text type="warning">{daDoi.length} trẻ chưa lưu</Typography.Text>
              <Button onClick={() => setSua({})}>Hủy thay đổi</Button>
            </>
          )}
          <Button type="primary" loading={dangLuu} disabled={daDoi.length === 0} onClick={luu}>Lưu số đo</Button>
        </div>
      )}
    </>
  )
}
