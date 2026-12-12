import { useCallback } from 'react'
import { Alert, Button, Card, Empty, Spin, Tag, Typography } from 'antd'
import { ArrowRightOutlined, PhoneOutlined, TeamOutlined, WarningOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import giaoVienApi from '../../api/giaoVienApi'
import { useAuth } from '../../auth/authContext'
import AnhDaiDien from '../../components/AnhDaiDien'
import LoiChao from '../../components/LoiChao'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'
import { moTaThang, tuoiThang } from '../../utils/tuoi'
import useLopDangChon from './useLopDangChon'

/** Giáo viên - Lớp của tôi: các lớp được phân công (thẻ) và hồ sơ trẻ của lớp đang chọn. */
export default function LopCuaToiPage() {
  const navigate = useNavigate()
  const { nguoiDung } = useAuth()
  const { ds, lopChon, chonLop, loi, dangTai } = useLopDangChon()

  const maLop = lopChon?.maLop
  const taiTre = useCallback(() => (maLop ? giaoVienApi.getTreTrongLop(maLop) : Promise.resolve([])), [maLop])
  const tre = useTaiDuLieu(taiTre)

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (ds.length === 0) {
    return <Empty description="Bạn chưa được phân công lớp nào trong năm học này. Vui lòng liên hệ quản trị." />
  }

  return (
    <>
      <LoiChao mucTrang="Lớp của tôi" xinChao={`Xin chào, ${nguoiDung?.hoTen ?? 'cô'}!`}
        moTa="Cùng nhau tạo nên những ngày học thật vui và ý nghĩa cho các bé." />

      <div className="luoi-the-lop">
        {ds.map((l) => {
          const dangChon = l.maLop === lopChon?.maLop
          const phu = l.vaiTroLop === 'Giáo viên phụ'
          return (
            <Card key={l.maLop} size="small" hoverable onClick={() => chonLop(l.maLop)}
              className={`the-lop${dangChon ? ' dang-chon' : ''}`}>
              <div className="the-lop-dau">
                <span className="the-lop-icon" aria-hidden="true"><TeamOutlined /></span>
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div className="the-lop-ten">Lớp {l.tenLop}</div>
                  <div className="the-lop-phu">{l.tenKhoi} · {l.tenNamHoc}{l.phongHoc && ` · Phòng ${l.phongHoc}`}</div>
                </div>
                <Tag color={phu ? 'default' : 'green'}>{phu ? 'Dạy phụ' : 'Chủ nhiệm'}</Tag>
              </div>
              <div className="the-lop-si-so">Sĩ số <b>{l.siSo}</b>/{l.siSoToiDa}</div>
              <div className="chi-so-lop">
                <span className="xanh">Có mặt <b>{l.coMat}</b></span>
                <span className="cam">Vắng <b>{l.vang}</b></span>
                <span className={l.chuaDiemDanh ? 'do' : 'xam'}>Chưa điểm danh <b>{l.chuaDiemDanh}</b></span>
              </div>
              <Button type={l.chuaDiemDanh ? 'primary' : 'default'} block iconPlacement="end" icon={<ArrowRightOutlined />}
                onClick={(e) => { e.stopPropagation(); navigate(`/giao-vien/diem-danh?lop=${l.maLop}`) }}>
                Điểm danh lớp {l.tenLop}
              </Button>
            </Card>
          )
        })}
      </div>

      <Typography.Title level={4}>Trẻ lớp {lopChon.tenLop} ({tre.data?.length ?? '…'})</Typography.Title>
      {tre.loi && <Alert type="error" showIcon title={tre.loi.message} />}
      <Spin spinning={tre.dangTai}>
        <div className="luoi-the-tre">
          {(tre.data ?? []).map((t) => (
            <div key={t.maTre} className="the-tre">
              <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
                <AnhDaiDien size={48} src={t.anhDaiDien} hoTen={t.hoTen} />
                <div style={{ minWidth: 0 }}>
                  <Typography.Text strong>{t.hoTen}</Typography.Text>
                  {t.biDanh && <Typography.Text type="secondary"> ({t.biDanh})</Typography.Text>}
                  <div className="the-tre-phu">{t.gioiTinh} · {moTaThang(tuoiThang(t.ngaySinh))}</div>
                </div>
              </div>
              {t.tienSuDiUng && (
                <Tag color="red" icon={<WarningOutlined />} className="tag-di-ung">{t.tienSuDiUng}</Tag>
              )}
              <div className="the-tre-lien-he">
                {t.tenPhuHuynh} ({t.quanHePhuHuynh}) ·{' '}
                <a href={`tel:${t.sdtPhuHuynh}`}><PhoneOutlined /> {t.sdtPhuHuynh}</a>
              </div>
              {t.nguoiDuaDonChoPhep && (
                <div className="the-tre-phu" style={{ marginTop: 4 }}>Đưa đón: {t.nguoiDuaDonChoPhep}</div>
              )}
            </div>
          ))}
        </div>
      </Spin>
    </>
  )
}
