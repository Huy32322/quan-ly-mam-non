import { useState } from 'react'
import { App, Button } from 'antd'
import { FileExcelOutlined } from '@ant-design/icons'
import luuFile from '../utils/taiFile'

/**
 * Nút tải báo cáo Excel: `tai()` trả Promise<Blob> (axios responseType 'blob'), lưu thành `tenFile`.
 * Lỗi từ backend (VD 403 / 404) hiện bằng message, không ném ra ngoài.
 */
export default function NutXuatExcel({ tai, tenFile, children = 'Xuất Excel', ...props }) {
  const { message } = App.useApp()
  const [dangTai, setDangTai] = useState(false)

  const bam = async () => {
    setDangTai(true)
    try {
      luuFile(await tai(), tenFile)
      message.success(`Đã tải ${tenFile}`)
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangTai(false)
    }
  }

  return (
    <Button icon={<FileExcelOutlined />} loading={dangTai} onClick={bam} {...props}>{children}</Button>
  )
}
