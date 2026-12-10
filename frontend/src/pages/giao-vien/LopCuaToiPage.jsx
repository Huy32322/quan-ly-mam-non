import { useCallback } from 'react'
import { Alert, Avatar, Button, Card, Empty, Spin, Tag, Typography } from 'antd'
import { CheckSquareOutlined, PhoneOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import giaoVienApi from '../../api/giaoVienApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'
import { moTaThang, tuoiThang } from '../../utils/tuoi'
import useLopDangChon from './useLopDangChon'

/** Giáo viên - Lớp của tôi: các lớp được phân công (thẻ) và hồ sơ trẻ của lớp đang chọn. */
export default function LopCuaToiPage() {
  const navigate = useNavigate()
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
      <Typography.Title level={3} style={{ marginTop: 0 }}>Lớp của tôi</Typography.Title>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: 16, marginBottom: 24 }}>
        {ds.map((l) => {
          const dangChon = l.maLop === lopChon?.maLop
          return (
            <Card key={l.maLop} size="small" hoverable onClick={() => chonLop(l.maLop)}
              style={{ borderColor: dangChon ? '#1f7a5c' : undefined, borderWidth: dangChon ? 2 : 1 }}
              title={<span>Lớp {l.tenLop} <Typography.Text type="secondary" style={{ fontWeight: 400 }}>· {l.tenKhoi}</Typography.Text></span>}
              extra={<Tag color={l.vaiTroLop === 'Giáo viên phụ' ? 'default' : 'green'}>{l.vaiTroLop === 'Giáo viên phụ' ? 'Dạy phụ' : 'Chủ nhiệm'}</Tag>}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
                <span>Sĩ số: <b>{l.siSo}</b>/{l.siSoToiDa}</span>
                <span>{l.phongHoc && `Phòng ${l.phongHoc}`} · {l.tenNamHoc}</span>
              </div>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 12 }}>
                <Tag color="green">Có mặt {l.coMat}</Tag>
                <Tag color="orange">Vắng {l.vang}</Tag>
                <Tag color={l.chuaDiemDanh ? 'red' : 'default'}>Chưa điểm danh {l.chuaDiemDanh}</Tag>
              </div>
              <Button type={l.chuaDiemDanh ? 'primary' : 'default'} icon={<CheckSquareOutlined />} block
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
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 12 }}>
          {(tre.data ?? []).map((t) => (
            <div key={t.maTre} className="the-tre" style={{ border: '1px solid #e6ece9', borderRadius: 10, padding: 12 }}>
              <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                <Avatar size={48} src={t.anhDaiDien ?? undefined} icon={<UserOutlined />} alt={t.hoTen} style={{ flexShrink: 0 }} />
                <div style={{ minWidth: 0 }}>
                  <Typography.Text strong>{t.hoTen}</Typography.Text>
                  {t.biDanh && <Typography.Text type="secondary"> ({t.biDanh})</Typography.Text>}
                  <div style={{ fontSize: 12, color: '#6b7b74' }}>{t.gioiTinh} · {moTaThang(tuoiThang(t.ngaySinh))}</div>
                </div>
              </div>
              {t.tienSuDiUng && (
                <Tag color="red" icon={<WarningOutlined />} style={{ marginTop: 8, whiteSpace: 'normal' }}>{t.tienSuDiUng}</Tag>
              )}
              <div style={{ marginTop: 8, fontSize: 13 }}>
                {t.tenPhuHuynh} ({t.quanHePhuHuynh}) ·{' '}
                <a href={`tel:${t.sdtPhuHuynh}`}><PhoneOutlined /> {t.sdtPhuHuynh}</a>
              </div>
              {t.nguoiDuaDonChoPhep && (
                <div style={{ fontSize: 12, color: '#6b7b74', marginTop: 4 }}>Đưa đón: {t.nguoiDuaDonChoPhep}</div>
              )}
            </div>
          ))}
        </div>
      </Spin>
    </>
  )
}
