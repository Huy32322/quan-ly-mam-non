import { useCallback, useState } from 'react'
import { Alert, App, Avatar, Button, Checkbox, DatePicker, Radio, Table, Tag, TimePicker, Tooltip, Typography } from 'antd'
import { CheckOutlined, LeftOutlined, RightOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import TraTreModal from './TraTreModal'
import { CO_MAT, CO_PHEP, KHONG_PHEP, LUA_CHON_TRANG_THAI, sangGio, tuGio } from './tienIch'

const NGAY = 'YYYY-MM-DD'

/** Điểm danh theo ngày: chọn ngày ở trên, bảng điểm danh bên dưới (đổi ngày / lớp thì bảng tạo lại, bỏ phần chưa lưu). */
export default function BangNgay({ maLop }) {
  const [ngay, setNgay] = useState(() => dayjs().format(NGAY))
  const homNay = dayjs().format(NGAY)

  return (
    <>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 16 }}>
        <Button icon={<LeftOutlined />} aria-label="Ngày trước" onClick={() => setNgay(dayjs(ngay).subtract(1, 'day').format(NGAY))} />
        <DatePicker value={dayjs(ngay)} format="dddd, DD/MM/YYYY" allowClear={false} aria-label="Ngày điểm danh"
          style={{ width: 210 }} disabledDate={(d) => d.isAfter(dayjs(), 'day')}
          onChange={(d) => d && setNgay(d.format(NGAY))} />
        <Button icon={<RightOutlined />} aria-label="Ngày sau" disabled={ngay >= homNay}
          onClick={() => setNgay(dayjs(ngay).add(1, 'day').format(NGAY))} />
        {ngay !== homNay && <Button type="link" onClick={() => setNgay(homNay)}>Về hôm nay</Button>}
      </div>
      <DanhSachDiemDanh key={`${maLop}-${ngay}`} maLop={maLop} ngay={ngay} />
    </>
  )
}

