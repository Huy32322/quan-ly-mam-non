import { useCallback, useState } from 'react'
import { Alert, App, Avatar, Button, Dropdown, Input, Select, Table, Tag, Tooltip, Typography } from 'antd'
import { DownOutlined, EditOutlined, PlusOutlined, SwapOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import NutXuatExcel from '../../../components/NutXuatExcel'
import { khongDau } from '../../../utils/taiFile'
import { moTaThang, tuoiThang } from '../../../utils/tuoi'
import ChuyenLopModal from './ChuyenLopModal'
import TreEmDrawer from './TreEmDrawer'
import { MAU_TRANG_THAI } from './tienIch'

const LOC_TRANG_THAI = [
  { value: 'tat-ca', label: 'Tất cả trạng thái' },
  { value: 'Đang học', label: 'Đang học' },
  { value: 'Bảo lưu', label: 'Bảo lưu' },
  { value: 'Đã tốt nghiệp', label: 'Đã tốt nghiệp' },
]
const DOI_TRANG_THAI = [
  { key: 'Đang học', label: 'Đi học lại' },
  { key: 'Bảo lưu', label: 'Bảo lưu' },
  { key: 'Đã tốt nghiệp', label: 'Đã tốt nghiệp' },
]

export default function TreEmPage() {
  const { message, modal } = App.useApp()
  const namHoc = useTaiDuLieu(adminApi.getNamHoc)
  const dsNam = namHoc.data ?? []
  const [boLoc, setBoLoc] = useState({ maNamHoc: null, maLop: null, trangThai: 'Đang học', tuKhoa: '', trang: 0, kichThuoc: 20 })
  const maNamHoc = boLoc.maNamHoc ?? dsNam.find((n) => n.dangHienHanh)?.maNamHoc ?? dsNam[0]?.maNamHoc

  const taiLop = useCallback(() => (maNamHoc ? adminApi.getLopHoc(maNamHoc) : Promise.resolve([])), [maNamHoc])
  const lop = useTaiDuLieu(taiLop)
  const dsLop = lop.data ?? []

  const taiTre = useCallback(() => (maNamHoc
    ? adminApi.getTreEm({
      maNamHoc,
      maLop: boLoc.maLop ?? undefined,
      trangThai: boLoc.trangThai === 'tat-ca' ? undefined : boLoc.trangThai,
      tuKhoa: boLoc.tuKhoa || undefined,
      trang: boLoc.trang,
      kichThuoc: boLoc.kichThuoc,
    })
    : Promise.resolve({ items: [], tongSo: 0 })), [maNamHoc, boLoc])
  const tre = useTaiDuLieu(taiTre)

  const [chon, setChon] = useState([]) // các dòng đang chọn (giữ cả bản ghi để hiện tên)
  const [dangSua, setDangSua] = useState(undefined) // undefined: đóng, null: thêm mới, bản ghi: sửa
  const [chuyenLop, setChuyenLop] = useState(false)

  const locLai = (thayDoi) => {
    setBoLoc((b) => ({ ...b, ...thayDoi, trang: 0 }))
    setChon([])
  }
  const taiLaiTatCa = () => {
    setChon([])
    tre.taiLai()
    lop.taiLai() // sĩ số các lớp đổi theo
  }

  const doiTrangThai = (trangThaiHoc) => {
    const ten = DOI_TRANG_THAI.find((d) => d.key === trangThaiHoc).label
    modal.confirm({
      title: `${ten} cho ${chon.length} trẻ?`,
      content: trangThaiHoc === 'Đang học'
        ? 'Trẻ quay lại lớp hiện tại, cần lớp còn chỗ trống.'
        : 'Trẻ không còn tính vào sĩ số lớp, không được điểm danh và tính học phí.',
      okText: ten,
      onOk: async () => {
        try {
          await adminApi.doiTrangThaiHoc(chon.map((t) => t.maTre), trangThaiHoc)
          message.success(`Đã cập nhật trạng thái ${chon.length} trẻ: ${trangThaiHoc}`)
          taiLaiTatCa()
        } catch (err) {
          message.error(err.message)
        }
      },
    })
  }

  const cot = [
    {
      title: 'Trẻ',
      key: 'tre',
      // Cột co giãn duy nhất; dị ứng hiện ngay dưới tên để giáo viên / admin không bỏ sót
      render: (_, r) => (
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <Avatar src={r.anhDaiDien ?? undefined} icon={<UserOutlined />} alt={r.hoTen} style={{ flexShrink: 0 }} />
          <div style={{ display: 'flex', flexDirection: 'column', minWidth: 0, alignItems: 'flex-start' }}>
            <Typography.Text strong>{r.hoTen}{r.biDanh && <Typography.Text type="secondary"> ({r.biDanh})</Typography.Text>}</Typography.Text>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>{r.maHocSinh}</Typography.Text>
            {r.tienSuDiUng && (
              <Tooltip title={r.tienSuDiUng}>
                <Tag color="red" icon={<WarningOutlined />} style={{ marginTop: 4, maxWidth: '100%', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  {r.tienSuDiUng}
                </Tag>
              </Tooltip>
            )}
          </div>
        </div>
      ),
    },
    {
      title: 'Ngày sinh',
      dataIndex: 'ngaySinh',
      width: 165,
      render: (v, r) => (
        <div style={{ display: 'flex', flexDirection: 'column' }}>
          <span>{dayjs(v).format('DD/MM/YYYY')}</span>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{r.gioiTinh} · {moTaThang(tuoiThang(v))}</Typography.Text>
        </div>
      ),
    },
    { title: 'Lớp', dataIndex: 'tenLop', width: 90, render: (v) => <Tag>{v}</Tag> },
    {
      title: 'Phụ huynh',
      key: 'phu-huynh',
      width: 200,
      render: (_, r) => (
        <div style={{ display: 'flex', flexDirection: 'column' }}>
          <span>{r.tenPhuHuynh} <Typography.Text type="secondary">({r.quanHePhuHuynh})</Typography.Text></span>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{r.sdtPhuHuynh}</Typography.Text>
        </div>
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'trangThaiHoc',
      width: 115,
      render: (v) => <Tag color={MAU_TRANG_THAI[v]}>{v}</Tag>,
    },
    {
      title: '',
      key: 'thao-tac',
      width: 52,
      render: (_, r) => (
        <Tooltip title="Sửa hồ sơ">
          <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${r.hoTen}`} onClick={() => setDangSua(r)} />
        </Tooltip>
      ),
    },
  ]

  const loi = namHoc.loi || lop.loi || tre.loi
  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', marginBottom: 16 }}>
        <Typography.Title level={3} style={{ margin: 0 }}>Hồ sơ trẻ</Typography.Title>
        {/* Xuất đúng bộ lọc đang chọn (mọi trang, không chỉ trang đang xem) */}
        <NutXuatExcel style={{ marginLeft: 'auto', marginRight: 8 }} disabled={!maNamHoc}
          tai={() => adminApi.xuatTreEm({
            maNamHoc,
            maLop: boLoc.maLop ?? undefined,
            trangThai: boLoc.trangThai === 'tat-ca' ? undefined : boLoc.trangThai,
            tuKhoa: boLoc.tuKhoa || undefined,
          })}
          tenFile={`danh-sach-tre${boLoc.maLop ? `-${khongDau(dsLop.find((l) => l.maLop === boLoc.maLop)?.tenLop ?? '')}` : ''}.xlsx`} />
        <Button type="primary" icon={<PlusOutlined />} disabled={!maNamHoc}
          onClick={() => setDangSua(null)}>
          Thêm trẻ
        </Button>
      </div>
      <div style={{ display: 'flex', gap: 12, marginBottom: 16, flexWrap: 'wrap' }}>
        <Select aria-label="Năm học" value={maNamHoc} style={{ width: 210 }} loading={namHoc.dangTai}
          options={dsNam.map((n) => ({ value: n.maNamHoc, label: n.dangHienHanh ? `${n.tenNamHoc} (hiện hành)` : n.tenNamHoc }))}
          onChange={(v) => locLai({ maNamHoc: v, maLop: null })} />
        <Select aria-label="Lớp" value={boLoc.maLop} style={{ width: 200 }} allowClear placeholder="Tất cả lớp"
          options={dsLop.map((l) => ({ value: l.maLop, label: `${l.tenLop} (${l.siSo}/${l.siSoToiDa})` }))}
          onChange={(v) => locLai({ maLop: v ?? null })} />
        <Select aria-label="Trạng thái học" value={boLoc.trangThai} options={LOC_TRANG_THAI} style={{ width: 170 }}
          onChange={(v) => locLai({ trangThai: v })} />
        <Input.Search allowClear placeholder="Tên trẻ, mã HS, tên / SĐT phụ huynh" style={{ width: 320 }}
          onSearch={(v) => locLai({ tuKhoa: v.trim() })} />
      </div>

      {chon.length > 0 && (
        <div className="thanh-chon" style={{
          display: 'flex', gap: 12, alignItems: 'center', padding: '8px 12px', marginBottom: 12,
          background: '#f0f7ff', border: '1px solid #bae0ff', borderRadius: 8,
        }}>
          <span>Đã chọn <b>{chon.length}</b> trẻ</span>
          <Button icon={<SwapOutlined />} onClick={() => setChuyenLop(true)}>Chuyển / lên lớp</Button>
          <Dropdown menu={{ items: DOI_TRANG_THAI, onClick: ({ key }) => doiTrangThai(key) }} trigger={['click']}>
            <Button>Đổi trạng thái <DownOutlined /></Button>
          </Dropdown>
          <Button type="link" onClick={() => setChon([])}>Bỏ chọn</Button>
        </div>
      )}

      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 16 }} />}

      <Table rowKey="maTre" columns={cot} tableLayout="fixed" scroll={{ x: 900 }} dataSource={tre.data?.items} loading={tre.dangTai}
        rowSelection={{
          selectedRowKeys: chon.map((t) => t.maTre),
          // Giữ lựa chọn ở trang khác: bỏ các dòng của trang hiện tại rồi thêm lại các dòng đang tick
          onChange: (_, dong) => setChon((cu) => {
            const trangNay = new Set((tre.data?.items ?? []).map((t) => t.maTre))
            return [...cu.filter((t) => !trangNay.has(t.maTre)), ...dong]
          }),
        }}
        pagination={{
          current: boLoc.trang + 1,
          pageSize: boLoc.kichThuoc,
          total: tre.data?.tongSo,
          showSizeChanger: true,
          pageSizeOptions: [20, 50, 100],
          showTotal: (tong) => `${tong} trẻ`,
          onChange: (trang, kichThuoc) => setBoLoc((b) => ({ ...b, trang: trang - 1, kichThuoc })),
        }} />

      {dangSua !== undefined && (
        <TreEmDrawer tre={dangSua} dsLop={dsLop} maLopMacDinh={boLoc.maLop ?? undefined}
          onClose={() => setDangSua(undefined)}
          onDaLuu={() => { setDangSua(undefined); taiLaiTatCa() }} />
      )}
      {chuyenLop && (
        <ChuyenLopModal dsTre={chon} namHoc={dsNam} maNamHocDau={maNamHoc}
          onClose={() => setChuyenLop(false)}
          onDaChuyen={() => { setChuyenLop(false); taiLaiTatCa() }} />
      )}
    </>
  )
}
