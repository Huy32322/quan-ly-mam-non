import { useCallback, useState } from 'react'
import { Alert, App, AutoComplete, Avatar, Button, Input, Table, Tag, Typography } from 'antd'
import { CameraOutlined, FormOutlined, MessageOutlined, PictureOutlined, UserOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import AnhCuaTreModal from './AnhCuaTreModal'
import DangAnhModal from './DangAnhModal'
import { GOI_Y, MAC_DINH, TRUONG, vang } from './goiY'

const MAU_DIEM_DANH = { 'Có mặt': 'green', 'Vắng có phép': 'orange', 'Vắng không phép': 'red' }

/** Bảng ghi sổ liên lạc 1 ngày của lớp. Chỉ gửi các trẻ vừa sửa; đổi lớp / ngày thì tạo lại (bỏ phần chưa lưu). */
export default function GhiSoLienLac({ maLop, ngay }) {
  const { message } = App.useApp()
  const hamTai = useCallback(() => giaoVienApi.getSoLienLac(maLop, ngay), [maLop, ngay])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  const [sua, setSua] = useState({}) // maTre -> { tinhTrangAn, ... } đã sửa, chưa lưu
  const [dangLuu, setDangLuu] = useState(false)
  const [moDangAnh, setMoDangAnh] = useState(false)
  const [xemAnh, setXemAnh] = useState(null) // maTre

  // Phụ huynh vừa phản hồi => tải lại để thấy ngay (phần đang sửa vẫn giữ)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && taiLai())

  const ds = data?.ds ?? []
  const choSua = !!data?.duocSua
  const goc = (d) => Object.fromEntries(TRUONG.map((k) => [k, d.nhatKy?.[k] ?? '']))
  const giaTri = (d) => sua[d.tre.maTre] ?? goc(d)
  const doi = (d, k, v) => setSua((s) => ({ ...s, [d.tre.maTre]: { ...(s[d.tre.maTre] ?? goc(d)), [k]: v } }))
  const khac = (d) => {
    const s = sua[d.tre.maTre]
    return !!s && TRUONG.some((k) => (s[k] ?? '').trim() !== goc(d)[k])
  }
  const daDoi = ds.filter(khac)
  const coThePhoiDien = ds.filter((d) => !vang(d) && TRUONG.slice(0, 3).some((k) => !giaTri(d)[k]))

  const dienMacDinh = () => setSua((s) => {
    const moi = { ...s }
    for (const d of coThePhoiDien) {
      const hienTai = giaTri(d)
      moi[d.tre.maTre] = {
        ...hienTai,
        ...Object.fromEntries(Object.entries(MAC_DINH).map(([k, v]) => [k, hienTai[k] || v])),
      }
    }
    return moi
  })

  const luu = async () => {
    setDangLuu(true)
    try {
      await giaoVienApi.luuSoLienLac(maLop, {
        ngay,
        ds: daDoi.map((d) => ({ maTre: d.tre.maTre, ...giaTri(d) })),
      })
      message.success(`Đã lưu sổ liên lạc ${daDoi.length} trẻ`)
      setSua({})
      taiLai()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangLuu(false)
    }
  }

  const oGoiY = (d, k, nhan) => (
    <AutoComplete size="small" style={{ width: '100%' }} options={GOI_Y[k].map((v) => ({ value: v }))}
      value={giaTri(d)[k]} onChange={(v) => doi(d, k, v ?? '')} disabled={!choSua || vang(d)}
      maxLength={100} aria-label={`${nhan} ${d.tre.hoTen}`} placeholder={vang(d) ? '' : nhan} />
  )

  const cot = [
    {
      title: 'Trẻ',
      key: 'tre',
      width: 190,
      render: (_, d) => (
        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <Avatar size="small" src={d.tre.anhDaiDien ?? undefined} icon={<UserOutlined />} alt={d.tre.hoTen} style={{ flexShrink: 0 }} />
          <div style={{ minWidth: 0, lineHeight: 1.3 }}>
            <Typography.Text strong>{d.tre.hoTen}</Typography.Text>
            <div>
              {d.trangThaiDiemDanh
                ? <Tag color={MAU_DIEM_DANH[d.trangThaiDiemDanh]}>{d.trangThaiDiemDanh}</Tag>
                : <Tag>Chưa điểm danh</Tag>}
            </div>
          </div>
        </div>
      ),
    },
    { title: 'Ăn', key: 'an', width: 140, render: (_, d) => oGoiY(d, 'tinhTrangAn', 'Ăn') },
    { title: 'Ngủ', key: 'ngu', width: 118, render: (_, d) => oGoiY(d, 'tinhTrangNgu', 'Ngủ') },
    { title: 'Vệ sinh', key: 've-sinh', width: 128, render: (_, d) => oGoiY(d, 'tinhTrangVeSinh', 'Vệ sinh') },
    {
      title: 'Nhận xét của cô',
      key: 'nhan-xet',
      render: (_, d) => (
        <>
          <Input.TextArea size="small" autoSize={{ minRows: 1, maxRows: 4 }} maxLength={1000}
            value={giaTri(d).nhanXetGiaoVien} onChange={(e) => doi(d, 'nhanXetGiaoVien', e.target.value)}
            disabled={!choSua || vang(d)} aria-label={`Nhận xét ${d.tre.hoTen}`} />
          {d.nhatKy?.phanHoiPhuHuynh && (
            <div className="phan-hoi-ph"><MessageOutlined /> Phụ huynh: {d.nhatKy.phanHoiPhuHuynh}</div>
          )}
        </>
      ),
    },
    {
      title: 'Ảnh',
      key: 'anh',
      width: 64,
      align: 'center',
      render: (_, d) => {
        const n = d.nhatKy?.album?.length ?? 0
        return (
          <Button size="small" icon={<PictureOutlined />} disabled={n === 0} onClick={() => setXemAnh(d.tre.maTre)}
            aria-label={`Ảnh của ${d.tre.hoTen}`}>{n}</Button>
        )
      },
    },
  ]

  const dongXemAnh = ds.find((d) => d.tre.maTre === xemAnh)
  return (
    <>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {data && !choSua && <Alert type="info" showIcon title={data.lyDoKhongSua} style={{ marginBottom: 12 }} />}

      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12, flexWrap: 'wrap' }}>
        <Tag color="green">Đã ghi {data?.daGhi ?? 0}/{ds.length}</Tag>
        <Typography.Text type="secondary" style={{ fontSize: 13 }}>
          Phụ huynh được báo khi cô ghi lần đầu trong ngày.
        </Typography.Text>
        <span style={{ marginLeft: 'auto', display: 'flex', gap: 8 }}>
          <Button icon={<FormOutlined />} disabled={!choSua || coThePhoiDien.length === 0} onClick={dienMacDinh}>
            Điền mặc định cho trẻ chưa ghi
          </Button>
          <Button type="primary" ghost icon={<CameraOutlined />} disabled={!choSua} onClick={() => setMoDangAnh(true)}>
            Đăng ảnh hoạt động
          </Button>
        </span>
      </div>

      <Table rowKey={(d) => d.tre.maTre} columns={cot} dataSource={ds} loading={dangTai} pagination={false}
        size="small" tableLayout="fixed" scroll={{ x: 900 }} rowClassName={(d) => (khac(d) ? 'dong-da-doi' : '')} />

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
          <Button type="primary" loading={dangLuu} disabled={daDoi.length === 0} onClick={luu}>Lưu sổ liên lạc</Button>
        </div>
      )}

      {moDangAnh && (
        <DangAnhModal maLop={maLop} ngay={ngay} ds={ds} onClose={() => setMoDangAnh(false)}
          onXong={() => { setMoDangAnh(false); taiLai() }} />
      )}
      {dongXemAnh && (
        <AnhCuaTreModal maLop={maLop} ngay={ngay} dong={dongXemAnh} choSua={choSua}
          onClose={() => setXemAnh(null)} onDoi={taiLai} />
      )}
    </>
  )
}