function DanhSachDiemDanh({ maLop, ngay }) {
  const { message } = App.useApp()
  const hamTai = useCallback(() => giaoVienApi.getDiemDanhNgay(maLop, ngay), [maLop, ngay])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [sua, setSua] = useState({}) // maTre -> { trangThai, gioDen, coAnBanTru } giáo viên vừa đổi, chưa lưu
  const [dangLuu, setDangLuu] = useState(false)
  const [traTre, setTraTre] = useState(null)

  const ds = data?.ds ?? []
  const choSua = !!data?.choPhepSua
  const goc = (d) => ({ trangThai: d.trangThai, gioDen: d.gioDen, coAnBanTru: d.coAnBanTru ?? true })
  const giaTri = (d) => sua[d.tre.maTre] ?? goc(d)
  const doi = (d, thayDoi) => setSua((s) => ({ ...s, [d.tre.maTre]: { ...(s[d.tre.maTre] ?? goc(d)), ...thayDoi } }))

  const khac = (d) => {
    const s = sua[d.tre.maTre]
    if (!s || !s.trangThai) return false
    if (s.trangThai !== d.trangThai) return true
    return s.trangThai === CO_MAT && (s.gioDen !== d.gioDen || s.coAnBanTru !== (d.coAnBanTru ?? true))
  }
  const daDoi = ds.filter(khac)
  const dem = (tt) => ds.filter((d) => giaTri(d).trangThai === tt).length
  const chuaDiemDanh = ds.filter((d) => !giaTri(d).trangThai).length

  // Trẻ chưa điểm danh: có đơn nghỉ đã xác nhận -> vắng có phép, còn lại -> có mặt
  const conLaiCoMat = () => setSua((s) => {
    const moi = { ...s }
    for (const d of ds) {
      if (!giaTri(d).trangThai) {
        moi[d.tre.maTre] = d.coDonNghi
          ? { trangThai: CO_PHEP, gioDen: null, coAnBanTru: false }
          : { trangThai: CO_MAT, gioDen: null, coAnBanTru: true }
      }
    }
    return moi
  })

  const luu = async () => {
    setDangLuu(true)
    try {
      await giaoVienApi.luuDiemDanh(maLop, {
        ngay,
        ds: daDoi.map((d) => {
          const s = sua[d.tre.maTre]
          const coMat = s.trangThai === CO_MAT
          return { maTre: d.tre.maTre, trangThai: s.trangThai, gioDen: coMat ? s.gioDen : null, coAnBanTru: coMat && s.coAnBanTru }
        }),
      })
      message.success(`Đã lưu điểm danh ${daDoi.length} trẻ`)
      setSua({})
      taiLai()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangLuu(false)
    }
  }

  const cot = [
    { title: '#', key: 'stt', width: 44, render: (_, __, i) => i + 1 },
    {
      title: 'Trẻ',
      key: 'tre',
      render: (_, d) => (
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <Avatar src={d.tre.anhDaiDien ?? undefined} icon={<UserOutlined />} alt={d.tre.hoTen} style={{ flexShrink: 0 }} />
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-start', minWidth: 0 }}>
            <Typography.Text strong>
              {d.tre.hoTen}{d.tre.biDanh && <Typography.Text type="secondary"> ({d.tre.biDanh})</Typography.Text>}
            </Typography.Text>
            <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
              {d.coDonNghi && <Tag color="orange">Có đơn nghỉ</Tag>}
              {d.tre.tienSuDiUng && (
                <Tooltip title={d.tre.tienSuDiUng}>
                  <Tag color="red" icon={<WarningOutlined />} style={{ maxWidth: 220, overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    {d.tre.tienSuDiUng}
                  </Tag>
                </Tooltip>
              )}
            </div>
          </div>
        </div>
      ),
    },
    {
      title: 'Điểm danh',
      key: 'trang-thai',
      width: 268,
      render: (_, d) => (
        <Radio.Group size="small" optionType="button" buttonStyle="solid" disabled={!choSua}
          options={LUA_CHON_TRANG_THAI} value={giaTri(d).trangThai ?? null}
          onChange={(e) => doi(d, e.target.value === CO_MAT
            ? { trangThai: CO_MAT, coAnBanTru: giaTri(d).trangThai === CO_MAT ? giaTri(d).coAnBanTru : true }
            : { trangThai: e.target.value, gioDen: null, coAnBanTru: false })} />
      ),
    },
    {
      title: 'Giờ đến',
      key: 'gio-den',
      width: 112,
      render: (_, d) => (giaTri(d).trangThai === CO_MAT
        ? <TimePicker size="small" format="HH:mm" placeholder="Khi lưu" style={{ width: 92 }} disabled={!choSua}
            needConfirm={false} aria-label={`Giờ đến ${d.tre.hoTen}`}
            value={sangGio(giaTri(d).gioDen)} onChange={(v) => doi(d, { gioDen: tuGio(v) })} />
        : <Typography.Text type="secondary">–</Typography.Text>),
    },
    {
      title: 'Ăn bán trú',
      key: 'an',
      width: 90,
      align: 'center',
      render: (_, d) => (
        <Checkbox checked={giaTri(d).trangThai === CO_MAT && giaTri(d).coAnBanTru} aria-label={`Ăn bán trú ${d.tre.hoTen}`}
          disabled={!choSua || giaTri(d).trangThai !== CO_MAT} onChange={(e) => doi(d, { coAnBanTru: e.target.checked })} />
      ),
    },
    {
      title: 'Về',
      key: 've',
      width: 170,
      render: (_, d) => {
        if (d.trangThai !== CO_MAT) return <Typography.Text type="secondary">–</Typography.Text>
        if (d.gioVe) {
          return (
            <div style={{ lineHeight: 1.3 }}>
              <Typography.Text>{d.gioVe}</Typography.Text>
              <div style={{ fontSize: 12, color: '#6b7b74' }}>{d.nguoiDon}</div>
            </div>
          )
        }
        return (
          <Button size="small" disabled={!choSua || khac(d)} onClick={() => setTraTre(d)}
            aria-label={`Trả trẻ ${d.tre.hoTen}`}>Trả trẻ</Button>
        )
      },
    },
  ]

  return (
    <>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {data && !choSua && <Alert type="info" showIcon title={data.lyDoKhongSua} style={{ marginBottom: 12 }} />}

      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12, flexWrap: 'wrap' }}>
        <Tag color="green">Có mặt {dem(CO_MAT)}</Tag>
        <Tag color="orange">Vắng có phép {dem(CO_PHEP)}</Tag>
        <Tag color="red">Vắng không phép {dem(KHONG_PHEP)}</Tag>
        <Tag>Chưa điểm danh {chuaDiemDanh}</Tag>
        <Button icon={<CheckOutlined />} style={{ marginLeft: 'auto' }} disabled={!choSua || chuaDiemDanh === 0}
          onClick={conLaiCoMat}>
          Trẻ còn lại có mặt
        </Button>
      </div>

      <Table rowKey={(d) => d.tre.maTre} columns={cot} dataSource={ds} loading={dangTai} pagination={false}
        size="small" tableLayout="fixed"
        rowClassName={(d) => (khac(d) ? 'dong-da-doi' : '')} />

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
          <Button type="primary" loading={dangLuu} disabled={daDoi.length === 0} onClick={luu}>
            Lưu điểm danh
          </Button>
        </div>
      )}

      {traTre && (
        <TraTreModal maLop={maLop} ngay={ngay} dong={traTre} onClose={() => setTraTre(null)}
          onXong={() => { setTraTre(null); taiLai() }} />
      )}
    </>
  )
}
