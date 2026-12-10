import { AutoComplete, DatePicker, Form, Input, Radio, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import adminApi from '../../../api/adminApi'
import { OLienHe, OTaiKhoanMoi } from './OTaiKhoan'

const NGAY = 'DD/MM/YYYY'

const cotHoTen = {
  title: 'Họ tên',
  dataIndex: 'hoTen',
  width: 200,
  render: (v, r) => (
    <div style={{ display: 'flex', flexDirection: 'column' }}>
      <Typography.Text strong>{v}</Typography.Text>
      <Typography.Text type="secondary" style={{ fontSize: 12 }}>@{r.tenDangNhap}</Typography.Text>
    </div>
  ),
}


export const GIAO_VIEN = {
  ten: 'giáo viên',
  khoa: 'maGiaoVien',
  lay: adminApi.getGiaoVien,
  tao: adminApi.taoGiaoVien,
  sua: adminApi.suaGiaoVien,
  cot: [
    cotHoTen,
    { title: 'Số điện thoại', dataIndex: 'soDienThoai', width: 130 },
    { title: 'Chuyên môn', dataIndex: 'chuyenMon', width: 170, ellipsis: true },
    {
      title: 'Lớp phụ trách',
      dataIndex: 'lopPhuTrach',
      render: (ds) => (ds?.length ? ds.map((l) => <Tag key={l} color={l.includes('chủ nhiệm') ? 'green' : 'default'}>{l}</Tag>)
        : <Typography.Text type="secondary">Chưa phân công</Typography.Text>),
    },
  ],
  sangForm: (r) => ({ ...r, ngaySinh: dayjs(r.ngaySinh), ngayVaoLam: dayjs(r.ngayVaoLam) }),
  tuForm: (v) => ({
    ...v,
    ngaySinh: v.ngaySinh?.format('YYYY-MM-DD'),
    ngayVaoLam: v.ngayVaoLam?.format('YYYY-MM-DD'),
  }),
  giaTriMacDinh: { gioiTinh: 'Nữ', ngayVaoLam: dayjs() },
  oNhap: (taoMoi) => (
    <>
      {taoMoi && <OTaiKhoanMoi />}
      <Form.Item name="hoTen" label="Họ tên" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ tên' }]}>
        <Input />
      </Form.Item>
      <Space size="large" align="start">
        <Form.Item name="ngaySinh" label="Ngày sinh" rules={[{ required: true, message: 'Vui lòng chọn ngày sinh' }]}>
          <DatePicker format={NGAY} disabledDate={(d) => d.isAfter(dayjs())} />
        </Form.Item>
        <Form.Item name="gioiTinh" label="Giới tính" rules={[{ required: true }]}>
          <Radio.Group options={['Nữ', 'Nam']} />
        </Form.Item>
      </Space>
      <Space size="large" align="start">
        <Form.Item name="ngayVaoLam" label="Ngày vào làm" rules={[{ required: true, message: 'Vui lòng chọn ngày vào làm' }]}>
          <DatePicker format={NGAY} disabledDate={(d) => d.isAfter(dayjs())} />
        </Form.Item>
        <Form.Item name="chuyenMon" label="Chuyên môn">
          <Input style={{ width: 240 }} />
        </Form.Item>
      </Space>
      <OLienHe />
    </>
  ),
}

const QUAN_HE = ['Bố', 'Mẹ', 'Ông', 'Bà', 'Người giám hộ'].map((value) => ({ value }))

export const PHU_HUYNH = {
  ten: 'phụ huynh',
  khoa: 'maPhuHuynh',
  lay: adminApi.getPhuHuynh,
  tao: adminApi.taoPhuHuynh,
  sua: adminApi.suaPhuHuynh,
  cot: [
    cotHoTen,
    { title: 'Quan hệ', dataIndex: 'quanHeVoiTre', width: 110 },
    { title: 'Số điện thoại', dataIndex: 'soDienThoai', width: 130 },
    { title: 'Địa chỉ', dataIndex: 'diaChi', ellipsis: true },
    { title: 'Số con', dataIndex: 'soCon', width: 80, align: 'center' },
  ],
  sangForm: (r) => r,
  tuForm: (v) => v,
  giaTriMacDinh: { quanHeVoiTre: 'Mẹ' },
  oNhap: (taoMoi) => (
    <>
      {taoMoi && <OTaiKhoanMoi />}
      <Form.Item name="hoTen" label="Họ tên" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ tên' }]}>
        <Input />
      </Form.Item>
      <Space size="large" align="start">
        <Form.Item name="quanHeVoiTre" label="Quan hệ với trẻ"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập quan hệ' }]}>
          <AutoComplete options={QUAN_HE} style={{ width: 200 }} />
        </Form.Item>
        <Form.Item name="ngheNghiep" label="Nghề nghiệp">
          <Input style={{ width: 260 }} />
        </Form.Item>
      </Space>
      <Form.Item name="diaChi" label="Địa chỉ" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập địa chỉ' }]}>
        <Input />
      </Form.Item>
      <OLienHe />
    </>
  ),
}
