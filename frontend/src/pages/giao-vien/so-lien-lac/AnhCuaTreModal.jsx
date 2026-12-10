import { useState } from 'react'
import { App, Button, Image, Modal, Popconfirm } from 'antd'
import { DeleteOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'

/** Ảnh trong album ngày này của 1 bé; gỡ ảnh chỉ gỡ khỏi album của bé này (bé khác cùng ảnh vẫn giữ). */
export default function AnhCuaTreModal({ maLop, ngay, dong, choSua, onClose, onDoi }) {
  const { message } = App.useApp()
  const [dangGo, setDangGo] = useState(null)
  const album = dong.nhatKy?.album ?? []

  const go = async (url) => {
    setDangGo(url)
    try {
      await giaoVienApi.goAnh(maLop, dong.tre.maTre, ngay, url)
      message.success('Đã gỡ ảnh')
      onDoi()
      if (album.length === 1) onClose()
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangGo(null)
    }
  }

  return (
    <Modal open title={`Ảnh của ${dong.tre.hoTen}`} onCancel={onClose} footer={null} width={600}>
      <Image.PreviewGroup>
        <div className="luoi-anh">
          {album.map((url) => (
            <div key={url} className="o-anh">
              <Image src={url} alt={`Ảnh của ${dong.tre.hoTen}`} width="100%" height={120} style={{ objectFit: 'cover' }} />
              {choSua && (
                <Popconfirm title="Gỡ ảnh khỏi album của bé?" okText="Gỡ" cancelText="Không" onConfirm={() => go(url)}>
                  <Button size="small" danger type="text" icon={<DeleteOutlined />} loading={dangGo === url}>Gỡ</Button>
                </Popconfirm>
              )}
            </div>
          ))}
        </div>
      </Image.PreviewGroup>
    </Modal>
  )
}
