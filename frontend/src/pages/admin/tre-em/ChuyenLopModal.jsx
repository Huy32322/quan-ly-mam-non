import { useCallback, useState } from 'react'
import { Alert, App, Modal, Select, Tag, Typography } from 'antd'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { guiCoXacNhanTuoi, nhanLop } from './tienIch'

/**
 * Chuyển lớp (cùng năm học) hoặc lên lớp (chọn lớp của năm học mới) cho các trẻ đã chọn.
 * Mã học sinh giữ nguyên; điểm danh, học phí cũ vẫn gắn với lớp cũ.
 */
export default function ChuyenLopModal({ dsTre, namHoc, maNamHocDau, onClose, onDaChuyen }) {
  const { message, modal } = App.useApp()
  const [maNamHoc, setMaNamHoc] = useState(maNamHocDau)
  const [maLopDich, setMaLopDich] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const taiLop = useCallback(() => (maNamHoc ? adminApi.getLopHoc(maNamHoc) : Promise.resolve([])), [maNamHoc])
  const lop = useTaiDuLieu(taiLop)
  const lopDich = lop.data?.find((l) => l.maLop === maLopDich)
  const conCho = lopDich ? lopDich.siSoToiDa - lopDich.siSo : null

  const chuyen = async () => {
    if (!maLopDich) {
      message.warning('Vui lòng chọn lớp đích')
      return
    }
    setDangGui(true)
    try {
      const kq = await guiCoXacNhanTuoi(modal, (boQuaCanhBaoTuoi) =>
        adminApi.chuyenLop({ dsMaTre: dsTre.map((t) => t.maTre), maLopDich, boQuaCanhBaoTuoi }))
      if (!kq) return
      message.success(`Đã chuyển ${kq.length} trẻ sang lớp ${lopDich.tenLop}`)
      onDaChuyen()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title={`Chuyển / lên lớp cho ${dsTre.length} trẻ`} okText="Chuyển lớp" confirmLoading={dangGui}
      onOk={chuyen} onCancel={onClose} mask={{ closable: false }} width={560}>
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 4, margin: '12px 0 16px' }}>
        {dsTre.map((t) => <Tag key={t.maTre}>{t.hoTen} · {t.tenLop}</Tag>)}
      </div>
      <Typography.Paragraph type="secondary">
        Lên lớp cuối năm: chọn năm học mới, rồi chọn lớp của khối trên. Mã học sinh được giữ nguyên.
      </Typography.Paragraph>
      <div style={{ display: 'grid', gridTemplateColumns: '160px 1fr', gap: 12 }}>
        <Select aria-label="Năm học đích" value={maNamHoc} onChange={(v) => { setMaNamHoc(v); setMaLopDich(null) }}
          options={namHoc.map((n) => ({ value: n.maNamHoc, label: n.tenNamHoc }))} />
        <Select aria-label="Lớp đích" value={maLopDich} onChange={setMaLopDich} placeholder="Chọn lớp đích"
          loading={lop.dangTai} options={(lop.data ?? []).map((l) => ({ value: l.maLop, label: nhanLop(l) }))}
          notFoundContent="Năm học này chưa có lớp" />
      </div>
      {lopDich && conCho < dsTre.length && (
        <Alert type="warning" showIcon style={{ marginTop: 16 }}
          title={`Lớp ${lopDich.tenLop} chỉ còn ${Math.max(conCho, 0)} chỗ trống, không đủ cho ${dsTre.length} trẻ.`} />
      )}
      {lop.loi && <Alert type="error" showIcon style={{ marginTop: 16 }} title={lop.loi.message} />}
    </Modal>
  )
}
