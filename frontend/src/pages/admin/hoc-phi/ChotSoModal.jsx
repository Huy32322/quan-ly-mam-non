import { useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, DatePicker, Form, Modal, Radio, Spin } from 'antd'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { hienLoi } from '../../../utils/loiForm'
import { thangVN, thongDiepChotSo, tienVN } from '../../../utils/hocPhi'

/**
 * Chốt sổ học phí 1 tháng: cho 1 lớp đang lọc hoặc mọi lớp. Hạn thanh toán chỉ gửi khi admin đổi
 * (không đổi thì hóa đơn mới nhận hạn mặc định, hóa đơn cũ giữ hạn cũ).
 */
export default function ChotSoModal({ bang, lop, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangChot, setDangChot] = useState(false)
  const khoanThu = useTaiDuLieu(adminApi.getKhoanThu)
  const dangApDung = (khoanThu.data ?? []).filter((k) => k.dangApDung)
  const thang = thangVN(bang.thang, bang.nam)

  const chot = async (v) => {
    setDangChot(true)
    try {
      const kq = await adminApi.chotSoHocPhi({
        thang: bang.thang,
        nam: bang.nam,
        maLop: v.phamVi === 'lop' ? lop.maLop : null,
        hanThanhToan: form.isFieldTouched('hanThanhToan') ? v.hanThanhToan.format('YYYY-MM-DD') : null,
      })
      message.success(thongDiepChotSo(kq), 6)
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangChot(false)
    }
  }

  return (
    <Modal open title={`Chốt sổ học phí tháng ${thang}`} onCancel={onClose} mask={{ closable: false }} width={580}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="chot" type="primary" loading={dangChot} disabled={dangApDung.length === 0}
          onClick={() => form.submit()}>Chốt sổ</Button>,
      ]}>
      {bang.thangHienTai && (
        <Alert type="warning" showIcon style={{ marginBottom: 16 }}
          title="Tháng này chưa kết thúc: tiền ăn chỉ tính đến hôm nay. Có thể chốt lại khi hết tháng." />
      )}
      <Form form={form} layout="vertical" onFinish={chot} requiredMark={false}
        initialValues={{ phamVi: lop ? 'lop' : 'tat-ca', hanThanhToan: dayjs(bang.hanMacDinh) }}>
        <Form.Item name="phamVi" label="Phạm vi">
          <Radio.Group options={[
            ...(lop ? [{ value: 'lop', label: `Lớp ${lop.tenLop}` }] : []),
            { value: 'tat-ca', label: `Tất cả ${bang.dsLop.length} lớp` },
          ]} />
        </Form.Item>
        <Form.Item name="hanThanhToan" label="Hạn thanh toán (hóa đơn mới)"
          rules={[{ required: true, message: 'Vui lòng chọn hạn thanh toán' }]}>
          <DatePicker format="DD/MM/YYYY" allowClear={false} style={{ width: 200 }}
            disabledDate={(d) => d.isBefore(dayjs(), 'day')} />
        </Form.Item>
      </Form>
      <div className="khung-cach-tinh">
        <div className="tieu-de-nho">Khoản thu đang áp dụng</div>
        <Spin spinning={khoanThu.dangTai}>
          {dangApDung.length === 0 && !khoanThu.dangTai ? (
            <Alert type="error" showIcon title="Chưa có khoản thu nào đang áp dụng" />
          ) : (
            <ul className="ds-khoan-thu-chot">
              {dangApDung.map((k) => (
                <li key={k.maKhoanThu}>
                  <span>{k.tenKhoanThu}</span>
                  <span className="so-tien">{tienVN(k.donGia)}{k.loaiTinhPhi === 'TheoNgayAn' ? ' × số ngày ăn' : ' / tháng'}</span>
                </li>
              ))}
            </ul>
          )}
        </Spin>
        <ul className="ghi-chu-chot-so">
          <li>Lập 1 hóa đơn cho mỗi trẻ ở mỗi lớp có điểm danh trong tháng; trẻ chuyển lớp giữa tháng có 2 hóa đơn.</li>
          <li>Tiền ăn tính theo số ngày có ăn bán trú ở từng lớp; phí cố định tính 1 lần, vào lớp trẻ học nhiều ngày nhất.</li>
          <li>Chốt lại: hóa đơn chưa thu được tính lại theo đơn giá hiện hành; hóa đơn đã thu hoặc đang chờ xác nhận giữ nguyên.</li>
        </ul>
      </div>
    </Modal>
  )
}
