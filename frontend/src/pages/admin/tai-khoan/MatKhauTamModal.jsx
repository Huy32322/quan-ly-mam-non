import { Alert, Descriptions, Modal, Typography } from 'antd'

/** Hiện mật khẩu tạm do hệ thống sinh. Backend chỉ trả về 01 lần (CSDL chỉ lưu bản băm). */
export default function MatKhauTamModal({ ketQua, onClose }) {
  return (
    <Modal open={!!ketQua} title="Mật khẩu tạm" onOk={onClose} onCancel={onClose}
      okText="Đã ghi lại" cancelButtonProps={{ style: { display: 'none' } }} mask={{ closable: false }}>
      <Alert type="warning" showIcon style={{ marginBottom: 16 }}
        title="Mật khẩu chỉ hiển thị một lần. Hãy gửi cho người dùng và nhắc họ đổi mật khẩu sau khi đăng nhập." />
      <Descriptions column={1} bordered size="small" items={[
        { key: 'ten', label: 'Tên đăng nhập', children: ketQua?.tenDangNhap },
        {
          key: 'mk',
          label: 'Mật khẩu tạm',
          children: (
            <Typography.Text code copyable data-testid="mat-khau-tam" style={{ fontSize: 16 }}>
              {ketQua?.matKhauTam}
            </Typography.Text>
          ),
        },
      ]} />
    </Modal>
  )
}
