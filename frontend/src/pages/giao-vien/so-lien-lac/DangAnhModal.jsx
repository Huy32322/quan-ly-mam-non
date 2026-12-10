import { useState } from 'react'
import { App, Button, Checkbox, Modal, Typography, Upload } from 'antd'
import { PlusOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'
import nenAnh from '../../../utils/nenAnh'
import { vang } from './goiY'

const TOI_DA = 10

/**
 * Đăng ảnh hoạt động: chọn tối đa 10 ảnh rồi chọn các bé có trong ảnh.
 * Ảnh chỉ hiện trong album của các bé được chọn (phụ huynh khác không thấy).
 */
export default function DangAnhModal({ maLop, ngay, ds, onClose, onXong }) {
  const { message } = App.useApp()
  const [dsAnh, setDsAnh] = useState([])
  const [chon, setChon] = useState([])
  const [dangGui, setDangGui] = useState(false)
  const treCoMat = ds.filter((d) => !vang(d))

  const gui = async () => {
    if (dsAnh.length === 0) return message.warning('Vui lòng chọn ảnh')
    if (chon.length === 0) return message.warning('Vui lòng chọn ít nhất 1 bé có trong ảnh')
    setDangGui(true)
    try {
      const files = await Promise.all(dsAnh.map((f) => nenAnh(f.originFileObj)))
      await giaoVienApi.dangAnh(maLop, ngay, chon, files)
      message.success(`Đã đăng ${files.length} ảnh cho ${chon.length} bé`)
      onXong()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title="Đăng ảnh hoạt động" onCancel={onClose} width={640} mask={{ closable: false }}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="dang" type="primary" loading={dangGui} onClick={gui}>Đăng ảnh</Button>,
      ]}>
      <Upload listType="picture-card" multiple accept="image/jpeg,image/png,image/webp" fileList={dsAnh}
        beforeUpload={() => false} onChange={({ fileList }) => setDsAnh(fileList.slice(0, TOI_DA))}>
        {dsAnh.length < TOI_DA && (
          <button type="button" style={{ border: 0, background: 'none', cursor: 'pointer' }}>
            <PlusOutlined />
            <div style={{ marginTop: 6 }}>Chọn ảnh</div>
          </button>
        )}
      </Upload>
      <Typography.Text type="secondary" style={{ fontSize: 12 }}>
        Tối đa {TOI_DA} ảnh mỗi lần (JPG, PNG, WEBP). Ảnh lớn được tự thu nhỏ trước khi tải lên.
      </Typography.Text>

      <div style={{ display: 'flex', alignItems: 'center', margin: '16px 0 8px' }}>
        <Typography.Text strong>Bé có trong ảnh ({chon.length})</Typography.Text>
        <Button type="link" size="small" style={{ marginLeft: 'auto' }}
          onClick={() => setChon(chon.length === treCoMat.length ? [] : treCoMat.map((d) => d.tre.maTre))}>
          {chon.length === treCoMat.length ? 'Bỏ chọn tất cả' : 'Chọn tất cả'}
        </Button>
      </div>
      <Checkbox.Group value={chon} onChange={setChon} className="chon-tre-anh"
        options={treCoMat.map((d) => ({ value: d.tre.maTre, label: d.tre.hoTen }))} />
    </Modal>
  )
}
